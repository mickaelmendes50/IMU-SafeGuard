package com.android.imu_donut;

interface IIMU {
    // Accelerometer (returns values in g-force)
    float getAccelX();
    float getAccelY();
    float getAccelZ();

    // Gyroscope (returns values in degrees per second)
    float getGyroX();
    float getGyroY();
    float getGyroZ();

    // Magnetometer (returns values in gauss)
    float getMagX();
    float getMagY();
    float getMagZ();

    // Calibration methods
    void calibrateAccelerometer();
    void calibrateGyroscope();
    void calibrateMagnetometer();
    void resetCalibration();

    // Utility methods
    boolean isInitialized();
    String getSensorInfo();
}