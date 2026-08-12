package com.android.imu_donut

import kotlin.math.abs
import kotlin.math.sqrt

enum class AlarmState {
    DESARMADO,
    ARMADO,
    ALARMADO
}

data class ViolationMetrics(
    val deltaPitch: Float = 0f,
    val deltaRoll: Float = 0f,
    val deltaYaw: Float = 0f,
    val deltaAccel: Float = 0f,
    val cause: String = ""
)

class AlarmStateMachine {

    var state: AlarmState = AlarmState.DESARMADO
        private set

    // Configuration thresholds
    var angleThresholdDegrees: Float = 10.0f
    var accelThresholdG: Float = 0.4f

    // Reference values captured when ARMED
    private var refPitch: Float = 0f
    private var refRoll: Float = 0f
    private var refYaw: Float = 0f
    private var refAccelNorm: Float = 1.0f

    // Last violation metrics
    var lastMetrics: ViolationMetrics = ViolationMetrics()
        private set

    var onStateChangedListener: ((AlarmState) -> Unit)? = null
    var onAlarmTriggeredListener: ((ViolationMetrics) -> Unit)? = null

    fun arm(currentPitch: Float, currentRoll: Float, currentYaw: Float, ax: Float, ay: Float, az: Float) {
        refPitch = currentPitch
        refRoll = currentRoll
        refYaw = currentYaw
        refAccelNorm = sqrt(ax * ax + ay * ay + az * az)

        setState(AlarmState.ARMADO)
    }

    fun disarm() {
        setState(AlarmState.DESARMADO)
    }

    fun resetAlarm(currentPitch: Float, currentRoll: Float, currentYaw: Float, ax: Float, ay: Float, az: Float) {
        arm(currentPitch, currentRoll, currentYaw, ax, ay, az)
    }

    private fun setState(newState: AlarmState) {
        if (state != newState) {
            state = newState
            onStateChangedListener?.invoke(newState)
        }
    }

    fun update(pitch: Float, roll: Float, yaw: Float, ax: Float, ay: Float, az: Float): Boolean {
        if (state != AlarmState.ARMADO) return false

        val dPitch = abs(pitch - refPitch)
        val dRoll = abs(roll - refRoll)

        // Yaw circular difference (-180 to 180)
        var dYaw = abs(yaw - refYaw)
        if (dYaw > 180f) dYaw = 360f - dYaw

        val currentAccelNorm = sqrt(ax * ax + ay * ay + az * az)
        val dAccel = abs(currentAccelNorm - refAccelNorm)

        val pitchViolated = dPitch > angleThresholdDegrees
        val rollViolated = dRoll > angleThresholdDegrees
        val yawViolated = dYaw > angleThresholdDegrees
        val accelViolated = dAccel > accelThresholdG

        if (pitchViolated || rollViolated || yawViolated || accelViolated) {
            val causeList = mutableListOf<String>()
            if (pitchViolated) causeList.add("Tilt Pitch (%.1f°)".format(dPitch))
            if (rollViolated) causeList.add("Tilt Roll (%.1f°)".format(dRoll))
            if (yawViolated) causeList.add("Rotation Yaw (%.1f°)".format(dYaw))
            if (accelViolated) causeList.add("Impact (%.2f g)".format(dAccel))

            lastMetrics = ViolationMetrics(
                deltaPitch = dPitch,
                deltaRoll = dRoll,
                deltaYaw = dYaw,
                deltaAccel = dAccel,
                cause = causeList.joinToString(", ")
            )

            setState(AlarmState.ALARMADO)
            onAlarmTriggeredListener?.invoke(lastMetrics)
            return true
        }

        return false
    }
}
