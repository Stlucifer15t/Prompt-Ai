package com.typeassist.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM tests for the screen-context rules added in 4.11.0: the input-field anchor, chrome
 * detection, and the recency window that keeps the newest messages in the prompt.
 */
class ScreenContextExtractorTest {

    private fun block(
        text: String,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        editable: Boolean = false
    ) = ScreenTextBlock(
        text = text, left = left, top = top, right = right, bottom = bottom,
        isEditable = editable, packageName = "com.example.chat"
    )

    private val width = 1000

    @Test
    fun blocksBelowTheInputFieldAreDropped() {
        val blocks = listOf(
            block("Hello there", 0, 100, 500, 140),
            block("keyboard suggestion", 0, 1900, 1000, 1950)
        )
        val context = ScreenTextExtractor.extract(
            blocks, width, ScreenContextOptions(maxBottom = 1800)
        )!!
        assertTrue(context.contains("Hello there"))
        assertFalse(context.contains("keyboard suggestion"))
    }

    @Test
    fun fullWidthLinesAreNotLabelledAsMessages() {
        val blocks = listOf(
            block("Today 14:32", 0, 100, 1000, 140),
            block("Hi!", 0, 200, 400, 240),
            block("Hey, how are you?", 600, 300, 990, 340)
        )
        val context = ScreenTextExtractor.extract(blocks, width)!!
        // The date separator spans the whole screen: it must not become somebody's message.
        assertFalse(context.contains("Them: Today 14:32"))
        assertFalse(context.contains("Me: Today 14:32"))
        assertTrue(context.contains("Today 14:32"))
        assertTrue(context.contains("Me: Hey, how are you?"))
    }

    @Test
    fun middleZoneStaysUnlabelled() {
        val blocks = listOf(
            block("Hi!", 0, 200, 400, 240),
            block("Some centered banner", 250, 300, 750, 340),
            block("Hey!", 600, 400, 990, 440)
        )
        val context = ScreenTextExtractor.extract(blocks, width)!!
        assertFalse(context.contains("Them: Some centered banner"))
        assertFalse(context.contains("Me: Some centered banner"))
    }

    @Test
    fun recencyWindowKeepsTheNewestMessages() {
        val blocks = (1..30).map { index ->
            val mine = index % 2 == 0
            val left = if (mine) 600 else 0
            block("message $index", left, index * 100, left + 400, index * 100 + 40)
        }
        val context = ScreenTextExtractor.extract(
            blocks, width, ScreenContextOptions(maxMessages = 10)
        )!!
        assertTrue(context.contains("message 30"))
        assertFalse(context.contains("message 5\n"))
        // The window keeps the newest 10 labelled lines, so message 21 onwards survive.
        assertTrue(context.contains("message 21"))
    }

    @Test
    fun noAnchorMeansEverythingIsConsidered() {
        val blocks = listOf(
            block("Hello there", 0, 100, 500, 140),
            block("keyboard suggestion", 0, 1900, 1000, 1950)
        )
        val context = ScreenTextExtractor.extract(blocks, width)!!
        assertTrue(context.contains("keyboard suggestion"))
    }

    @Test
    fun emptyScreenGivesNull() {
        assertNull(ScreenTextExtractor.extract(emptyList(), width))
    }
}
