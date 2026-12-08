package com.skar.skaiciai

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel

val Magenta = Color(0xFFB000B0)
val RightGreen = Color(0xFF2E7D32)
val WrongRed = Color(0xFFC62828)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always light, so keep dark system bar icons even in system dark mode.
        val bars = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Magenta,
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFFD6FA),
                    onPrimaryContainer = Color(0xFF3A003A),
                    background = Color.White,
                    surface = Color.White,
                ),
            ) {
                Surface(Modifier.fillMaxSize()) {
                    App(Modifier.safeDrawingPadding())
                }
            }
        }
    }
}

@Composable
fun App(modifier: Modifier = Modifier, vm: AppViewModel = viewModel()) {
    BackHandler(enabled = vm.screen != Screen.Home) { vm.back() }

    when (vm.screen) {
        Screen.Home -> HomeScreen(vm, modifier)
        Screen.Practice -> PracticeScreen(vm, modifier)
        Screen.Summary -> SummaryScreen(vm, modifier)
        Screen.Table -> TableScreen(vm, modifier)
        Screen.Progress -> ProgressScreen(vm, modifier)
        Screen.Options -> OptionsScreen(vm, modifier)
        Screen.FallStart -> FallStartScreen(vm, modifier)
        Screen.Fall -> FallScreen(vm, modifier)
    }
}
