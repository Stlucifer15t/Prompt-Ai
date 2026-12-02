package com.typeassist.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM tests for the model fit engine: filename parsing, memory estimates and the verdicts the
 * Discover tab shows. The numbers are the contract - changing them changes what users are told.
 */
class ModelFitTest {

    private fun profile(ramGb: Double, cores: Int = 8, is64Bit: Boolean = true) = DeviceProfile(
        totalRamBytes = (ramGb * 1024 * 1024 * 1024).toLong(),
        freeRamBytes = (ramGb * 1024 * 1024 * 1024 / 2).toLong(),
        cores = cores,
        is64Bit = is64Bit,
        socModel = "test",
        hasVulkan = false,
        freeStorageBytes = (64L * 1024 * 1024 * 1024)
    )

    // --- Filename parsing ----------------------------------------------------------------------

    @Test
    fun parseExtractsParamsAndQuant() {
        val info = ModelInfo.parse("Llama-3.2-3B-Instruct-Q4_K_M.gguf")
        assertNotNull(info)
        assertEquals(3.0, info!!.paramsB!!, 0.001)
        assertEquals("Q4_K_M", info.quant)
    }

    @Test
    fun parseHandlesDecimalParams() {
        val info = ModelInfo.parse("Qwen2.5-0.5B-Instruct-Q8_0.gguf")
        assertNotNull(info)
        assertEquals(0.5, info!!.paramsB!!, 0.001)
        assertEquals("Q8_0", info.quant)
    }

    @Test
    fun parseReturnsNullWithoutAnyHint() {
        assertNull(ModelInfo.parse("mystery-model.gguf"))
    }

    @Test
    fun quantCostsMatchFamilies() {
        assertEquals(0.57, ModelInfo.quantBytesPerParam("Q4_K_M"), 0.001)
        assertEquals(0.85, ModelInfo.quantBytesPerParam("Q8_0"), 0.001)
        assertEquals(2.0, ModelInfo.quantBytesPerParam("F16"), 0.001)
        assertEquals(0.3, ModelInfo.quantBytesPerParam("IQ2_XS"), 0.001)
    }

    // --- Tiers ----------------------------------------------------------------------------------

    @Test
    fun tiersFollowRam() {
        assertEquals(LocalTier.MINIMAL, LocalTier.forProfile(profile(2.0)))
        assertEquals(LocalTier.LIGHT, LocalTier.forProfile(profile(4.0)))
        assertEquals(LocalTier.COMFORTABLE, LocalTier.forProfile(profile(8.0)))
        assertEquals(LocalTier.POWER, LocalTier.forProfile(profile(16.0)))
    }

    // --- Verdicts --------------------------------------------------------------------------------

    @Test
    fun smallModelFitsBigPhone() {
        val info = ModelInfo.parse("Qwen2.5-0.5B-Instruct-Q4_K_M.gguf")!!
        val fit = ModelFitEngine.fit(info, 400L * 1024 * 1024, profile(8.0))
        assertEquals(FitVerdict.GREAT, fit.verdict)
    }

    @Test
    fun bigModelDoesNotFitSmallPhone() {
        val info = ModelInfo.parse("Meta-Llama-3.1-8B-Instruct-Q4_K_M.gguf")!!
        val fit = ModelFitEngine.fit(info, 4900L * 1024 * 1024, profile(2.0))
        assertEquals(FitVerdict.TOO_BIG, fit.verdict)
    }

    @Test
    fun midModelIsTightOnTheEdge() {
        // 3B Q4_K_M ≈ 1.8 GB weights + 0.8 GB working set ≈ 2.6 GB; usable on a 4 GB phone is
        // 2.4 GB, so this must not claim "runs great".
        val info = ModelInfo.parse("Llama-3.2-3B-Instruct-Q4_K_M.gguf")!!
        val fit = ModelFitEngine.fit(info, 2000L * 1024 * 1024, profile(4.0))
        assertTrue(fit.verdict != FitVerdict.GREAT)
    }

    @Test
    fun sizeAloneDecidesWhenNameSaysNothing() {
        // 300 MB of weights + the working set fits a 4 GB phone with room to spare.
        val fit = ModelFitEngine.fit(null, 300L * 1024 * 1024, profile(4.0))
        assertEquals(FitVerdict.GREAT, fit.verdict)
    }

    @Test
    fun storageShortfallIsTooBig() {
        val info = ModelInfo.parse("Qwen2.5-7B-Instruct-Q4_K_M.gguf")!!
        val tight = profile(8.0).copy(freeStorageBytes = 1024L * 1024 * 1024)
        val fit = ModelFitEngine.fit(info, 4700L * 1024 * 1024, tight)
        assertEquals(FitVerdict.TOO_BIG, fit.verdict)
        assertTrue(fit.reason.contains("storage"))
    }

    @Test
    fun recommendedThreadsStaySane() {
        val (threads, gpu) = ModelFitEngine.recommendedSettings(profile(8.0, cores = 8))
        assertEquals(6, threads)
        assertEquals(false, gpu)
    }
}
