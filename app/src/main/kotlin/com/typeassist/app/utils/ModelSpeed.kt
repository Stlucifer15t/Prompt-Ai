package com.typeassist.app.utils

import android.content.Context

/**
 * ============================== MODEL SPEED ==============================
 *
 * Measured generation speed per model, in tokens per second. The numbers come from real
 * generations (the local client times every call), not from a synthetic benchmark, so they reflect
 * what this phone actually does with this model - including thermal throttling and background
 * load. The estimate for catalogue models is interpolated from measured models of similar size.
 */
object ModelSpeed {

    private const val PREFS = "ModelSpeed"

    /** A measurement shorter than this is noise (a cached or aborted generation). */
    private const val MIN_ELAPSED_MS = 500L

    fun record(context: Context, modelName: String, elapsedMs: Long, generatedChars: Int) {
        if (elapsedMs < MIN_ELAPSED_MS || generatedChars <= 0) return
        // Rough token estimate: ~4 characters per token for the languages these models write.
        val tokens = generatedChars / 4.0
        val tokPerSec = tokens / (elapsedMs / 1000.0)
        if (tokPerSec <= 0.0 || tokPerSec > 500.0) return
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putFloat(key(modelName), tokPerSec.toFloat())
                .apply()
        } catch (e: Exception) {
            // A speed figure is never worth failing a generation over.
        }
    }

    /** The measured speed for one model, or null when it has never been measured. */
    fun get(context: Context, modelName: String): Float? = try {
        val value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(key(modelName), -1f)
        if (value > 0f) value else null
    } catch (e: Exception) {
        null
    }

    /**
     * An estimate for a model of [paramsB] billion parameters, taken from the closest measured
     * model. Speed falls roughly inversely with size, so the nearest measurement is the best
     * guess available. Null when nothing has been measured yet.
     */
    fun estimateForParams(context: Context, paramsB: Double?): Float? {
        if (paramsB == null) return null
        val prefs = try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        } catch (e: Exception) {
            return null
        }
        val all = prefs.all
        var best: Pair<Double, Float>? = null
        for ((key, value) in all) {
            val speed = (value as? Float) ?: continue
            val modelParams = ModelInfo.parse(key)?.paramsB ?: continue
            val distance = kotlin.math.abs(modelParams - paramsB)
            if (best == null || distance < best.first) best = Pair(distance, speed)
        }
        return best?.second
    }

    private fun key(modelName: String): String = modelName.substringAfterLast('/').take(120)
}
