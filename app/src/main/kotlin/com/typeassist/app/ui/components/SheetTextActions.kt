package com.typeassist.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.getSelectedText
import com.typeassist.app.ui.Sizes

/** The sheet hosts its own menu. This also receives requests made at a caret with no selection. */
internal class SheetTextToolbar : TextToolbar {
    var requested by mutableStateOf(false)
        private set

    override val status: TextToolbarStatus
        get() = if (requested) TextToolbarStatus.Shown else TextToolbarStatus.Hidden

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        requested = onCopyRequested != null || onPasteRequested != null ||
            onCutRequested != null || onSelectAllRequested != null
    }

    override fun hide() {
        requested = false
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SheetTextActions(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    toolbar: SheetTextToolbar,
    modifier: Modifier = Modifier
) {
    val selection = value.selection
    val hasSelection = !selection.collapsed
    // A focused field can retain its selection even after the sheet window dismisses the toolbar.
    if (!hasSelection && !toolbar.requested) return

    val clipboard = LocalClipboardManager.current
    val canPaste = clipboard.hasText()
    val canSelectAll = selection.length < value.text.length
    if (!hasSelection && !canPaste && !canSelectAll) return

    fun replaceSelection(text: String) {
        onValueChange(
            TextFieldValue(
                text = value.text.replaceRange(selection.min, selection.max, text),
                selection = TextRange(selection.min + text.length)
            )
        )
        toolbar.hide()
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
                    toolbar.hide()
                }
            }
            if (canPaste) {
                TextAction(android.R.string.paste) {
                    clipboard.getText()?.text?.let(::replaceSelection)
                }
            }
            if (canSelectAll) {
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
