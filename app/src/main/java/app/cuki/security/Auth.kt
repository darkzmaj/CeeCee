package app.cuki.security

import android.app.Application
import android.content.Context
import android.os.SystemClock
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
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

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

    // ---------- Password ----------
    private const val ITERATIONS = 120_000
    private val b64 = Base64.getEncoder()
    private val unb64 = Base64.getDecoder()

    internal fun hash(password: String, salt: ByteArray, iterations: Int = ITERATIONS): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
    }

    /** Slow (PBKDF2): call off the main thread. */
    fun setPassword(password: String) {
        val salt = Native.randomBytes(16)
        val h = hash(password, salt)
        Store.security { it.copy(passwordHash = b64.encodeToString(h), passwordSalt = b64.encodeToString(salt), failedAttempts = 0, lockoutUntil = 0) }
    }

    fun clearPassword() = Store.security { it.copy(passwordHash = null, passwordSalt = null, biometric = false, failedAttempts = 0, lockoutUntil = 0) }

    sealed interface Check { data object Ok : Check; data class Wrong(val left: Int) : Check; data class LockedOut(val untilMs: Long) : Check }

    /** Constant-time check with escalating lockout after 5 wrong tries. Slow (PBKDF2): call off the main thread. */
    fun verifyPassword(password: String): Check {
        val s = Store.now.security
        val now = System.currentTimeMillis()
        if (s.lockoutUntil > now) return Check.LockedOut(s.lockoutUntil)
        val stored = s.passwordHash ?: return Check.Ok
        val salt = unb64.decode(s.passwordSalt ?: return Check.Ok)
        if (MessageDigest.isEqual(hash(password, salt), unb64.decode(stored))) {
            Store.security { it.copy(failedAttempts = 0, lockoutUntil = 0) }
            return Check.Ok
        }
        val fails = s.failedAttempts + 1
        val lockMs = if (fails >= 5) 30_000L shl ((fails - 5).coerceAtMost(8)) else 0L
        Store.security { it.copy(failedAttempts = fails, lockoutUntil = if (lockMs > 0) now + lockMs else 0) }
        return if (lockMs > 0) Check.LockedOut(now + lockMs) else Check.Wrong(5 - fails)
    }

    // ---------- Fingerprint ----------
    fun biometricStatus(ctx: Context): Int = BiometricManager.from(ctx).canAuthenticate(BIOMETRIC_STRONG)
    fun biometricAvailable(ctx: Context) = biometricStatus(ctx) == BiometricManager.BIOMETRIC_SUCCESS

    fun promptBiometric(activity: FragmentActivity, title: String = "Unlock CeeCee", onResult: (Boolean, String?) -> Unit) {
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onResult(true, null)
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) =
                onResult(false, errString.toString().takeUnless { errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || errorCode == BiometricPrompt.ERROR_USER_CANCELED })
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setNegativeButtonText("Use password")
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(info)
    }
}
