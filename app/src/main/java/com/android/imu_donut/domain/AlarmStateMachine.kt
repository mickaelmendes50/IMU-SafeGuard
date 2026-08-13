package com.android.imu_donut.domain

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

    // Robust Kalman-filtered tilt and impact thresholds (immune to indoor magnetometer noise)
    var pitchThresholdDegrees: Float = 12.0f   // Max allowed Pitch tilt deviation (12 deg)
    var rollThresholdDegrees: Float = 12.0f    // Max allowed Roll tilt deviation (12 deg)
    var accelImpactThresholdG: Float = 0.80f   // Max allowed sudden impact/acceleration spike (0.8g)

    // Reference values captured when ARMED
    private var refPitch: Float = 0f
    private var refRoll: Float = 0f
    private var refYaw: Float = 0f
    private var refAccelNorm: Float = 1.0f

    private var armTimestamp: Long = 0L
    private val gracePeriodMs: Long = 1000L // 1 second settling grace period after arming

    // Last violation metrics
    var lastMetrics: ViolationMetrics = ViolationMetrics()
        private set

    var onStateChangedListener: ((AlarmState) -> Unit)? = null
    var onAlarmTriggeredListener: ((ViolationMetrics) -> Unit)? = null

    fun arm(currentPitch: Float, currentRoll: Float, currentYaw: Float, ax: Float, ay: Float, az: Float) {
        refPitch = currentPitch
        refRoll = currentRoll
        refYaw = currentYaw

        val norm = sqrt(ax * ax + ay * ay + az * az)
        refAccelNorm = if (norm > 0.1f) norm else 1.0f
        armTimestamp = System.currentTimeMillis()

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

        // Grace period to ignore touch/button tap vibration upon arming
        if (System.currentTimeMillis() - armTimestamp < gracePeriodMs) {
            return false
        }

        // 1. Angular Deviation (Kalman Filtered Pitch & Roll)
        val dPitch = abs(pitch - refPitch)
        val dRoll = abs(roll - refRoll)

        var dYaw = abs(yaw - refYaw)
        if (dYaw > 180f) dYaw = 360f - dYaw

        // 2. Acceleration Vector Norm Deviation (Sudden Impact Spike)
        val currentNorm = sqrt(ax * ax + ay * ay + az * az)
        val dAccel = abs(currentNorm - refAccelNorm)

        // Violations evaluation (Pitch & Roll filtered by Kalman are ultra-stable)
        val pitchViolated = dPitch > pitchThresholdDegrees
        val rollViolated = dRoll > rollThresholdDegrees
        val accelImpactViolated = dAccel > accelImpactThresholdG

        if (pitchViolated || rollViolated || accelImpactViolated) {
            val causeList = mutableListOf<String>()
            if (pitchViolated) causeList.add("Inclinação Pitch (%.1f°)".format(dPitch))
            if (rollViolated) causeList.add("Inclinação Roll (%.1f°)".format(dRoll))
            if (accelImpactViolated) causeList.add("Impacto Severo (%.2fg)".format(dAccel))

            lastMetrics = ViolationMetrics(
                deltaPitch = dPitch,
                deltaRoll = dRoll,
                deltaYaw = dYaw,
                deltaAccel = dAccel,
                gyroMagnitude = 0f,
                cause = causeList.joinToString(", ")
            )

            setState(AlarmState.ALARMADO)
            onAlarmTriggeredListener?.invoke(lastMetrics)
            return true
        }

        return false
    }
}
