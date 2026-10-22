package app.cuki.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import app.cuki.R
import app.cuki.data.Store
import app.cuki.security.Auth
import app.cuki.ui.components.PrimaryButton
import app.cuki.ui.components.rememberNow
import app.cuki.ui.theme.LocalLook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The app logo exactly as designed: no tint, no animation. */
@Composable
fun Logo(size: Dp) = Image(painterResource(R.drawable.cuki_logo), "CeeCee", Modifier.size(size).clip(RoundedCornerShape(size * 0.22f)))

@Composable
fun LockScreen(activity: FragmentActivity) {
    val d by Store.state.collectAsState()
    val s = d.security
    val look = LocalLook.current
    val haptic = LocalHapticFeedback.current
    val bioOk = s.biometric && Auth.biometricAvailable(activity)
    var pw by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val now = rememberNow(1000)
    val focus = remember { FocusRequester() }

    fun bio() = Auth.promptBiometric(activity) { ok, err -> if (ok) Auth.markUnlocked() else if (err != null) msg = err }
    LaunchedEffect(Unit) { if (bioOk) { delay(250); bio() } else runCatching { focus.requestFocus() } }

    val lockedFor = ((s.lockoutUntil - now) / 1000).coerceAtLeast(0)
    fun submit() {
        if (pw.isEmpty() || busy || lockedFor > 0) return
        busy = true
        scope.launch {
            val r = withContext(Dispatchers.Default) { Auth.verifyPassword(pw) }
            busy = false
            when (r) {
                Auth.Check.Ok -> Auth.markUnlocked()
                is Auth.Check.Wrong -> {
                    msg = "Incorrect password · ${r.left} ${if (r.left == 1) "try" else "tries"} left"
                    if (look.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pw = ""
                    for (x in listOf(18f, -14f, 10f, -6f, 0f)) shake.animateTo(x, spring(stiffness = 4000f))
                }
                is Auth.Check.LockedOut -> { msg = null; pw = "" }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.8f))
        Logo(76.dp)
        Spacer(Modifier.height(20.dp))
        Text("CeeCee is locked", style = MaterialTheme.typography.headlineSmall)
        Text(
            when {
                lockedFor > 0 -> "Too many attempts. Try again in ${lockedFor}s"
                msg != null -> msg!!
                else -> "Enter your password"
            },
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            color = if (msg != null && lockedFor == 0L) MaterialTheme.colorScheme.error else look.muted,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(
            pw, { pw = it; msg = null },
            Modifier.fillMaxWidth().focusRequester(focus).graphicsLayer { translationX = shake.value },
            enabled = lockedFor == 0L, singleLine = true, placeholder = { Text("Password") },
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            trailingIcon = {
                IconButton({ show = !show }) { Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (show) "Hide password" else "Show password") }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = look.accent, cursorColor = look.accent),
        )
        Spacer(Modifier.height(14.dp))
        PrimaryButton(if (busy) "Checking…" else "Unlock", Modifier.fillMaxWidth(), enabled = pw.isNotEmpty() && !busy && lockedFor == 0L) { submit() }
        if (bioOk) {
            Spacer(Modifier.height(36.dp))
            Box(
                Modifier.size(72.dp).clip(CircleShape).border(1.dp, look.divider, CircleShape).clickable { bio() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Fingerprint, "Unlock with fingerprint", tint = look.accent, modifier = Modifier.size(40.dp)) }
            Text("Fingerprint", style = MaterialTheme.typography.labelMedium, color = look.muted, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
fun Onboarding() {
    val look = LocalLook.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { Store.update { it.copy(onboarded = true) } }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Logo(96.dp)
        Spacer(Modifier.height(24.dp))
        Text("CeeCee", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Notes, alarms, timers, a stopwatch and your calendar. Everything stays encrypted on this phone; the app has no internet access.",
            style = MaterialTheme.typography.bodyLarge, color = look.muted, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1.4f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            PrimaryButton("Get started", Modifier.fillMaxWidth()) {
                if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else Store.update { it.copy(onboarded = true) }
            }
        }
    }
}
