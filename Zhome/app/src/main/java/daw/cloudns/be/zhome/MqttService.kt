package daw.cloudns.be.zhome

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

class MqttService : Service() {

    private val TAG = "MqttService"
    private lateinit var mqttClient: MqttClient
    private val binder = LocalBinder()
    private var messageCallback: ((String, String) -> Unit)? = null
    private var connectionStatusCallback: ((String) -> Unit)? = null
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    inner class LocalBinder : Binder() {
        fun getService(): MqttService = this@MqttService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun setCallbacks(onMessageReceived: (String, String) -> Unit, onStatusChanged: (String) -> Unit) {
        messageCallback = onMessageReceived
        connectionStatusCallback = onStatusChanged
    }

    fun connect(brokerUrl: String, clientId: String) {
        connectionStatusCallback?.invoke("Connecting...")
        try {
            val persistence = MemoryPersistence()
            mqttClient = MqttClient(brokerUrl, clientId, persistence)
            val options = MqttConnectOptions().apply {
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 20
            }

            mqttClient.setCallback(object : MqttCallback {
                override fun connectionLost(cause: Throwable?) {
                    Log.e(TAG, "Connection lost: ${cause?.message}")
                    connectionStatusCallback?.invoke("Disconnected")
                    // Attempt to reconnect after 5 seconds
                    handler.postDelayed({ reconnect(brokerUrl, clientId) }, 5000)
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    topic?.let { t ->
                        message?.let { m ->
                            messageCallback?.invoke(t, String(m.payload))
                        }
                    }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {
                    // Not used for subscriber
                }
            })

            mqttClient.connect(options)
            connectionStatusCallback?.invoke("Connected")
            Log.d(TAG, "Connected to MQTT broker")
        } catch (e: MqttException) {
            Log.e(TAG, "Failed to connect: ${e.message}")
            connectionStatusCallback?.invoke("Connection Failed")
        }
    }

    private fun reconnect(brokerUrl: String, clientId: String) {
        if (!::mqttClient.isInitialized || !mqttClient.isConnected) {
            connect(brokerUrl, clientId)
        }
    }

    fun subscribe(topic: String) {
        try {
            mqttClient.subscribe(topic)
            Log.d(TAG, "Subscribed to $topic")
        } catch (e: MqttException) {
            Log.e(TAG, "Failed to subscribe: ${e.message}")
        }
    }

    fun disconnect() {
        try {
            mqttClient.disconnect()
            Log.d(TAG, "Disconnected from MQTT broker")
        } catch (e: MqttException) {
            Log.e(TAG, "Failed to disconnect: ${e.message}")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::mqttClient.isInitialized && mqttClient.isConnected) {
            disconnect()
        }
    }
}