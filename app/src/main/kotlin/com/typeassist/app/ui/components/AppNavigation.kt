package com.typeassist.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.typeassist.app.ui.Sizes
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.VisualStyle
import com.typeassist.app.ui.extra
import com.typeassist.app.ui.visualStyle

internal enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Default.Home),
    Commands("commands", "Commands", Icons.Default.Bolt),
    Snippets("snippets", "Snippets", Icons.Default.BookmarkBorder),
    History("history", "History", Icons.Default.Schedule),
    Settings("settings", "Settings", Icons.Default.Settings)
}

/** Sharp uses a text index above the workspace. At large font sizes the index can scroll. */
@Composable
internal fun WorkspaceTabs(current: MainTab, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val tabs: @Composable () -> Unit = {
        MainTab.entries.forEach { tab ->
            Tab(
                selected = tab == current,
                onClick = { onSelect(tab.route) },
                selectedContentColor = scheme.primary,
                unselectedContentColor = scheme.onSurfaceVariant
            ) {
                Box(
                    Modifier.heightIn(min = Sizes.touchTarget).padding(horizontal = Spacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(tab.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().background(scheme.surface).statusBarsPadding()) {
        if (maxWidth < 340.dp * LocalDensity.current.fontScale) {
            ScrollableTabRow(current.ordinal, edgePadding = Spacing.sm, containerColor = scheme.surface,
                contentColor = scheme.primary, tabs = tabs)
        } else {
            TabRow(current.ordinal, containerColor = scheme.surface, contentColor = scheme.primary, tabs = tabs)
        }
    }
}

/** Graphite labels every destination. Soft floats the dock and expands the active destination. */
@Composable
internal fun AppBottomBar(current: MainTab, onSelect: (String) -> Unit) {
    val soft = MaterialTheme.visualStyle == VisualStyle.Soft
    val scheme = MaterialTheme.colorScheme
    val outer = if (soft) Modifier.navigationBarsPadding().padding(horizontal = Spacing.sm, vertical = Spacing.sm) else Modifier
    Box(Modifier.fillMaxWidth().then(outer), contentAlignment = Alignment.Center) {
        val width = if (soft) Modifier.widthIn(max = 440.dp) else Modifier
        Surface(
            modifier = width.fillMaxWidth(),
            shape = if (soft) CircleShape else RoundedCornerShape(topStart = VisualStyle.Graphite.hero.dp, topEnd = VisualStyle.Graphite.hero.dp),
            color = if (soft) scheme.surfaceContainerHigh else scheme.surface,
            border = BorderStroke(Sizes.hairline, MaterialTheme.extra.hairline)
        ) {
            Row(
                modifier = Modifier.then(if (soft) Modifier else Modifier.navigationBarsPadding())
                    .padding(if (soft) Spacing.xs else Spacing.sm).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == current
                    val item = if (soft && !selected) Modifier.width(Sizes.touchTarget) else Modifier.weight(1f)
                    DockItem(tab, selected, soft, { onSelect(tab.route) }, item)
                }
            }
        }
    }
}

@Composable
private fun DockItem(tab: MainTab, selected: Boolean, soft: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val background by animateColorAsState(
        when {
            !selected -> Color.Transparent
            soft -> scheme.primary
            else -> MaterialTheme.extra.accentSoft
        }, tween(180), label = "tabBackground"
    )
    val ink by animateColorAsState(
        when {
            !selected -> scheme.onSurfaceVariant
            soft -> scheme.onPrimary
            else -> scheme.primary
        }, tween(180), label = "tabInk"
    )
    val target = modifier.clip(if (soft) CircleShape else MaterialTheme.shapes.medium)
        .selectable(selected = selected, role = Role.Tab, onClick = onClick)
        .heightIn(min = Sizes.touchTarget)
    if (soft) {
        Row(
            target.background(background).padding(horizontal = Spacing.xs),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(tab.icon, if (selected) null else tab.label, Modifier.size(Sizes.icon), tint = ink)
            if (selected) {
                Spacer(Modifier.width(Spacing.xs))
                Text(tab.label, style = MaterialTheme.typography.labelMedium, color = ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    } else {
        Column(target.padding(vertical = Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(width = 48.dp, height = 30.dp).clip(CircleShape).background(background),
                contentAlignment = Alignment.Center) {
                Icon(tab.icon, null, Modifier.size(Sizes.icon), tint = ink)
            }
            Spacer(Modifier.height(3.dp))
            Text(tab.label, style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) scheme.onSurface else ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
