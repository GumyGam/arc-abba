package com.gumygam.arcabba

import com.gumygam.arcabba.ui.components.LocalGridStyle
import com.gumygam.arcabba.ui.components.GridStyle
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gumygam.arcabba.ui.AppNav
import com.gumygam.arcabba.ui.AppViewModel
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.i18n.stringsFor
import com.gumygam.arcabba.ui.theme.ArcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val ready by vm.ready.collectAsStateWithLifecycle()
            val strings = stringsFor(settings.language)
            CompositionLocalProvider(
                LocalStrings provides strings, LocalLayoutDirection provides strings.direction,
                LocalGridStyle provides GridStyle(symbols = settings.symbols),
            ) {
                ArcTheme(settings.theme) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        val fx = androidx.compose.runtime.remember { com.gumygam.arcabba.ui.fx.FxHost() }
                        val rootView = androidx.compose.ui.platform.LocalView.current
                        // Every third coin chimes, so a shower of coins does not buzz the phone twenty times.
                        var coinCount = 0
                        fx.onCoinArrive = { if (coinCount++ % 3 == 0) vm.feedback.play(com.gumygam.arcabba.feedback.Cue.COIN, rootView) }
                        CompositionLocalProvider(com.gumygam.arcabba.ui.fx.LocalFx provides fx) {
                            Box(Modifier.fillMaxSize()) {
                                com.gumygam.arcabba.ui.fx.Splash(ready) {
                                    Box(with(com.gumygam.arcabba.ui.fx.FxModifiers) { Modifier.fillMaxSize().shakenBy(fx) }) { AppNav(vm) }
                                }
                                com.gumygam.arcabba.ui.fx.FxLayer(fx)
                            }
                        }
                    }
                }
            }
        }
    }
}
