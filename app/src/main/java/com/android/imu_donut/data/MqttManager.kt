package com.android.imu_donut.data

import android.util.Log
import com.android.imu_donut.domain.ViolationMetrics
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.util.UUID

class MqttManager(
    private val deviceId: String = "imu_safeguard_rpi01"
) {
    private var mqttClient: MqttClient? = null
    var isConnected: Boolean = false
        private set

    var activeBrokerUri: String = "tcp://broker.hivemq.com:1883"
        private set

    var onConnectionStatusChanged: ((Boolean) -> Unit)? = null
    var onCommandReceived: ((String) -> Unit)? = null

    private val topicStatus = "safeguard/$deviceId/status"
    private val topicAlert = "safeguard/$deviceId/alert"
    private val topicTelemetry = "safeguard/$deviceId/telemetry"
    private val topicCommand = "safeguard/$deviceId/command"

    private val fallbackBrokers = listOf(
        "tcp://broker.hivemq.com:1883",
        "tcp://test.mosquitto.org:1883",
        "tcp://broker.emqx.io:1883"
    )

    fun connect() {
        if (isConnected) return

        Thread {
            for (serverUri in fallbackBrokers) {
                try {
                    Log.d("MqttManager", "Attempting MQTT connection to $serverUri ...")
                    val clientId = "IMUSafeGuard_" + UUID.randomUUID().toString().substring(0, 8)
                    val client = MqttClient(serverUri, clientId, MemoryPersistence())
                    mqttClient = client // Assign BEFORE connect so callbacks have valid client reference

                    val options = MqttConnectOptions().apply {
                        isAutomaticReconnect = true
                        isCleanSession = true
                        connectionTimeout = 8
                        keepAliveInterval = 30
                    }

                    client.setCallback(object : MqttCallbackExtended {
                        override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                            Log.d("MqttManager", "✅ MQTT Connected to $serverURI (reconnect=$reconnect)")
                            isConnected = true
                            activeBrokerUri = serverURI ?: serverUri
                            onConnectionStatusChanged?.invoke(true)
                            subscribeToCommands(client)
                            publishStatus("ONLINE")
                        }

                        override fun connectionLost(cause: Throwable?) {
                            Log.w("MqttManager", "⚠️ MQTT Connection lost: ${cause?.message}")
                            isConnected = false
                            onConnectionStatusChanged?.invoke(false)
                        }

                        override fun messageArrived(topic: String?, message: MqttMessage?) {
                            val payload = message?.toString() ?: ""
                            Log.d("MqttManager", "📩 MQTT Message received on $topic: '$payload'")
                            if (topic == topicCommand) {
                                Log.d("MqttManager", "⚡ Executing Command: '$payload'")
                                onCommandReceived?.invoke(payload.trim().uppercase())
                            }
                        }

                        override fun deliveryComplete(token: IMqttDeliveryToken?) {}
                    })

                    client.connect(options)
                    break // Successfully connected!

                } catch (e: Exception) {
                    Log.e("MqttManager", "Failed connection to $serverUri: ${e.message}")
                    mqttClient = null
                    isConnected = false
                    onConnectionStatusChanged?.invoke(false)
                }
            }
        }.start()
    }

    fun disconnect() {
        try {
            if (mqttClient?.isConnected == true) {
                publishStatus("OFFLINE")
                mqttClient?.disconnect()
            }
        } catch (e: Exception) {
            Log.e("MqttManager", "Error disconnecting MQTT: ${e.message}")
        } finally {
            isConnected = false
            mqttClient = null
            onConnectionStatusChanged?.invoke(false)
        }
    }

    private fun subscribeToCommands(client: MqttClient) {
        try {
            client.subscribe(topicCommand, 1)
            Log.d("MqttManager", "📡 Subscribed to command topic: $topicCommand")
        } catch (e: Exception) {
            Log.e("MqttManager", "Error subscribing to command topic: ${e.message}")
        }
    }

    fun publishStatus(statusName: String) {
        val client = mqttClient ?: return
        if (!client.isConnected) return

        val json = JSONObject().apply {
            put("device_id", deviceId)
            put("status", statusName)
            put("timestamp", System.currentTimeMillis())
        }

        publish(topicStatus, json.toString(), qos = 1, retained = true)
    }

    fun publishAlert(metrics: ViolationMetrics) {
        val client = mqttClient ?: return
        if (!client.isConnected) return

        val json = JSONObject().apply {
            put("device_id", deviceId)
            put("event", "INTRUSION_DETECTED")
            put("timestamp", System.currentTimeMillis())
            put("cause", metrics.cause)
            put("metrics", JSONObject().apply {
                put("delta_pitch", metrics.deltaPitch.toDouble())
                put("delta_roll", metrics.deltaRoll.toDouble())
                put("delta_yaw", metrics.deltaYaw.toDouble())
                put("delta_accel_g", metrics.deltaAccel.toDouble())
            })
        }

        publish(topicAlert, json.toString(), qos = 1, retained = false)
    }

    fun publishTelemetry(pitch: Float, roll: Float, yaw: Float) {
        val client = mqttClient ?: return
        if (!client.isConnected) return

        val json = JSONObject().apply {
            put("device_id", deviceId)
            put("pitch", pitch.toDouble())
            put("roll", roll.toDouble())
            put("yaw", yaw.toDouble())
            put("timestamp", System.currentTimeMillis())
        }

        publish(topicTelemetry, json.toString(), qos = 0, retained = false)
    }

    private fun publish(topic: String, payload: String, qos: Int, retained: Boolean) {
        val client = mqttClient ?: return
        Thread {
            try {
                if (client.isConnected) {
                    val message = MqttMessage(payload.toByteArray()).apply {
                        this.qos = qos
                        this.isRetained = retained
                    }
                    client.publish(topic, message)
                    Log.d("MqttManager", "📤 Published to $topic: $payload")
                }
            } catch (e: Exception) {
                Log.e("MqttManager", "Publish failed to $topic: ${e.message}")
            }
        }.start()
    }
}
