package daw.cloudns.be.zhome.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Top-level Composable that displays the current sensor readings and
 * connection status. It interacts with [SensorViewModel] to manage
 * connectivity and state. On first composition it triggers a connection
 * to the MQTT broker.
 */
@Composable
fun SensorScreen(
    viewModel: SensorViewModel = viewModel()
) {
    // Observe the UI state from the ViewModel. The value will update
    // whenever the underlying MutableStateFlow changes.
    val uiState by viewModel.uiState.collectAsState()

    // Connect to the broker when this Composable is first added to the
    // composition. You could expose reconnect/disconnect controls as
    // needed.
    LaunchedEffect(Unit) {
        viewModel.connect()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "MQTT Sensor Monitor",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Display the current connection status.
            Text(text = "Status: ${uiState.status}")

            Spacer(modifier = Modifier.height(8.dp))

            // Display the temperature if available.
            Text(
                text = uiState.temperature?.let { "Temperature: %.1f°C".format(it) } ?: "Temperature: --",
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Display the humidity if available.
            Text(
                text = uiState.humidity?.let { "Humidity: %.1f%%".format(it) } ?: "Humidity: --",
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Provide quick actions for reconnecting or disconnecting.
            Row {
                Button(onClick = { viewModel.connect() }) {
                    Text("Reconnect")
                }
                Spacer(modifier = Modifier.width(16.dp))
                Button(onClick = { viewModel.disconnect() }) {
                    Text("Disconnect")
                }
            }
        }
    }
}