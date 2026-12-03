package com.typeassist.app.utils

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs

/**
 * ============================== DEVICE PROFILE ==============================
 *
 * What this phone can run, read once and derived into a capability tier. The tier drives the model
 * recommendations on the Local model screen: which GGUF sizes get a green badge, how many threads
 * llama.cpp should use, and whether GPU acceleration is a sensible default.
 *
 * The numbers are deliberately conservative: a model that "fits" on paper still has to share the
 * phone with the system, the app and the keyboard, so only about 60% of total RAM is treated as
 * usable for inference.
 */
data class DeviceProfile(
    val totalRamBytes: Long,
    val freeRamBytes: Long,
    val cores: Int,
    val is64Bit: Boolean,
    val socModel: String,
    val hasVulkan: Boolean,
    val freeStorageBytes: Long
) {
    val totalRamGb: Double get() = totalRamBytes / GB
    val freeStorageGb: Double get() = freeStorageBytes / GB

    companion object {
        private const val GB = 1024.0 * 1024.0 * 1024.0

        /** The share of total RAM the model plus its working set may claim. */
        const val USABLE_RAM_FRACTION = 0.6

        fun read(context: Context): DeviceProfile {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo().also { activityManager?.getMemoryInfo(it) }
            val pm = context.packageManager
            val hasVulkan = try {
                pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
            } catch (e: Exception) {
                false
            }
            val freeStorage = try {
                StatFs(context.filesDir.path).availableBytes
            } catch (e: Exception) {
                0L
            }
            val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL
            } else {
                Build.HARDWARE
            }
            return DeviceProfile(
                totalRamBytes = memoryInfo.totalMem,
                freeRamBytes = memoryInfo.availMem,
                cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
                is64Bit = Build.SUPPORTED_ABIS.any { it.contains("arm64") || it.contains("x86_64") },
                socModel = soc.orEmpty().ifBlank { "unknown chipset" },
                hasVulkan = hasVulkan,
                freeStorageBytes = freeStorage
            )
        }
    }
}

/** Capability tiers, from the smallest phone to a flagship. */
enum class LocalTier(val label: String, val maxParamsB: Double, val description: String) {
    MINIMAL("Minimal", 1.0, "Comfortable with models up to about 1B parameters."),
    LIGHT("Light", 3.0, "Comfortable with models up to about 3B parameters."),
    COMFORTABLE("Comfortable", 7.0, "Comfortable with models up to about 7B parameters."),
    POWER("Power", 13.0, "Runs 7B models with ease; 13B is possible but tight.");

    companion object {
        /** The tier for a device: the largest tier whose parameter ceiling the RAM can carry. */
        fun forProfile(profile: DeviceProfile): LocalTier {
            val usableParamsB = usableRamBytes(profile) * PARAMS_PER_BYTE_4BIT / GB_DIV
            return when {
                usableParamsB >= POWER.maxParamsB -> POWER
                usableParamsB >= COMFORTABLE.maxParamsB -> COMFORTABLE
                usableParamsB >= LIGHT.maxParamsB -> LIGHT
                else -> MINIMAL
            }
        }

        internal const val GB_DIV = 1024.0 * 1024.0 * 1024.0

        /** A 4-bit quantised parameter costs roughly 0.6 bytes in the file and in memory. */
        const val PARAMS_PER_BYTE_4BIT = 1.0 / 0.6

        fun usableRamBytes(profile: DeviceProfile): Long =
            (profile.totalRamBytes * DeviceProfile.USABLE_RAM_FRACTION).toLong()
    }
}
