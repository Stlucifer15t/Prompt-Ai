package com.typeassist.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.typeassist.app.ui.Sizes
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.VisualStyle
import com.typeassist.app.ui.visualStyle

/** Commands and snippet variations use the same trigger/preview layout and independent delete target. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ShortcutCard(
    trigger: String,
    preview: String,
    badge: String?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    deleteLabel: String,
    onCopy: (() -> Unit)? = null
) {
    val style = MaterialTheme.visualStyle
    val delete: @Composable () -> Unit = {
        IconButton(onClick = onDelete, modifier = Modifier.size(Sizes.touchTarget)) {
            Icon(Icons.Default.Delete, deleteLabel, Modifier.size(Sizes.icon), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    AppCard(modifier = Modifier.combinedClickable(
        onClick = onEdit,
        onLongClick = onCopy,
        onLongClickLabel = if (onCopy != null) "Copy command" else null
    )) {
        when (style) {
            VisualStyle.Graphite -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MonoChip(trigger, Modifier.weight(1f, fill = false), CardTone.Accent)
                    if (badge != null) MonoChip(badge)
                    delete()
                }
                if (preview.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.xs))
                    ShortcutPreview(preview, lines = 1)
                }
            }
            VisualStyle.Soft -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { MonoChip(trigger, tone = CardTone.Accent) }
                    delete()
                }
                if (preview.isNotBlank()) ShortcutPreview(preview, lines = 3)
                if (badge != null) {
                    Spacer(Modifier.height(Spacing.sm))
                    MonoChip(badge)
                }
            }
            VisualStyle.Sharp -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    MonoChip(trigger, tone = CardTone.Accent)
                    if (badge != null) Text(badge, style = MaterialTheme.typography.labelSmall)
                }
                Column(Modifier.weight(1.6f)) { ShortcutPreview(preview, lines = 2) }
                delete()
            }
        }
    }
}

@Composable
private fun ShortcutPreview(text: String, lines: Int) {
    val style = if (MaterialTheme.visualStyle == VisualStyle.Soft) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall
    Text(text, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = lines, overflow = TextOverflow.Ellipsis)
}
