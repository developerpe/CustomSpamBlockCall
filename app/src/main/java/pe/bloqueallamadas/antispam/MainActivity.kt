package pe.bloqueallamadas.antispam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pe.bloqueallamadas.antispam.ui.navigation.AppNavigation
import pe.bloqueallamadas.antispam.ui.theme.CustomSpamBlockCallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CustomSpamBlockCallTheme {
                AppNavigation()
            }
        }
    }
}
