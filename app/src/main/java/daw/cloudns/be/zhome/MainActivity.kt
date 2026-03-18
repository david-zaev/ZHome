package daw.cloudns.be.zhome

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import daw.cloudns.be.zhome.ui.SensorScreen

/**
 * The entry point for the ZHome application. This activity hosts a single
 * Compose screen which displays sensor readings and connection status.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            // Use MaterialTheme directly. A custom theme could be added later if desired.
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SensorScreen()
                }
            }
        }
    }
}