package daw.cloudns.be.zhome

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.widget.Toast
import java.util.UUID
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import daw.cloudns.be.zhome.ui.theme.*
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {

    private var mqttService: MqttService? = null
    private var isBound = false
    private val handler = Handler(Looper.getMainLooper())

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MqttService.LocalBinder
            mqttService = binder.getService()
            isBound = true
            connectToMqtt()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            mqttService = null
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Start and bind to MQTT service
        val intent = Intent(this, MqttService::class.java)
        startService(intent)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)

        setContent {
            ZhomeTheme {
                SensorDisplayApp()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
    }

    private fun connectToMqtt() {
        val uniqueClientId = "ZhomeAndroid_" + UUID.randomUUID().toString()
        mqttService?.setCallbacks(
            onMessageReceived = { topic, message ->
                parseAndUpdateSensorData(topic, message)
            },
            onStatusChanged = { status ->
                connectionStatus.value = status
                if (status == "Connection Failed") {
                    showToast("Failed to connect to MQTT broker")
                }
            }
        )
        mqttService?.connect(
            brokerUrl = "tcp://broker.hivemq.com:1883",
            clientId = uniqueClientId
        )
        mqttService?.subscribe("davkiler/roomSensor")
    }

    private fun parseAndUpdateSensorData(topic: String, message: String) {
        try {
            when (topic) {
                "davkiler/roomSensor" -> {
                    val json = JSONObject(message)
                    val temp = json.optDouble("temperature", Double.NaN).toFloat().takeIf { !it.isNaN() }
                    val hum = json.optDouble("humidity", Double.NaN).toFloat().takeIf { !it.isNaN() }
                    // Gas not provided by ESP32, keep as null
                    sensorData.value = SensorData(temp, hum, null)
                }
                else -> {
                    Log.w("MainActivity", "Unknown topic: $topic")
                }
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to parse message from topic $topic: $message", e)
            showToast("Failed to parse sensor data")
        }
    }

    private fun showToast(message: String) {
        handler.post {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Reactive state for UI
    private val sensorData = mutableStateOf(SensorData())
    private val connectionStatus = mutableStateOf("Connecting...")

    @Composable
    fun SensorDisplayApp() {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Sensor Data",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.primary,
                        navigationIconContentColor = MaterialTheme.colorScheme.primary
                    )
                )
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background,
                                DarkBlueSecondary
                            )
                        )
                    )
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                SensorValue(label = "Temperature", value = sensorData.value.temperature?.let { "%.1f°C".format(it) } ?: "N/A")
                SensorValue(label = "Humidity", value = sensorData.value.humidity?.let { "%.1f%%".format(it) } ?: "N/A")
                SensorValue(label = "Gas Level", value = sensorData.value.gas?.toString() ?: "N/A")

                Spacer(modifier = Modifier.height(24.dp))
                AnimatedContent(
                    targetState = connectionStatus.value,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                    },
                    label = "status_animation"
                ) { status ->
                    Card(
                        modifier = Modifier.fillMaxWidth(0.85f),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when (status) {
                                "Connected" -> MaterialTheme.colorScheme.primaryContainer
                                "Connecting..." -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.errorContainer
                            }
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = "Status: $status",
                            modifier = Modifier.padding(18.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = when (status) {
                                "Connected" -> MaterialTheme.colorScheme.onPrimaryContainer
                                "Connecting..." -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }
            }
        }
    }

}

@Composable
fun SensorValue(label: String, value: String) {
    val icon = when (label) {
        "Temperature" -> Icons.Filled.Whatshot
        "Humidity" -> Icons.Filled.Opacity
        "Gas Level" -> Icons.Filled.LocalGasStation
        else -> Icons.Filled.Whatshot
    }

    // Animation for value update
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "scale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .graphicsLayer(scaleX = scale, scaleY = scale),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AnimatedContent(
                    targetState = value,
                    transitionSpec = {
                        slideInVertically { height -> height } + fadeIn() togetherWith
                                slideOutVertically { height -> -height } + fadeOut()
                    },
                    label = "value_animation"
                ) { targetValue ->
                    Text(
                        text = targetValue,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = 28.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
fun SensorDisplayPreview() {
    ZhomeTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Sensor Data") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SensorValue(label = "Temperature", value = "25.0°C")
                SensorValue(label = "Humidity", value = "60.0%")
                SensorValue(label = "Gas Level", value = "150")

                Spacer(modifier = Modifier.height(24.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(0.85f),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "Status: Connected",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}}