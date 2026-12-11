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
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.res.stringResource
import com.typeassist.app.ui.Sizes

/** The sheet hosts its own menu; the text field still owns selection and clipboard edits. */
internal class SheetTextToolbar : TextToolbar {
    // Layout can refresh the callbacks without changing the visible menu.
    private var callbacks = emptyMap<Int, () -> Unit>()
    var actions by mutableStateOf(emptyList<Int>())
        private set

    override val status: TextToolbarStatus
        get() = if (callbacks.isEmpty()) TextToolbarStatus.Hidden else TextToolbarStatus.Shown

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        callbacks = buildMap {
            onCutRequested?.let { put(android.R.string.cut, it) }
            onCopyRequested?.let { put(android.R.string.copy, it) }
            onPasteRequested?.let { put(android.R.string.paste, it) }
            onSelectAllRequested?.let { put(android.R.string.selectAll, it) }
        }
        actions = callbacks.keys.toList()
    }

    override fun hide() {
        callbacks = emptyMap()
        actions = emptyList()
    }

    fun perform(action: Int) {
        callbacks[action]?.invoke()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SheetTextActions(toolbar: SheetTextToolbar, modifier: Modifier = Modifier) {
    val actions = toolbar.actions
    if (actions.isEmpty()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        FlowRow(horizontalArrangement = Arrangement.Center) {
            actions.forEach { action ->
                GhostButton(
                    text = stringResource(action),
                    onClick = { toolbar.perform(action) },
                    modifier = Modifier.heightIn(min = Sizes.touchTarget)
                )
            }
        }
    }
}
