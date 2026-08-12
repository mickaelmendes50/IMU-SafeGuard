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
    val gyroMagnitude: Float = 0f,
    val cause: String = ""
)

class AlarmStateMachine {

    var state: AlarmState = AlarmState.DESARMADO
        private set

    // Sensitivity thresholds
    var angleThresholdDegrees: Float = 8.0f       // Max allowed tilt angle deviation
    var linearAccelThresholdG: Float = 0.15f      // Max allowed individual linear acceleration change (detects horizontal sliding)
    var gyroMotionThresholdDegSec: Float = 20.0f  // Max allowed angular motion speed during movement

    // Reference values captured when ARMED
    private var refPitch: Float = 0f
    private var refRoll: Float = 0f
    private var refYaw: Float = 0f
    private var refAx: Float = 0f
    private var refAy: Float = 0f
    private var refAz: Float = 1.0f

    // Last violation metrics
    var lastMetrics: ViolationMetrics = ViolationMetrics()
        private set

    var onStateChangedListener: ((AlarmState) -> Unit)? = null
    var onAlarmTriggeredListener: ((ViolationMetrics) -> Unit)? = null

    fun arm(currentPitch: Float, currentRoll: Float, currentYaw: Float, ax: Float, ay: Float, az: Float) {
        refPitch = currentPitch
        refRoll = currentRoll
        refYaw = currentYaw
        refAx = ax
        refAy = ay
        refAz = az

        setState(AlarmState.ARMADO)
    }

    fun disarm() {
        setState(AlarmState.DESARMADO)
    }

    private fun setState(newState: AlarmState) {
        if (state != newState) {
            state = newState
            onStateChangedListener?.invoke(newState)
        }
    }

    fun update(
        pitch: Float, roll: Float, yaw: Float,
        ax: Float, ay: Float, az: Float,
        gx: Float = 0f, gy: Float = 0f, gz: Float = 0f
    ): Boolean {
        if (state != AlarmState.ARMADO) return false

        // 1. Angular Deviation (Tilt/Rotation)
        val dPitch = abs(pitch - refPitch)
        val dRoll = abs(roll - refRoll)

        var dYaw = abs(yaw - refYaw)
        if (dYaw > 180f) dYaw = 360f - dYaw

        // 2. Individual Linear Acceleration Deltas (Detects horizontal sliding/dragging along X, Y, Z axes)
        val dAx = abs(ax - refAx)
        val dAy = abs(ay - refAy)
        val dAz = abs(az - refAz)
        val maxLinearDeltaG = maxOf(dAx, dAy, dAz)

        // 3. Gyroscope Motion Velocity Magnitude
        val gyroMag = abs(gx) + abs(gy) + abs(gz)

        // Violations evaluation
        val pitchViolated = dPitch > angleThresholdDegrees
        val rollViolated = dRoll > angleThresholdDegrees
        val yawViolated = dYaw > angleThresholdDegrees
        val linearAccelViolated = maxLinearDeltaG > linearAccelThresholdG
        val gyroMotionViolated = gyroMag > gyroMotionThresholdDegSec

        if (pitchViolated || rollViolated || yawViolated || linearAccelViolated || gyroMotionViolated) {
            val causeList = mutableListOf<String>()
            if (pitchViolated) causeList.add("Inclinação Pitch (%.1f°)".format(dPitch))
            if (rollViolated) causeList.add("Inclinação Roll (%.1f°)".format(dRoll))
            if (yawViolated) causeList.add("Rotação Yaw (%.1f°)".format(dYaw))
            if (linearAccelViolated) causeList.add("Arrasto/Deslocamento (%.2fg)".format(maxLinearDeltaG))
            if (gyroMotionViolated) causeList.add("Vibração de Movimento (%.0f°/s)".format(gyroMag))

            lastMetrics = ViolationMetrics(
                deltaPitch = dPitch,
                deltaRoll = dRoll,
                deltaYaw = dYaw,
                deltaAccel = maxLinearDeltaG,
                gyroMagnitude = gyroMag,
                cause = causeList.joinToString(", ")
            )

            setState(AlarmState.ALARMADO)
            onAlarmTriggeredListener?.invoke(lastMetrics)
            return true
        }

        return false
    }
}
