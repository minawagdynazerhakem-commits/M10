package com.example.ui.navigation

/**
 * All 14 M10 — Beyond Control screens.
 */
object M10Routes {
    const val SPLASH = "splash"
    const val QR_PAIRING = "qr_pairing"
    const val HOME_DASHBOARD = "home_dashboard"
    const val M10_AI = "m10_ai"
    const val MULTI_DEVICE_MANAGER = "multi_device_manager"
    const val DEVICE_CONTROL = "device_control"
    const val SCREEN_SHARING = "screen_sharing"
    const val CAMERA_CONTROL = "camera_control"
    const val FILE_TRANSFER = "file_transfer"
    const val REMOTE_ACCESS = "remote_access"
    const val M10_TOOLS = "m10_tools"
    const val NOTIFICATIONS_ACTIVITY = "notifications_activity"
    const val SETTINGS = "settings"
    const val PERMISSIONS_SECURITY = "permissions_security"

    val primaryTabs = setOf(
        HOME_DASHBOARD,
        MULTI_DEVICE_MANAGER,
        M10_AI,
        M10_TOOLS,
        PERMISSIONS_SECURITY
    )
}
