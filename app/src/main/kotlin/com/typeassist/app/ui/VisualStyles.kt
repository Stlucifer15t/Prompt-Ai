package com.typeassist.app.ui

/** Layout presets. IDs are persisted; dimensions are in dp and also used by native overlays. */
enum class VisualStyle(
    val id: String,
    val label: String,
    val description: String,
    val chip: Int,
    val control: Int,
    val card: Int,
    val hero: Int,
    val screenInset: Int,
    val cardInset: Int,
    val rowPadding: Int,
    val listGap: Int
) {
    Graphite(
        "default", "Graphite", "A tiled dashboard with a labelled bottom bar.",
        chip = 12, control = 14, card = 20, hero = 28,
        screenInset = 16, cardInset = 14, rowPadding = 12, listGap = 12
    ),
    Soft(
        "soft", "Soft", "Roomy reading cards, a centered Home screen and a floating dock.",
        chip = 16, control = 20, card = 28, hero = 36,
        screenInset = 20, cardInset = 20, rowPadding = 16, listGap = 16
    ),
    Sharp(
        "sharp", "Sharp", "Top navigation, compact rows and tools arranged in a grid.",
        chip = 6, control = 6, card = 10, hero = 14,
        screenInset = 12, cardInset = 12, rowPadding = 4, listGap = 4
    )
}

object VisualStyles {
    const val PREFERENCE_KEY = "visual_style"
    val ALL = VisualStyle.entries

    fun forId(id: String?): VisualStyle = ALL.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: VisualStyle.Graphite

    /** The stored value a style id stands for; anything unknown is the default. */
    fun sanitize(value: String?): String = forId(value).id
}
