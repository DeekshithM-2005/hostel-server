package com.hostelcare.util

import android.os.Build
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceSecurityStatus(
    val isRooted: Boolean = false,
    val isEmulator: Boolean = false,
    val reasons: List<String> = emptyList()
) {
    val hasRiskWarning: Boolean get() = isRooted || isEmulator
}

data class DeviceBuildInfo(
    val tags: String = Build.TAGS.orEmpty(),
    val fingerprint: String = Build.FINGERPRINT.orEmpty(),
    val model: String = Build.MODEL.orEmpty(),
    val manufacturer: String = Build.MANUFACTURER.orEmpty(),
    val brand: String = Build.BRAND.orEmpty(),
    val device: String = Build.DEVICE.orEmpty(),
    val product: String = Build.PRODUCT.orEmpty(),
    val hardware: String = Build.HARDWARE.orEmpty()
)

/**
 * Evaluates device integrity signals (root binaries/test-keys and emulator fingerprints)
 * off the UI thread so the app can surface a security warning without blocking startup.
 */
@Singleton
class DeviceSecurityChecker @Inject constructor() {

    fun checkDevice(
        buildInfo: DeviceBuildInfo = DeviceBuildInfo(),
        pathExists: (String) -> Boolean = { path -> runCatching { File(path).exists() }.getOrDefault(false) }
    ): DeviceSecurityStatus {
        val reasons = mutableListOf<String>()

        val hasTestKeys = buildInfo.tags.contains("test-keys", ignoreCase = true)
        if (hasTestKeys) {
            reasons.add("Device firmware signed with test-keys")
        }

        val detectedRootPath = ROOT_BINARY_PATHS.firstOrNull { pathExists(it) }
        if (detectedRootPath != null) {
            reasons.add("Privileged binary present ($detectedRootPath)")
        }

        val isRooted = hasTestKeys || detectedRootPath != null

        val isEmulator = isEmulatorBuild(buildInfo)
        if (isEmulator) {
            reasons.add("Virtual or emulator environment detected (${buildInfo.model.ifBlank { buildInfo.hardware }})")
        }

        return DeviceSecurityStatus(
            isRooted = isRooted,
            isEmulator = isEmulator,
            reasons = reasons
        )
    }

    private fun isEmulatorBuild(info: DeviceBuildInfo): Boolean {
        val fp = info.fingerprint.lowercase()
        val model = info.model.lowercase()
        val manufacturer = info.manufacturer.lowercase()
        val brand = info.brand.lowercase()
        val device = info.device.lowercase()
        val product = info.product.lowercase()
        val hardware = info.hardware.lowercase()

        return fp.startsWith("generic") ||
            fp.startsWith("unknown") ||
            fp.contains("emulator") ||
            model.contains("google_sdk") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            manufacturer.contains("genymotion") ||
            (brand.startsWith("generic") && device.startsWith("generic")) ||
            product.contains("sdk") ||
            product.contains("vbox86p") ||
            product.contains("emulator") ||
            product.contains("simulator") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu")
    }

    companion object {
        private val ROOT_BINARY_PATHS = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su",
            "/system/bin/magisk",
            "/sbin/magisk"
        )
    }
}
