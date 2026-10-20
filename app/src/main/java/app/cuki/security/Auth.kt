package app.cuki.security

import android.app.Application
import android.content.Context
import android.os.SystemClock
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import app.cuki.core.Native
import app.cuki.data.Store
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object Auth {
    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked
    private var backgroundedAt = 0L
    @Volatile private var expectingReturn = false

    /** Call before launching a system screen (ringtone picker, permission page) so returning doesn't re-lock. */
    fun expectReturn() { expectingReturn = true }

    fun install(app: Application) {
        _unlocked.value = !Store.now.security.anyLock
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { backgroundedAt = SystemClock.elapsedRealtime() }
            override fun onStart(owner: LifecycleOwner) {
                val s = Store.now.security
                if (!s.anyLock) { _unlocked.value = true; return }
                if (expectingReturn) { expectingReturn = false; return }
                if (backgroundedAt > 0 && SystemClock.elapsedRealtime() - backgroundedAt >= s.autoLockSec * 1000L) lock()
            }
        })
    }

    fun lock() { if (Store.now.security.anyLock) _unlocked.value = false }
    fun markUnlocked() { _unlocked.value = true }

    // ---------- Google Authenticator (TOTP, RFC 6238) ----------
    fun newSecret(): ByteArray = Native.randomBytes(20)
    fun secretBase32(secret: ByteArray) = Native.base32(secret)
    fun otpauth(secret: ByteArray): String =
        "otpauth://totp/Cuki:My%20device?secret=${secretBase32(secret)}&issuer=Cuki&algorithm=SHA1&digits=6&period=30"

    fun storedSecret(): ByteArray? = Store.now.security.totpSecret?.let { Base64.decode(it, Base64.NO_WRAP) }

    sealed interface Check { data object Ok : Check; data class Wrong(val left: Int) : Check; data class LockedOut(val untilMs: Long) : Check }

    /** Verifies against the stored secret with ±1 step drift, replay protection and escalating lockout. */
    fun verifyCode(code: String): Check {
        val s = Store.now.security
        val now = System.currentTimeMillis()
        if (s.lockoutUntil > now) return Check.LockedOut(s.lockoutUntil)
        val secret = storedSecret() ?: return Check.Ok
        val step = Native.totpVerify(secret, code, now / 1000, 1)
        secret.fill(0)
        if (step >= 0 && step > s.totpLastStep) {
            Store.security { it.copy(totpLastStep = step, failedAttempts = 0, lockoutUntil = 0) }
            return Check.Ok
        }
        val fails = s.failedAttempts + 1
        val lockMs = if (fails >= 5) 30_000L shl ((fails - 5).coerceAtMost(8)) else 0L
        Store.security { it.copy(failedAttempts = fails, lockoutUntil = if (lockMs > 0) now + lockMs else 0) }
        return if (lockMs > 0) Check.LockedOut(now + lockMs) else Check.Wrong(5 - fails)
    }

    /** Used during enrolment, before the secret is saved. */
    fun verifyCandidate(secret: ByteArray, code: String): Long = Native.totpVerify(secret, code, System.currentTimeMillis() / 1000, 1)

    // ---------- Biometrics ----------
    fun biometricStatus(ctx: Context): Int = BiometricManager.from(ctx).canAuthenticate(BIOMETRIC_STRONG)
    fun biometricAvailable(ctx: Context) = biometricStatus(ctx) == BiometricManager.BIOMETRIC_SUCCESS

    fun promptBiometric(activity: FragmentActivity, title: String = "Unlock Cuki", onResult: (Boolean, String?) -> Unit) {
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onResult(true, null)
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onResult(false, errString.toString())
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle("Use your fingerprint")
            .setNegativeButtonText("Cancel")
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(info)
    }

    fun encodeSecret(b: ByteArray): String = Base64.encodeToString(b, Base64.NO_WRAP)
}
