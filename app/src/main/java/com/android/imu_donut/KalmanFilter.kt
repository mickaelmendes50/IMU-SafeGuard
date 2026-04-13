package com.android.imu_donut
import kotlin.math.*

class KalmanFilter(
    private val Q_angle: Double = 0.001,
    private val Q_bias: Double = 0.003,
    private val R_angle: Double = 0.05     // Lower = trust accel more
) {
    private var angle = 0.0
    private var bias = 0.0
    private var rate = 0.0

    private var P00 = 1.0
    private var P01 = 0.0
    private var P10 = 0.0
    private var P11 = 1.0

    private var lastNanos = 0L
    private var initialized = false

    fun reset() {
        angle = 0.0
        bias = 0.0
        rate = 0.0
        P00 = 1.0
        P01 = 0.0
        P10 = 0.0
        P11 = 1.0
        lastNanos = 0L
        initialized = false
    }

    fun update(gyroRate: Float, accelAngle: Float): Float {
        val now = System.nanoTime()
        val dt = if (!initialized) {
            lastNanos = now
            initialized = true
            0.016
        } else {
            val dtSec = (now - lastNanos) / 1_000_000_000.0
            lastNanos = now
            dtSec
        }

        if (dt <= 0.0 || dt > 0.1) {
            if (dt > 0.1) reset()           // Full reset on long gap
            return angle.toFloat()
        }

        val gyro = gyroRate.toDouble().coerceIn(-2000.0, 2000.0)
        val accel = accelAngle.toDouble().coerceIn(-90.0, 90.0)

        // === Predict ===
        rate = gyro - bias
        angle += rate * dt

        // Predict covariance
        val dt2 = dt * dt
        P00 += dt * (dt * P11 - P01 - P10) + Q_angle * dt2
        P01 -= dt * P11
        P10 -= dt * P11
        P11 += Q_bias * dt

        // === Update ===
        val S = P00 + R_angle
        val K0 = P00 / S
        val K1 = P10 / S

        val innovation = accel - angle

        angle += K0 * innovation
        bias += K1 * innovation

        P00 -= K0 * P00
        P01 -= K0 * P01
        P10 -= K1 * P00
        P11 -= K1 * P01

        return angle.toFloat()
    }

//    fun getBias(): Float = bias.toFloat()
//    fun getRate(): Float = rate.toFloat()
}