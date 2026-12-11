package com.typeassist.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.view.ActionMode
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.typeassist.app.data.AppConfig
import com.typeassist.app.data.InlineCommand
import com.typeassist.app.data.Trigger
import com.typeassist.app.ui.screens.CommandsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CommandEditorClipboardTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    private val instruction = "Rewrite this paragraph.\nKeep the two lines."
    private val config = AppConfig(
        triggers = mutableListOf(Trigger(".rewrite", instruction)),
        inlineCommands = mutableListOf(InlineCommand("(rewrite:%)", instruction))
    )
    private var saved: AppConfig? = null
    @Volatile private var editMode: ActionMode? = null
    private val clipboard get() = requireNotNull(ui.activity.getSystemService(ClipboardManager::class.java))

    @Test
    fun longPressInstructionCopiesSelectedTextAndCanCutAndPasteTheWholeDraft() {
        showCommands()
        ui.onNodeWithText(".rewrite").performClick()
        observeEditorMenu()
        val prompt = field("Instruction for the AI")

        longPress(prompt)
        val word = selectedText(prompt)
        assertTrue("Expected a word selection", word.isNotBlank() && word != instruction)
        choose(android.R.string.copy)
        assertEquals(word, clipboardText())
        assertEquals(instruction, text(prompt))

        longPress(prompt)
        choose(android.R.string.selectAll)
        assertEquals(instruction, selectedText(prompt))
        choose(android.R.string.copy)
        assertEquals(instruction, clipboardText())

        longPress(prompt)
        choose(android.R.string.selectAll)
        choose(android.R.string.cut)
        assertEquals("", text(prompt))
        assertEquals(instruction, clipboardText())

        longPress(prompt)
        choose(android.R.string.paste)
        assertEquals(instruction, text(prompt))
        ui.onNodeWithText("Save").assertIsDisplayed().performClick()
        assertEquals(instruction, requireNotNull(saved).triggers.single().prompt)
    }

    @Test
    fun inlinePatternPastesOverTheSelectionAndCancelDiscardsIt() {
        showCommands()
        ui.onNodeWithText("Inline").performClick()
        // Open the editor through the card's click action; the gesture under test is inside the field.
        ui.onNode(hasClickAction() and hasText("(rewrite:%)")).performSemanticsAction(SemanticsActions.OnClick)
        ui.onNodeWithText("Edit command").assertIsDisplayed()
        observeEditorMenu()
        val pattern = field("(rewrite:%)")
        ui.runOnIdle { clipboard.setPrimaryClip(ClipData.newPlainText("Test pattern", "(new:%)")) }

        // Aim for the single-line input, between the floating label and the supporting text.
        longPress(pattern, fromTop = 36.dp)
        assertTrue("Expected a selection in the inline pattern", selectedText(pattern).isNotBlank())
        choose(android.R.string.selectAll)
        assertEquals("(rewrite:%)", selectedText(pattern))
        choose(android.R.string.paste)
        assertEquals("(new:%)", text(field("(new:%)")))
        assertEquals(instruction, text(field("Instruction for the AI")))
        ui.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        ui.onNodeWithText("(rewrite:%)").assertIsDisplayed()
        assertNull(saved)
    }

    @Test
    fun newCommandCanPasteIntoAnEmptyInstruction() {
        showCommands()
        ui.onNodeWithContentDescription("Add command").performClick()
        observeEditorMenu()
        val prompt = field("Instruction for the AI")
        val longPrompt = List(30) { instruction }.joinToString("\n")
        ui.runOnIdle { clipboard.setPrimaryClip(ClipData.newPlainText("Test prompt", longPrompt)) }

        longPress(prompt)
        choose(android.R.string.paste)
        assertEquals(longPrompt, text(prompt))
        assertEquals("@", text(field("Trigger")))
        ui.onNodeWithText("Save").assertIsDisplayed()
        ui.onNodeWithText("Cancel").assertIsDisplayed()
    }

    private fun showCommands() {
        ui.setContent {
            AppTheme { CommandsScreen(config, onSave = { saved = it }, onBack = {}, onNavigateLibrary = {}) }
        }
    }

    // Observe the framework menu actually started by the gesture. Calling Compose's CopyText
    // semantics action instead would bypass the toolbar and pass even if the menu never appeared.
    private fun observeEditorMenu() = ui.runOnIdle {
        val window = ShadowDialog.getLatestDialog()?.takeIf { it.isShowing }?.window ?: ui.activity.window
        val original = window.callback
        window.callback = object : Window.Callback by original {
            override fun onActionModeStarted(mode: ActionMode) {
                original.onActionModeStarted(mode)
                if (mode.type == ActionMode.TYPE_FLOATING) editMode = mode
            }

            override fun onActionModeFinished(mode: ActionMode) {
                if (editMode === mode) editMode = null
                original.onActionModeFinished(mode)
            }
        }
    }

    private fun field(label: String) = ui.onNode(hasSetTextAction() and hasText(label))

    private fun longPress(field: SemanticsNodeInteraction, fromTop: Dp = 32.dp) {
        field.performScrollTo().performTouchInput { longClick(Offset(32.dp.toPx(), fromTop.toPx())) }
    }

    private fun choose(titleId: Int) {
        val title = ui.activity.getString(titleId)
        ui.waitUntil("Android opens the floating text menu for $title", timeoutMillis = 5_000) { editMode != null }
        ui.runOnIdle {
            val menu = checkNotNull(editMode).menu
            val item = (0 until menu.size()).map(menu::getItem).single { it.title.toString() == title }
            assertTrue(menu.performIdentifierAction(item.itemId, 0))
        }
    }

    private fun clipboardText() = ui.runOnIdle { clipboard.primaryClip?.getItemAt(0)?.text?.toString() }

    private fun text(field: SemanticsNodeInteraction) = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun selectedText(field: SemanticsNodeInteraction): String {
        val semantics = field.fetchSemanticsNode().config
        val selection = semantics[SemanticsProperties.TextSelectionRange]
        return semantics[SemanticsProperties.EditableText].text.substring(selection.min, selection.max)
    }
}
