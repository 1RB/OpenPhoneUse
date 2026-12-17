package com.phoneuse.risk

/**
 * Android's own install and permission dialogs, known by their package, never by what they say. A touch there can hand
 * over the phone, so it always asks the user whatever the model declares.
 */
object SystemSurface {
    private val PERMISSION = setOf(
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.samsung.android.permissioncontroller",
    )

    fun isInstaller(packageName: String?): Boolean = packageName?.lowercase()?.contains("packageinstaller") == true

    fun isPermission(packageName: String?): Boolean = packageName?.lowercase() in PERMISSION

    fun asks(packageName: String?): Boolean = isInstaller(packageName) || isPermission(packageName)
}
