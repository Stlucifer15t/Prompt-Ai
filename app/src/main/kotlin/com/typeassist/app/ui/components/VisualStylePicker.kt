package com.typeassist.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.typeassist.app.ui.Sizes
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.VisualStyle
import com.typeassist.app.ui.extra

@Composable
internal fun VisualStylePicker(selected: VisualStyle, onSelect: (String) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionHeader("Visual style", description = "Choose a layout. Your colour settings carry over.")
        VisualStyle.entries.forEach { style ->
            val active = style == selected
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (active) MaterialTheme.extra.accentSoft else MaterialTheme.colorScheme.surface,
                border = BorderStroke(Sizes.hairline, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.extra.hairline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton, onClick = { onSelect(style.id) })
                        .heightIn(min = Sizes.touchTarget).padding(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LayoutThumbnail(style)
                    Spacer(Modifier.width(Spacing.md))
                    Column(Modifier.weight(1f)) {
                        Text(style.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(style.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(Spacing.sm))
                    RadioButton(active, onClick = null)
                }
            }
        }
    }
}

/** A diagram of each Home layout using the user's current accent and surface colours. */
@Composable
private fun LayoutThumbnail(style: VisualStyle) {
    val scheme = MaterialTheme.colorScheme
    Canvas(Modifier.size(width = 56.dp, height = 72.dp)) {
        val unit = size.width / 56f
        fun block(x: Int, y: Int, w: Int, h: Int, radius: Int, color: Color) {
            drawRoundRect(color, Offset(x * unit, y * unit), Size(w * unit, h * unit), CornerRadius(radius * unit))
        }
        block(0, 0, 56, 72, 6, scheme.surfaceContainerHighest)
        when (style) {
            VisualStyle.Graphite -> {
                block(5, 5, 46, 23, 4, scheme.primaryContainer)
                block(9, 10, 8, 8, 2, scheme.primary)
                block(20, 12, 23, 3, 1, scheme.onPrimaryContainer)
                repeat(2) { row -> repeat(2) { col -> block(5 + 24 * col, 32 + 12 * row, 22, 10, 2, scheme.surface) } }
                block(3, 59, 50, 10, 3, scheme.surface)
                block(7, 61, 8, 5, 2, scheme.primary)
            }
            VisualStyle.Soft -> {
                block(20, 5, 16, 16, 8, scheme.primary)
                block(13, 24, 30, 3, 1, scheme.onSurface)
                repeat(2) { block(5, 32 + 13 * it, 46, 11, 5, scheme.surface) }
                block(6, 60, 44, 8, 4, scheme.surface)
                block(8, 62, 14, 4, 2, scheme.primary)
            }
            VisualStyle.Sharp -> {
                block(3, 4, 50, 8, 1, scheme.surface)
                block(4, 10, 11, 2, 0, scheme.primary)
                block(5, 17, 34, 4, 0, scheme.onSurface)
                repeat(5) { row ->
                    block(5, 27 + 8 * row, 10, 3, 0, scheme.primary)
                    block(19, 27 + 8 * row, 30, 3, 0, scheme.onSurfaceVariant)
                }
            }
        }
    }
}
