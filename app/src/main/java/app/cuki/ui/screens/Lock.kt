package app.cuki.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import app.cuki.R
import app.cuki.ui.theme.Palette
import app.cuki.data.Store
import app.cuki.data.UnlockPolicy
import app.cuki.security.Auth
import app.cuki.ui.components.ColorDot
import app.cuki.ui.components.GradientButton
import app.cuki.ui.components.bounceClick
import app.cuki.ui.components.rememberNow
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.color
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AnimatedLogo(size: Dp) {
    val look = LocalLook.current
    val inf = rememberInfiniteTransition(label = "logo")
    val rot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(look.ms(9000).coerceAtLeast(1), easing = LinearEasing)), label = "rot")
    val breathe by inf.animateFloat(0.96f, 1.04f, infiniteRepeatable(tween(look.ms(2200).coerceAtLeast(1)), RepeatMode.Reverse), label = "br")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            rotate(rot) {
                drawCircle(
                    Brush.sweepGradient(listOf(look.accent, look.accent2, look.accent.copy(alpha = 0f), look.accent)),
                    radius = this.size.minDimension / 2 - 4f, style = Stroke(6f),
                )
            }
        }
        Image(
            painterResource(R.drawable.cuki_logo), "Cuki",
            Modifier.size(size * 0.7f).graphicsLayer { scaleX = breathe; scaleY = breathe }.clip(RoundedCornerShape(size * 0.16f)),
        )
    }
}

@Composable
fun LockScreen(activity: FragmentActivity) {
    val d by Store.state.collectAsState()
    val s = d.security
    val look = LocalLook.current
    val haptic = LocalHapticFeedback.current
    val bioOk = s.biometric && Auth.biometricAvailable(activity)
    var bioPassed by remember { mutableStateOf(false) }
    var codePassed by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val now = rememberNow(1000)

    fun maybeUnlock() {
        val done = when {
            s.policy == UnlockPolicy.BOTH && s.totpEnabled && bioOk -> bioPassed && codePassed
            else -> bioPassed || codePassed || (!s.totpEnabled && !bioOk)
        }
        if (done) Auth.markUnlocked()
    }
    fun bio() = Auth.promptBiometric(activity) { ok, err ->
        if (ok) { bioPassed = true; msg = if (s.policy == UnlockPolicy.BOTH && s.totpEnabled) "Fingerprint OK — now enter your code" else null; maybeUnlock() }
        else if (err != null) msg = err
    }
    LaunchedEffect(Unit) {
        // Fingerprints were removed from the device and no Authenticator is set: nothing left to verify against.
        if (!s.totpEnabled && !bioOk) { Auth.markUnlocked(); return@LaunchedEffect }
        if (bioOk) { delay(350); bio() }
    }

    fun submit() {
        when (val r = Auth.verifyCode(code)) {
            Auth.Check.Ok -> { codePassed = true; msg = null; maybeUnlock(); if (!bioPassed && s.policy == UnlockPolicy.BOTH && bioOk) { msg = "Code OK — now confirm fingerprint"; bio() } }
            is Auth.Check.Wrong -> {
                msg = "Wrong code · ${r.left} tries before cooldown"
                if (look.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch { for (x in listOf(24f, -20f, 16f, -12f, 8f, 0f)) shake.animateTo(x, spring(stiffness = 4000f)) }
                code = ""
            }
            is Auth.Check.LockedOut -> { msg = null; code = "" }
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.6f))
        AnimatedLogo(116.dp)
        Spacer(Modifier.height(18.dp))
        Text("Cuki is locked", style = MaterialTheme.typography.headlineMedium)
        val lockedFor = ((s.lockoutUntil - now) / 1000).coerceAtLeast(0)
        val sub = when {
            lockedFor > 0 -> "Too many attempts. Try again in ${lockedFor}s"
            msg != null -> msg!!
            s.totpEnabled -> "Enter the 6-digit code from Google Authenticator"
            else -> "Use your fingerprint to unlock"
        }
        AnimatedContent(sub, transitionSpec = { fadeIn(look.tween(200)).togetherWith(fadeOut(look.tween(150))) }, label = "sub") {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = if (msg != null && lockedFor == 0L) MaterialTheme.colorScheme.error else look.muted,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(28.dp))
        if (s.totpEnabled) {
            Row(Modifier.graphicsLayer { translationX = shake.value }, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(6) { i -> CodeCell(code.getOrNull(i), i == code.length) }
            }
            Spacer(Modifier.weight(0.4f))
            Keypad(
                enabled = lockedFor == 0L,
                showBio = bioOk,
                onDigit = { if (code.length < 6) { code += it; if (code.length == 6) submit() } },
                onBack = { code = code.dropLast(1) },
                onBio = { bio() },
            )
        } else {
            Spacer(Modifier.weight(0.3f))
            Box(
                Modifier.size(96.dp).clip(CircleShape).bounceClick { bio() }
                    .background(Brush.linearGradient(listOf(look.accent, look.accent2))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Fingerprint, "Unlock", tint = Color.White, modifier = Modifier.size(52.dp)) }
            Spacer(Modifier.weight(0.6f))
        }
    }
}

