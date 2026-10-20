package app.cuki.ui

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import app.cuki.data.Store
import app.cuki.security.Auth
import app.cuki.ui.components.AnimatedBackdrop
import app.cuki.ui.screens.LockScreen
import app.cuki.ui.screens.Onboarding
import app.cuki.ui.screens.Shell
import app.cuki.ui.theme.CukiTheme
import app.cuki.ui.theme.LocalLook

class MainActivity : FragmentActivity() {
    private val tab = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Store.init(this)
        tab.intValue = intent?.getIntExtra("tab", 0) ?: 0
        setContent {
            val d by Store.state.collectAsState()
            val unlocked by Auth.unlocked.collectAsState()
            LaunchedEffect(d.security.secureScreen) {
                if (d.security.secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            CukiTheme(d.appearance) {
                val look = LocalLook.current
                Box(Modifier.fillMaxSize()) {
                    AnimatedBackdrop()
                    val stage = when { !d.onboarded -> 0; !unlocked -> 1; else -> 2 }
                    AnimatedContent(
                        stage,
                        transitionSpec = {
                            (fadeIn(look.tween(420)) + scaleIn(look.spring(), initialScale = 1.06f))
                                .togetherWith(fadeOut(look.tween(260)) + scaleOut(look.tween(260), targetScale = 0.94f))
                        },
                        label = "stage",
                    ) { s ->
                        when (s) {
                            0 -> Onboarding()
                            1 -> LockScreen(this@MainActivity)
                            else -> Shell(this@MainActivity, tab)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasExtra("tab")) tab.intValue = intent.getIntExtra("tab", 0)
    }
}
