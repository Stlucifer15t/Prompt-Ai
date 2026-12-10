package com.typeassist.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.typeassist.app.ui.Sizes
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.VisualStyle
import com.typeassist.app.ui.extra
import com.typeassist.app.ui.visualStyle

/**
 * ============================== TABS ==============================
 *
 * The pill tab row used by every tabbed screen (Settings, Provider, History). A horizontally
 * scrollable track of pills; the selected one fills with the soft lime accent and its label turns
 * SemiBold. Colours animate over ~180ms so a tab change reads as one motion, and the row is meant
 * to sit directly under the top bar, above the scrolling content.
 */
@Composable
fun PillTabRow(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = MaterialTheme.visualStyle
    val shape = if (style == VisualStyle.Sharp) MaterialTheme.shapes.extraSmall else CircleShape
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = Spacing.screen, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        items.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val container by animateColorAsState(
                targetValue = when {
                    selected && style == VisualStyle.Soft -> scheme.primary
                    selected -> MaterialTheme.extra.accentSoft
                    style == VisualStyle.Graphite -> scheme.surfaceContainerHigh
                    else -> Color.Transparent
                },
                animationSpec = tween(180),
                label = "pillContainer"
            )
            val content by animateColorAsState(
                targetValue = when {
                    selected && style == VisualStyle.Soft -> scheme.onPrimary
                    selected -> scheme.primary
                    else -> scheme.onSurfaceVariant
                },
                animationSpec = tween(180),
                label = "pillContent"
            )
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(container)
                    .selectable(selected, role = Role.Tab, onClick = { onSelect(index) })
                    .heightIn(min = Sizes.touchTarget)
                    .padding(horizontal = if (style == VisualStyle.Sharp) Spacing.sm else Spacing.lg, vertical = Spacing.xs),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = content,
                    maxLines = 1
                )
            }
        }
    }
}
