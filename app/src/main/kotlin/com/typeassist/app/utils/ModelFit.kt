package com.typeassist.app.utils

/**
 * ============================== MODEL FIT ==============================
 *
 * Answers "will this model run on this phone?" before anything is downloaded.
 *
 * The GGUF filename is the only structured hint most models offer - `Llama-3.2-3B-Q4_K_M.gguf`
 * carries the parameter count and the quantisation - so that is what is parsed. The estimate is a
 * heuristic and is labelled as one: a Q4_K_M byte costs about 0.6 bytes of memory per parameter,
 * plus a working set for the context and the runtime.
 */
data class ModelInfo(
    /** Parameter count in billions, e.g. 0.5 for Qwen-0.5B. Null when the name does not say. */
    val paramsB: Double?,
    /** Quantisation tag as written in the filename, e.g. "Q4_K_M". Null when absent. */
    val quant: String?,
    val fileName: String
) {
    /** Memory the model weights need, in bytes. Falls back to a 4-bit estimate. */
    fun weightBytes(): Long {
        val params = paramsB ?: return 0L
        val bytesPerParam = quant?.let { quantBytesPerParam(it) } ?: DEFAULT_BYTES_PER_PARAM
        return (params * bytesPerParam * GB).toLong()
    }

    companion object {
        private const val GB = 1024.0 * 1024.0 * 1024.0

        /** Bytes of memory per parameter for a 4-bit quant, the common case. */
        const val DEFAULT_BYTES_PER_PARAM = 0.6

        /**
         * Memory cost per parameter by quant family. Rough on purpose: the K-quants mix block
         * sizes, so these are the mid-points of each family.
         */
        fun quantBytesPerParam(quant: String): Double {
            val q = quant.uppercase()
            return when {
                q.startsWith("IQ2") || q.startsWith("Q2") -> 0.3
                q.startsWith("IQ3") || q.startsWith("Q3") -> 0.42
                q.startsWith("Q4") -> 0.57
                q.startsWith("Q5") -> 0.68
                q.startsWith("Q6") -> 0.78
                q.startsWith("Q8") -> 0.85
                q.contains("F16") || q.contains("FP16") || q.contains("BF16") -> 2.0
                else -> DEFAULT_BYTES_PER_PARAM
            }
        }

        /**
         * Parses a GGUF filename for the parameter count and quantisation. Returns null when the
         * name carries neither - such a file can still be judged by its size alone.
         */
        fun parse(fileName: String): ModelInfo? {
            val paramsRegex = Regex("""(\d+(?:\.\d+)?)\s*[bB]\b""")
            val quantRegex = Regex("""\b(I?Q[2-8]_[A-Z0-9_]+|F16|FP16|BF16|F32)\b""")
            val params = paramsRegex.find(fileName)?.groupValues?.get(1)?.toDoubleOrNull()
            val quant = quantRegex.find(fileName)?.groupValues?.get(1)
            if (params == null && quant == null) return null
            return ModelInfo(params, quant, fileName)
        }
    }
}

/** The verdict for one model on one phone. */
enum class FitVerdict(val label: String) {
    GREAT("Runs great"),
    TIGHT("Might struggle"),
    TOO_BIG("Too big")
}

data class ModelFit(
    val verdict: FitVerdict,
    /** Total estimated memory need: weights + context + runtime working set. */
    val estimatedRamBytes: Long,
    /** One line a user can act on. */
    val reason: String
)

object ModelFitEngine {

    /** Runtime overhead on top of the weights: context, KV cache, compute buffers. */
    private const val WORKING_SET_BYTES = 0.8 * 1024 * 1024 * 1024

    /** A model using more than this share of usable RAM is flagged as tight. */
    private const val TIGHT_SHARE = 0.75

    /**
     * Judges a model by its parsed info, or by its file size when the name says nothing (a file
     * needs roughly its own size in memory plus the working set).
     */
    fun fit(
        model: ModelInfo?,
        fileSizeBytes: Long,
        profile: DeviceProfile
    ): ModelFit {
        val usable = LocalTier.usableRamBytes(profile)
        val weights = model?.weightBytes()?.takeIf { it > 0 } ?: fileSizeBytes
        val need = weights + WORKING_SET_BYTES.toLong()
        val sizeGb = need / (1024.0 * 1024.0 * 1024.0)

        if (!profile.is64Bit) {
            return ModelFit(
                FitVerdict.TOO_BIG,
                need,
                "This phone runs 32-bit apps, and the on-device engine needs 64-bit."
            )
        }
        if (fileSizeBytes > 0 && fileSizeBytes > profile.freeStorageBytes) {
            return ModelFit(
                FitVerdict.TOO_BIG,
                need,
                "Needs ${fmt(sizeGb)} GB of storage, and ${fmt(profile.freeStorageGb)} GB is free."
            )
        }

        val share = if (usable > 0) need.toDouble() / usable else 1.0
        return when {
            share > 1.0 -> ModelFit(
                FitVerdict.TOO_BIG,
                need,
                "Needs about ${fmt(sizeGb)} GB of memory; this phone can spare " +
                    "${fmt(usable / (1024.0 * 1024.0 * 1024.0))} GB."
            )
            share > TIGHT_SHARE -> ModelFit(
                FitVerdict.TIGHT,
                need,
                "Fits, but expect slow answers and little headroom (${sizeGb.toInt()} GB model)."
            )
            else -> ModelFit(
                FitVerdict.GREAT,
                need,
                "Fits comfortably (about ${fmt(sizeGb)} GB of memory)."
            )
        }
    }

    private fun fmt(value: Double): String = String.format(java.util.Locale.US, "%.1f", value)

    /** The settings one-tap setup writes for a freshly downloaded model. */
    fun recommendedSettings(profile: DeviceProfile): Pair<Int, Boolean> {
        val threads = (profile.cores - 2).coerceIn(2, 8)
        // GPU offload is only a default where Vulkan is present; llama.cpp falls back to CPU
        // cleanly, but a conservative default keeps first-run answers fast and predictable.
        return Pair(threads, profile.hasVulkan)
    }
}
