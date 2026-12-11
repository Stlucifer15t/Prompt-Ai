package com.typeassist.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import androidx.core.view.drawToBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.typeassist.app.BuildConfig
import com.typeassist.app.MainActivity
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Exercise the real navigation and preferences. F-Droid disables network update checks. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalTestApi::class)
class InterfaceLayoutTest {
    @get:Rule val ui = createEmptyComposeRule()

    @Test
    fun bothAppearancePickersSwitchLayoutsAndRestoreTheChoice() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("GeminiConfig", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("has_seen_onboarding", true)
            .putString("theme_mode", "amoled").putString("accent_preset", "ocean").commit()
        context.getSharedPreferences("UpdateInfo", Context.MODE_PRIVATE).edit()
            .putInt("announced_app_version_code", BuildConfig.VERSION_CODE).commit()

        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            checkHome(VisualStyle.Graphite, activity)
            tab("Settings").performClick()
            tab("Appearance").performScrollTo().performClick()
            selectStyle("Soft")
            tab("Home").performClick()
            checkHome(VisualStyle.Soft, activity)

            // The Home shortcut opens the standalone Appearance route rather than the Settings tab.
            ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Appearance"))
            ui.onNodeWithText("Appearance").performClick()
            selectStyle("Sharp")
            ui.onNodeWithContentDescription("Back").performClick()
            checkHome(VisualStyle.Sharp, activity)
            activity.recreate()
            checkHome(VisualStyle.Sharp, activity)

            assertEquals("sharp", prefs.getString(VisualStyles.PREFERENCE_KEY, null))
            assertEquals("amoled", prefs.getString("theme_mode", null))
            assertEquals("ocean", prefs.getString("accent_preset", null))
            tab("Commands").performClick()
            ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(".g"))
            ui.onNodeWithText(".g").performClick()
            ui.onNodeWithText("Edit command").assertIsDisplayed()
        }
    }

    private fun tab(label: String) = ui.onNode(
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and
            (hasText(label) or hasContentDescription(label))
    )

    private fun selectStyle(label: String) {
        val option = ui.onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        option.performScrollTo().performClick()
        option.assertIsSelected()
    }

    private fun checkHome(style: VisualStyle, activity: ActivityScenario<MainActivity>) {
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        val title = ui.onNodeWithText("Writing tools in every text field").assertIsDisplayed().fetchSemanticsNode()
        val nav = tab("Home").assertIsSelected().fetchSemanticsNode()
        if (style == VisualStyle.Sharp) assertTrue(nav.boundsInRoot.bottom <= title.boundsInRoot.top)
        else assertTrue(nav.boundsInRoot.top >= title.boundsInRoot.bottom)
        if (style == VisualStyle.Soft) ui.onNodeWithContentDescription("Snippets").assertIsDisplayed()
        else tab("Snippets").assertIsDisplayed()

        // Include the actual renders alongside the test report for reviewing layout changes.
        activity.onActivity { host ->
            val image = host.findViewById<View>(android.R.id.content).drawToBitmap()
            val directory = File("build/reports/tests/interface-layouts").apply { mkdirs() }
            File(directory, "${style.id}.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
