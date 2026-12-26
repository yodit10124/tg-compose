package app.tgcompose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.tgcompose.data.SettingsStore
import app.tgcompose.ui.navigation.AppRoot
import app.tgcompose.ui.theme.TGComposeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppContainer.init(applicationContext)
        val settingsStore = SettingsStore(applicationContext)
        setContent {
            val settings by settingsStore.settings.collectAsState()
            TGComposeTheme(settings = settings) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppRoot(
                        settings = settings,
                        onSettingsChange = settingsStore::update,
                    )
                }
            }
        }
    }
}
