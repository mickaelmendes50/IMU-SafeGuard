package com.android.imu_donut

import android.util.Log
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.util.UUID

class MqttManager(
    private var serverUri: String = "tcp://broker.hivemq.com:1883",
    private val deviceId: String = "imu_safeguard_rpi01"
) {
    private var mqttClient: MqttClient? = null
    var isConnected: Boolean = false
        private set

    var onConnectionStatusChanged: ((Boolean) -> Unit)? = null
    var onCommandReceived: ((String) -> Unit)? = null

    private val topicStatus = "safeguard/$deviceId/status"
    private val topicAlert = "safeguard/$deviceId/alert"
    private val topicTelemetry = "safeguard/$deviceId/telemetry"
    private val topicCommand = "safeguard/$deviceId/command"

    fun connect(serverUri: String = this.serverUri) {
        this.serverUri = serverUri
        try {
            val clientId = "IMUSafeGuard_" + UUID.randomUUID().toString().substring(0, 8)
            mqttClient = MqttClient(serverUri, clientId, MemoryPersistence())

            val options = MqttConnectOptions().apply {
                isAutomaticReconnect = true
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 30
            }

            mqttClient?.setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    Log.d("MqttManager", "✅ MQTT Connected to $serverURI (reconnect=$reconnect)")
                    isConnected = true
                    onConnectionStatusChanged?.invoke(true)
                    subscribeToCommands()
                    publishStatus("ONLINE")
                }

                override fun connectionLost(cause: Throwable?) {
                    Log.w("MqttManager", "⚠️ MQTT Connection lost: ${cause?.message}")
                    isConnected = false
                    onConnectionStatusChanged?.invoke(false)
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    val payload = message?.toString() ?: ""
                    Log.d("MqttManager", "📩 MQTT Message on $topic: $payload")
                    if (topic == topicCommand) {
                        onCommandReceived?.invoke(payload.trim().uppercase())
                    }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })

            // Async connect thread to avoid network on main thread exception
            Thread {
                try {
                    mqttClient?.connect(options)
                } catch (e: Exception) {
                    Log.e("MqttManager", "Failed to connect to MQTT: ${e.message}")
                    isConnected = false
                    onConnectionStatusChanged?.invoke(false)
                }
            }.start()

        } catch (e: Exception) {
            Log.e("MqttManager", "Error initializing MQTT client: ${e.message}")
            isConnected = false
            onConnectionStatusChanged?.invoke(false)
        }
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
            onConnectionStatusChanged?.invoke(false)
        }
    }

    private fun subscribeToCommands() {
        try {
            mqttClient?.subscribe(topicCommand, 1)
            Log.d("MqttManager", "Subscribed to $topicCommand")
        } catch (e: Exception) {
            Log.e("MqttManager", "Error subscribing to commands: ${e.message}")
        }
    }

    fun publishStatus(statusName: String) {
        if (mqttClient?.isConnected != true) return

        val json = JSONObject().apply {
            put("device_id", deviceId)
            put("status", statusName)
            put("timestamp", System.currentTimeMillis())
        }

        publish(topicStatus, json.toString(), qos = 1, retained = true)
    }

    fun publishAlert(metrics: ViolationMetrics) {
        if (mqttClient?.isConnected != true) return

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
        if (mqttClient?.isConnected != true) return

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
        Thread {
            try {
                if (mqttClient?.isConnected == true) {
                    val message = MqttMessage(payload.toByteArray()).apply {
                        this.qos = qos
                        this.isRetained = retained
                    }
                    mqttClient?.publish(topic, message)
                    Log.d("MqttManager", "📤 Published to $topic: $payload")
                }
            } catch (e: Exception) {
                Log.e("MqttManager", "Publish failed to $topic: ${e.message}")
            }
        }.start()
    }
}
