package com.sudowind.foldautorotator.ui

data class MainUiState(
    val isServiceEnabled: Boolean = false,
    val isAutoRotationEnabled: Boolean = false,
    val hasWriteSettingsPermission: Boolean = false,
    val isFoldableDevice: Boolean = false,
    val currentRotation: Int = 0,
    val hasForegroundServicePermission: Boolean = false,
    val hasSensorPermission: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val isDebugModeEnabled: Boolean = false,
    val isAccessibilityServiceEnabled: Boolean = false
)