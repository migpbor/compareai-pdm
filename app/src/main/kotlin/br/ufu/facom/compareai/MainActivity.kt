package br.ufu.facom.compareai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import br.ufu.facom.compareai.navigation.AppNavHost
import br.ufu.facom.compareai.ui.theme.CompareAiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as CompareAiApp).container
        setContent {
            CompareAiTheme {
                AppNavHost(container = container)
            }
        }
    }
}
