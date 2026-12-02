package com.typeassist.app.ui

/**
 * ============================== ACCENT PRESETS ==============================
 *
 * A colour preset swaps the app's accent hue without touching anything else: the graphite surfaces,
 * the type and the layout stay exactly as they are. The default is the Electric Lime ramp; Ocean,
 * Sunset and Mono re-voice the same design in a different hue.
 *
 * Every preset is one eleven-stop ramp of a single hue, used the same way LimeScale is used: the
 * luminous stops (200-400) carry the accent in dark themes, the deep stops (600-800) carry it in
 * the light theme, so contrast stays correct in Light, Dark and AMOLED alike.
 */
data class AccentRamp(
    val c50: Int,
    val c100: Int,
    val c200: Int,
    val c300: Int,
    val c400: Int,
    val c500: Int,
    val c600: Int,
    val c700: Int,
    val c800: Int,
    val c900: Int,
    val c950: Int
)

data class AccentPreset(
    val id: String,
    val label: String,
    val description: String,
    val ramp: AccentRamp
) {
    /** A representative colour for pickers and swatches: vivid in dark mode, deep in light. */
    val swatch: Int get() = ramp.c500
}

object AccentPresets {
    private val LIME_RAMP = AccentRamp(
        c50 = LimeScale.LIME_50,
        c100 = LimeScale.LIME_100,
        c200 = LimeScale.LIME_200,
        c300 = LimeScale.LIME_300,
        c400 = LimeScale.LIME_400,
        c500 = LimeScale.LIME_500,
        c600 = LimeScale.LIME_600,
        c700 = LimeScale.LIME_700,
        c800 = LimeScale.LIME_800,
        c900 = LimeScale.LIME_900,
        c950 = LimeScale.LIME_950
    )

    /** Cool deep-water blue. */
    private val OCEAN_RAMP = AccentRamp(
        c50 = 0xFFEAF6FE.toInt(),
        c100 = 0xFFD2ECFC.toInt(),
        c200 = 0xFFA6D9F8.toInt(),
        c300 = 0xFF6FBFF2.toInt(),
        c400 = 0xFF3DA2E4.toInt(),
        c500 = 0xFF1E85C7.toInt(),
        c600 = 0xFF17689E.toInt(),
        c700 = 0xFF14527C.toInt(),
        c800 = 0xFF124163.toInt(),
        c900 = 0xFF0F324C.toInt(),
        c950 = 0xFF0A2133.toInt()
    )

    /** Warm evening amber. */
    private val SUNSET_RAMP = AccentRamp(
        c50 = 0xFFFFF6E5.toInt(),
        c100 = 0xFFFEebC2.toInt(),
        c200 = 0xFFFDd78A.toInt(),
        c300 = 0xFFFBBF51.toInt(),
        c400 = 0xFFF7A424.toInt(),
        c500 = 0xFFE6870E.toInt(),
        c600 = 0xFFB9680B.toInt(),
        c700 = 0xFF8F500C.toInt(),
        c800 = 0xFF6E3F0D.toInt(),
        c900 = 0xFF54310D.toInt(),
        c950 = 0xFF382008.toInt()
    )

    /** No hue at all: the accent becomes graphite, and the app goes monochrome. */
    private val MONO_RAMP = AccentRamp(
        c50 = 0xFFF4F5F7.toInt(),
        c100 = 0xFFE7E9ED.toInt(),
        c200 = 0xFFCDD1D8.toInt(),
        c300 = 0xFFAEB4BF.toInt(),
        c400 = 0xFF8A9099.toInt(),
        c500 = 0xFF5A606B.toInt(),
        c600 = 0xFF474C55.toInt(),
        c700 = 0xFF363B43.toInt(),
        c800 = 0xFF2A2E35.toInt(),
        c900 = 0xFF1E2126.toInt(),
        c950 = 0xFF14161A.toInt()
    )

    val ALL = listOf(
        AccentPreset("lime", "Electric Lime", "The app's original accent.", LIME_RAMP),
        AccentPreset("ocean", "Ocean", "Cool deep-water blue.", OCEAN_RAMP),
        AccentPreset("sunset", "Sunset", "Warm evening amber.", SUNSET_RAMP),
        AccentPreset("mono", "Mono", "Graphite only - no colour at all.", MONO_RAMP)
    )

    fun forId(id: String?): AccentPreset = ALL.firstOrNull { it.id == id?.lowercase() } ?: ALL.first()

    /** The stored value a preset id stands for; anything unknown is the default lime. */
    fun sanitize(value: String?): String = if (ALL.any { it.id == value?.lowercase() }) {
        value!!.lowercase()
    } else {
        "lime"
    }
}
