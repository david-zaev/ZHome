package daw.cloudns.be.zhome

import android.util.Log
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallback
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

/**
 * A lightweight wrapper around the Eclipse Paho MQTT client that handles
 * connecting, subscribing, and disconnecting for a single topic. This
 * implementation deliberately avoids the deprecated Android service and
 * instead relies solely on the portable Java client, which does not
 * depend on AndroidX or legacy support libraries. All callbacks are
 * dispatched through the provided lambdas.
 *
 * @param serverUri The URI of the MQTT broker (e.g. "tcp://broker.hivemq.com:1883").
 * @param clientId A unique identifier for this client. Multiple clients connecting
 *                 to the same broker must have distinct IDs.
 * @param topic The topic to subscribe to once connected.
 * @param onNewMessage Called whenever a message is received on the subscribed topic.
 * @param onStatusChanged Called when the connection status changes or an error occurs.
 */
class SensorMqttClient(
    private val serverUri: String,
    private val clientId: String,
    private val topic: String,
    private val onNewMessage: (String) -> Unit,
    private val onStatusChanged: (String) -> Unit
) {

    // Use an asynchronous client so connections happen off the calling thread.
    private val client = MqttAsyncClient(serverUri, clientId, MemoryPersistence())

    /**
     * Initiates a connection to the MQTT broker. Once connected, the client
     * automatically subscribes to the configured topic. Connection results
     * are reported via [onStatusChanged].
     */
    fun connect() {
        val options = MqttConnectOptions().apply {
            isAutomaticReconnect = true
            isCleanSession = true
        }

        // Set up a callback to receive messages and connection events.
        client.setCallback(object : MqttCallback {
            override fun messageArrived(topic: String?, message: MqttMessage?) {
                // Forward payload to the consumer if present.
                message?.let { onNewMessage(it.toString()) }
            }

            override fun connectionLost(cause: Throwable?) {
                // Notify UI about the disconnection event.
                onStatusChanged("Disconnected")
            }

            override fun deliveryComplete(token: IMqttDeliveryToken?) {
                // Not used – this client only subscribes to messages.
            }
        })

        try {
            // Asynchronously connect. When successful, subscribe to the topic.
            client.connect(options, /* userContext = */ null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    onStatusChanged("Connected")
                    try {
                        client.subscribe(topic, /* qos = */ 0, null, object : IMqttActionListener {
                            override fun onSuccess(asyncActionToken: IMqttToken?) {
                                // Successfully subscribed; nothing else to report here.
                                Log.d("SensorMqttClient", "Subscribed to $topic")
                            }

                            override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                                onStatusChanged("Subscribe error: ${exception?.localizedMessage ?: "unknown"}")
                            }
                        })
                    } catch (subscribeException: MqttException) {
                        onStatusChanged("Subscribe error: ${subscribeException.localizedMessage}")
                    }
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    onStatusChanged("Connect error: ${exception?.localizedMessage ?: "unknown"}")
                }
            })
        } catch (e: MqttException) {
            // If connect() itself throws synchronously, report the exception.
            onStatusChanged("Connect error: ${e.localizedMessage}")
        }
    }

    /**
     * Disconnects from the MQTT broker. This call is safe to invoke even if
     * the client is not currently connected.
     */
    fun disconnect() {
        try {
            if (client.isConnected) {
                client.disconnect()
            }
            onStatusChanged("Disconnected")
        } catch (e: MqttException) {
            onStatusChanged("Disconnect error: ${e.localizedMessage}")
        }
    }
}