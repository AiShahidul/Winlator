package com.winlator.launcher

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.statusBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        setContent {
            val vm: ShellViewModel = viewModel()
            val dark = if (vm.followSystem) isSystemInDarkTheme() else vm.darkMode
            val accent = Color(WinCatalog.accents[vm.accentIndex.coerceIn(0, WinCatalog.accents.lastIndex)])
            val density = LocalDensity.current
            LaunchedEffect(vm.brightness) {
                val attrs = window.attributes
                attrs.screenBrightness = if (vm.brightness < 0f) -1f else vm.brightness
                window.attributes = attrs
            }
            LaunchedEffect(intent?.getStringExtra("alarm")) {
                val id = intent?.getStringExtra("alarm") ?: return@LaunchedEffect
                vm.ring(id, intent?.getStringExtra("label") ?: "Alarm")
            }
            WinlatorTheme(dark = dark, accent = accent, highContrast = vm.highContrast) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, density.fontScale * vm.textScale.coerceIn(0.8f, 1.6f)),
                ) {
                    ShellRoot(vm)
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            val vm = androidx.lifecycle.ViewModelProvider(this)[ShellViewModel::class.java]
            vm.pokeVolume()
        }
        return super.onKeyDown(keyCode, event)
    }
}
