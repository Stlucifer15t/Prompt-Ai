package com.typeassist.app.ui

/**
 * ============================== VISUAL STYLES ==============================
 *
 * A visual style changes how the app is *drawn*, not what it contains: the corner ladder, and with
 * it the whole personality of the interface. The default is the shipped Graphite look; Soft rounds
 * everything off; Sharp tightens it into a precise, minimal grid. Colour is not touched here -
 * styles combine freely with the Light/Dark/AMOLED modes and the accent presets.
 */
data class VisualStyle(
    val id: String,
    val label: String,
    val description: String,
    /** Corners: chips and icon tiles, controls (buttons, fields), cards, hero surfaces. */
    val chip: Int,
    val control: Int,
    val card: Int,
    val hero: Int
)

object VisualStyles {
    val ALL = listOf(
        VisualStyle(
            id = "default",
            label = "Graphite",
            description = "The shipped look: 14dp controls, 20dp cards, 28dp heroes.",
            chip = 12,
            control = 14,
            card = 20,
            hero = 28
        ),
        VisualStyle(
            id = "soft",
            label = "Soft",
            description = "Extra rounded and friendly: 20dp controls, 28dp cards.",
            chip = 16,
            control = 20,
            card = 28,
            hero = 36
        ),
        VisualStyle(
            id = "sharp",
            label = "Sharp",
            description = "Tight and precise: 6dp controls, 10dp cards, almost square.",
            chip = 6,
            control = 6,
            card = 10,
            hero = 14
        )
    )

    fun forId(id: String?): VisualStyle = ALL.firstOrNull { it.id == id?.lowercase() } ?: ALL.first()

    /** The stored value a style id stands for; anything unknown is the default. */
    fun sanitize(value: String?): String = if (ALL.any { it.id == value?.lowercase() }) {
        value!!.lowercase()
    } else {
        "default"
    }
}