@Composable
private fun CodeCell(ch: Char?, active: Boolean) {
    val look = LocalLook.current
    val scale by animateFloatAsState(if (ch != null) 1f else 0.6f, look.spring(stiff = 800f, damp = 0.45f), label = "cell")
    val border by animateColorAsState(if (active) look.accent else look.cardBorder, look.tween(200), label = "b")
    Box(
        Modifier.size(46.dp, 58.dp).clip(RoundedCornerShape(14.dp)).background(look.card).border(2.dp, border, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (ch != null) Box(Modifier.size(14.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
            .background(Brush.linearGradient(listOf(look.accent, look.accent2))))
    }
}

@Composable
fun Keypad(enabled: Boolean, showBio: Boolean, onDigit: (Char) -> Unit, onBack: () -> Unit, onBio: () -> Unit) {
    val rows = listOf("123", "456", "789")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) { r.forEach { c -> Key(enabled, { onDigit(c) }) { Text(c.toString(), fontSize = 28.sp, fontWeight = FontWeight.Medium) } } } }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            if (showBio) Key(true, onBio) { Icon(Icons.Rounded.Fingerprint, "Fingerprint", Modifier.size(30.dp), tint = LocalLook.current.accent) } else Spacer(Modifier.size(74.dp))
            Key(enabled, { onDigit('0') }) { Text("0", fontSize = 28.sp, fontWeight = FontWeight.Medium) }
            Key(true, onBack) { Icon(Icons.AutoMirrored.Rounded.Backspace, "Delete", Modifier.size(26.dp)) }
        }
    }
}

@Composable
private fun Key(enabled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val look = LocalLook.current
    Box(
        Modifier.size(74.dp).clip(CircleShape).bounceClick(enabled, scaleDown = 0.86f, onClick = onClick).background(look.card)
            .border(1.dp, look.cardBorder, CircleShape).graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.Center,
    ) { content() }
}

private data class Page(val icon: ImageVector, val title: String, val body: String)

@Composable
fun Onboarding() {
    val look = LocalLook.current
    val pages = listOf(
        Page(Icons.Rounded.Bolt, "Everything time.\nOne app.", "Reminders, calendar, alarms, world clocks, timers and a stopwatch — beautifully in one place, always on your local time."),
        Page(Icons.Rounded.Shield, "Private by design", "Cuki has no internet permission at all. Everything is encrypted on-device with AES-256-GCM by a Rust core and a hardware-backed key."),
        Page(Icons.Rounded.Palette, "Make it yours", "Pick a vibe now — colours, fonts, shapes and motion are all customisable later in Settings."),
    )
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { Store.update { it.copy(onboarded = true) } }
    val a by Store.state.collectAsState()

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp)) {
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { AnimatedLogo(140.dp) }
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            val p = pages[i]
            Column(Modifier.fillMaxSize().padding(top = 32.dp), horizontalAlignment = Alignment.Start) {
                Icon(p.icon, null, tint = look.accent, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(14.dp))
                Text(p.title, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(12.dp))
                Text(p.body, style = MaterialTheme.typography.bodyLarge, color = look.muted)
                if (i == 2) {
                    Spacer(Modifier.height(22.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Palette.take(8).forEach { c ->
                            ColorDot(c.color(), a.appearance.accent == c) {
                                val idx = Palette.indexOf(c)
                                Store.appearance { it.copy(accent = c, accent2 = Palette[(idx + 1) % 8]) }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(pages.size) { i ->
                    val w by animateDpAsState(if (pager.currentPage == i) 26.dp else 8.dp, look.spring(), label = "dot")
                    Box(Modifier.height(8.dp).width(w).clip(CircleShape).background(if (pager.currentPage == i) look.accent else look.muted.copy(alpha = 0.3f)))
                }
            }
            GradientButton(if (pager.currentPage == pages.lastIndex) "Get started" else "Next") {
                if (pager.currentPage < pages.lastIndex) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                else if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else Store.update { it.copy(onboarded = true) }
            }
        }
    }
}
