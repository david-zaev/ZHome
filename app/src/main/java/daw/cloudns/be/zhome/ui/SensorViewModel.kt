package daw.cloudns.be.zhome.ui

import androidx.lifecycle.ViewModel
import daw.cloudns.be.zhome.SensorMqttClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A ViewModel that manages MQTT connectivity and exposes sensor readings via
 * state flows. It encapsulates a [SensorMqttClient] which does not depend
 * on any Android components so unit testing is straightforward.
 */
class SensorViewModel : ViewModel() {

    // Internal mutable state that Compose collects for UI updates.
    private val _uiState = MutableStateFlow(SensorUiState())
    val uiState: StateFlow<SensorUiState> = _uiState

    // Lazily initialised MQTT client. It is created when [initMqtt] is called.
    private var mqttClient: SensorMqttClient? = null

    /**
     * Initialise the MQTT client if it hasn't been created yet. This function
     * should be called before attempting to connect. You could supply your
     * own server URI and topic here if needed by exposing parameters.
     */
    fun initMqtt() {
        if (mqttClient != null) return
        mqttClient = SensorMqttClient(
            serverUri = MQTT_SERVER_URI,
            clientId = "ZHome-" + System.currentTimeMillis(),
            topic = MQTT_TOPIC,
            onNewMessage = { payload ->
                // Expect either "temp,humidity" or just "temp"; gracefully parse both.
                val parts = payload.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                val current = _uiState.value

                val temp: Float?
                val hum: Float?
                if (parts.size >= 2) {
                    temp = parts[0].toFloatOrNull()
                    hum = parts[1].toFloatOrNull()
                } else {
                    temp = parts.getOrNull(0)?.toFloatOrNull()
                    hum = null
                }
                _uiState.value = current.copy(
                    temperature = temp ?: current.temperature,
                    humidity = hum ?: current.humidity
                )
            },
            onStatusChanged = { status ->
                _uiState.value = _uiState.value.copy(status = status)
            }
        )
    }

    /**
     * Connect to the MQTT broker. Ensure [initMqtt] has been called
     * beforehand so the client is non-null.
     */
    fun connect() {
        initMqtt()
        mqttClient?.connect()
    }

    /**
     * Disconnect from the MQTT broker. It's safe to call this even if
     * currently disconnected.
     */
    fun disconnect() {
        mqttClient?.disconnect()
    }

    override fun onCleared() {
        super.onCleared()
        mqttClient?.disconnect()
    }

    companion object {
        /**
         * Default MQTT server URI. Replace with your broker endpoint as needed.
         */
        private const val MQTT_SERVER_URI = "tcp://broker.hivemq.com:1883"

        /**
         * Default topic for sensor readings. This must match the topic used on
         * the ESP32.
         */
        private const val MQTT_TOPIC = "yourName/roomSensor"
    }
}