package com.typeassist.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.getSelectedText
import com.typeassist.app.ui.Sizes

/** The editor presents its text actions in the sheet, alongside the focused field. */
internal object SheetTextToolbar : TextToolbar {
    override val status = TextToolbarStatus.Hidden

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) = Unit

    override fun hide() = Unit
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SheetTextActions(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val selection = value.selection
    val hasSelection = !selection.collapsed
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    fun replaceSelection(text: String) {
        onValueChange(
            TextFieldValue(
                text = value.text.replaceRange(selection.min, selection.max, text),
                selection = TextRange(selection.min + text.length)
            )
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        FlowRow(horizontalArrangement = Arrangement.Center) {
            if (hasSelection) {
                TextAction(android.R.string.cut) {
                    clipboard.setText(value.getSelectedText())
                    replaceSelection("")
                }
                TextAction(android.R.string.copy) {
                    clipboard.setText(value.getSelectedText())
                    onValueChange(value.copy(selection = TextRange(selection.max)))
                }
            }
            TextAction(android.R.string.paste) {
                val pasted = clipboard.getText()?.text
                if (pasted.isNullOrEmpty()) {
                    Toast.makeText(context, "There’s no text to paste.", Toast.LENGTH_SHORT).show()
                } else {
                    replaceSelection(pasted)
                }
            }
            if (selection.length < value.text.length) {
                TextAction(android.R.string.selectAll) {
                    onValueChange(value.copy(selection = TextRange(0, value.text.length)))
                }
            }
        }
    }
}

@Composable
private fun TextAction(label: Int, onClick: () -> Unit) {
    GhostButton(
        text = stringResource(label),
        onClick = onClick,
        modifier = Modifier.heightIn(min = Sizes.touchTarget)
    )
}
