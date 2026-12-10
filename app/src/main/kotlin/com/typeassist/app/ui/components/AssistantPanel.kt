package com.typeassist.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.typeassist.app.ui.Sizes
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.VisualStyle
import com.typeassist.app.ui.extra
import com.typeassist.app.ui.visualStyle

@Composable
internal fun AssistantPanel(
    enabled: Boolean,
    hasPermission: Boolean,
    providerConfigured: Boolean,
    provider: String,
    model: String,
    onToggle: (Boolean) -> Unit,
    onOpenProvider: () -> Unit,
    onServiceHelp: () -> Unit
) {
    val style = MaterialTheme.visualStyle
    val scheme = MaterialTheme.colorScheme
    val (status, tone) = when {
        !hasPermission -> "Needs accessibility" to StatusTone.Warning
        !enabled -> "Paused" to StatusTone.Idle
        !providerConfigured -> "No provider set" to StatusTone.Warning
        else -> "Ready" to StatusTone.Active
    }
    val title: @Composable () -> Unit = {
        Text(
            if (enabled) "Assistant is on" else "Assistant is off",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = if (style == VisualStyle.Soft) TextAlign.Center else TextAlign.Start
        )
    }
    val toggle: @Composable () -> Unit = {
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            modifier = Modifier.semantics { contentDescription = "Assistant" }
                .then(if (style == VisualStyle.Graphite) Modifier.graphicsLayer(scaleX = 1.2f, scaleY = 1.2f) else Modifier),
            colors = SwitchDefaults.colors(
                checkedThumbColor = scheme.onPrimary, checkedTrackColor = scheme.primary,
                checkedBorderColor = scheme.primary, uncheckedThumbColor = scheme.onSurfaceVariant,
                uncheckedTrackColor = scheme.surfaceContainerHighest, uncheckedBorderColor = scheme.outline
            )
        )
    }
    val fill = when (style) {
        VisualStyle.Graphite -> Modifier.background(Brush.verticalGradient(listOf(MaterialTheme.extra.accentSoft, scheme.surface)))
        VisualStyle.Soft -> Modifier.background(MaterialTheme.extra.accentSoft)
        VisualStyle.Sharp -> Modifier
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = if (style == VisualStyle.Soft) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
        color = scheme.surface, contentColor = scheme.onSurface,
        border = BorderStroke(Sizes.hairline, MaterialTheme.extra.hairline)
    ) {
        Column {
            if (style == VisualStyle.Soft) {
                Column(
                    Modifier.fillMaxWidth().then(fill).padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    AppMark(size = Sizes.touchTarget)
                    title()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        StatusPill(status, tone)
                        toggle()
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().then(fill).padding(Spacing.card),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (style == VisualStyle.Graphite) AppMark(size = 40.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        title()
                        StatusPill(status, tone)
                    }
                    toggle()
                }
            }
            Column(Modifier.padding(start = Spacing.card, end = Spacing.card, bottom = Spacing.card)) {
                AssistantFacts(if (providerConfigured) provider else "$provider · not configured", model)
                Spacer(Modifier.height(Spacing.md))
                if (!providerConfigured) {
                    PrimaryButton("Set up provider", onOpenProvider, Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        GhostButton("Change provider", onOpenProvider)
                        if (enabled && hasPermission) GhostButton("Service help", onServiceHelp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantFacts(provider: String, model: String) {
    val providerValue: @Composable () -> Unit = {
        Text(provider, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    val modelValue: @Composable () -> Unit = {
        if (model.isBlank()) Text("No model selected", style = MaterialTheme.typography.bodySmall)
        else MonoChip(model)
    }
    when (MaterialTheme.visualStyle) {
        VisualStyle.Soft -> Row(
            Modifier.fillMaxWidth().padding(top = Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                FieldLabel("Provider")
                providerValue()
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                FieldLabel("Model")
                modelValue()
            }
        }
        VisualStyle.Graphite -> AppCard(tone = CardTone.Muted, contentPadding = PaddingValues(Spacing.md)) {
            FactLine("Provider", providerValue)
            Spacer(Modifier.height(Spacing.sm))
            FactLine("Model", modelValue)
        }
        VisualStyle.Sharp -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            RowDivider(insetStart = false)
            FactLine("Provider", providerValue)
            RowDivider(insetStart = false)
            FactLine("Model", modelValue)
            RowDivider(insetStart = false)
        }
    }
}

@Composable
private fun FactLine(label: String, value: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        FieldLabel(label)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { value() }
    }
}
