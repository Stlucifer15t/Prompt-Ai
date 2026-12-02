package com.typeassist.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.typeassist.app.BuildConfig
import com.typeassist.app.MainActivity
import com.typeassist.app.data.AppConfig
import com.typeassist.app.data.GenerationSettings
import com.typeassist.app.data.ReplyStyle
import com.typeassist.app.ui.AppThemeMode
import com.typeassist.app.ui.AccentPreset
import com.typeassist.app.ui.AccentPresets
import com.typeassist.app.ui.Sizes
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.ThemePalettes
import com.typeassist.app.ui.VisualStyles
import com.typeassist.app.data.LoadingIndicatorStyle
import com.typeassist.app.ui.components.AppSheet
import com.typeassist.app.ui.components.ChoiceRow
import com.typeassist.app.ui.components.LOADING_STYLES
import com.typeassist.app.ui.components.LoadingStylePreview
import com.typeassist.app.ui.components.SheetHeader
import com.typeassist.app.ui.extra
import com.typeassist.app.ui.components.AppCard
import com.typeassist.app.ui.components.AppScaffold
import com.typeassist.app.ui.components.AppSearchField
import com.typeassist.app.ui.components.AppTopBar
import com.typeassist.app.ui.components.CollapsibleCard
import com.typeassist.app.ui.components.EmptyState
import com.typeassist.app.ui.components.GroupCard
import com.typeassist.app.ui.components.NavRow
import com.typeassist.app.ui.components.PillTabRow
import com.typeassist.app.ui.components.RowDivider
import com.typeassist.app.ui.components.SectionHeader
import com.typeassist.app.ui.components.SettingRow
import com.typeassist.app.ui.components.StatusPill
import com.typeassist.app.ui.components.StatusTone
import kotlinx.coroutines.launch

/** The six settings tabs, in pager order. Also the description prefix for search results. */
private val settingsTabs = listOf("Assistant", "Behaviour", "Appearance", "Reliability", "Data", "About")

/** One theme preview swatch: its label, stored mode, and that theme's own canvas colours. */
private data class ThemeSwatchOption(
    val label: String,
    val mode: String,
    val background: Color,
    val onBackground: Color
)

private val themeSwatchOptions = listOf(
    ThemeSwatchOption(
        "Light",
        AppThemeMode.LIGHT,
        Color(ThemePalettes.LIGHT.background),
        Color(ThemePalettes.LIGHT.onBackground)
    ),
    ThemeSwatchOption(
        "Dark",
        AppThemeMode.DARK,
        Color(ThemePalettes.DARK.background),
        Color(ThemePalettes.DARK.onBackground)
    ),
    ThemeSwatchOption(
        "AMOLED",
        AppThemeMode.AMOLED,
        Color(ThemePalettes.AMOLED.background),
        Color(ThemePalettes.AMOLED.onBackground)
    )
)

/** One searchable settings row: what it is called, what it does, where it lives and where it opens. */
private data class SettingsSearchEntry(
    val label: String,
    val description: String,
    val tab: Int,
    val route: String
)

private fun settingsSearchEntries(): List<SettingsSearchEntry> = listOf(
    // Assistant
    SettingsSearchEntry(
        "Provider & model",
        "Which AI answers, and which model it uses.",
        0,
        "settings/provider"
    ),
    SettingsSearchEntry(
        "Local model",
        "Run a model on this device, no network needed.",
        0,
        "settings/local"
    ),
    SettingsSearchEntry(
        "Text generation",
        "How literal the answers are, and how long they may be.",
        0,
        "settings/generation"
    ),
    // Behaviour
    SettingsSearchEntry(
        "Triggers & text",
        "The words that summon the assistant, and how text is captured.",
        1,
        "settings/behaviour"
    ),
    SettingsSearchEntry(
        "Replies",
        "Tone and length of written replies.",
        1,
        "settings/behaviour"
    ),
    SettingsSearchEntry(
        "Drafted replies",
        "Suggestions prepared before you finish typing.",
        1,
        "settings/behaviour"
    ),
    SettingsSearchEntry(
        "Screen context",
        "What the assistant may read from the current screen.",
        1,
        "settings/behaviour"
    ),
    SettingsSearchEntry(
        "History retention",
        "How long replies stay on this device.",
        1,
        "settings/behaviour"
    ),
    SettingsSearchEntry(
        "Network timeout",
        "How long to wait for a provider before giving up.",
        1,
        "settings/behaviour"
    ),
    // Appearance
    SettingsSearchEntry(
        "Theme",
        "Light, dark or AMOLED black.",
        2,
        "settings/appearance"
    ),
    SettingsSearchEntry(
        "Loading indicator",
        "The small marker shown while a reply streams.",
        2,
        "settings/appearance"
    ),
    SettingsSearchEntry(
        "Indicator colour & size",
        "Tint and scale of the loading indicator.",
        2,
        "settings/appearance"
    ),
    SettingsSearchEntry(
        "Floating controls",
        "Buttons that float over other apps.",
        2,
        "settings/appearance"
    ),
    // Reliability
    SettingsSearchEntry(
        "Accessibility service",
        "Whether the service is connected.",
        3,
        "permissions"
    ),
    SettingsSearchEntry(
        "Permissions & service health",
        "Accessibility, notifications and battery settings.",
        3,
        "permissions"
    ),
    SettingsSearchEntry(
        "Interface preview",
        "Every colour, control and state in one place.",
        3,
        "preview"
    ),
    // Data
    SettingsSearchEntry(
        "Token usage",
        "Requests and tokens per provider, for this session and in total.",
        4,
        "settings/usage"
    ),
    SettingsSearchEntry(
        "Backup & restore",
        "Export everything to a file, or bring it back.",
        4,
        "backup"
    ),
    SettingsSearchEntry(
        "Raw JSON editor",
        "Edit the whole configuration as raw JSON.",
        4,
        "backup"
    ),
    // About
    SettingsSearchEntry(
        "User guide",
        "Every trigger, utility and shortcut.",
        5,
        "guide"
    ),
    SettingsSearchEntry(
        "Tips & examples",
        "Features worth knowing about.",
        5,
        "did_you_know"
    ),
    SettingsSearchEntry(
        "Interface preview",
        "Every colour, control and state in one place.",
        5,
        "preview"
    ),
    SettingsSearchEntry(
        "Source code",
        "Prompt AI is open source (GPL-3.0).",
        5,
        "https://github.com/Stlucifer15t/TypeAssist"
    )
)

/**
 * ============================== SETTINGS ==============================
 *
 * Six tabs instead of one long list: Assistant, Behaviour, Appearance, Reliability, Data and About.
 * A search field above the tabs filters every row across all of them, so nothing is more than two
 * taps away even before the right tab is found. The selected tab survives navigation, and each tab
 * is a short set of titled cards rather than a wall of switches.
 */
@Composable
@Suppress("UnusedParameter")
fun SettingsScreen(
    config: AppConfig,
    onSave: (AppConfig) -> Unit,
    onNavigate: (String) -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit = {},
    visualStyle: String = "default",
    onVisualStyleChange: (String) -> Unit = {},
    accentPreset: String = "lime",
    onAccentPresetChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = context as? MainActivity
    var accessibilityOn by remember { mutableStateOf(activity?.isAccessibilityEnabled() ?: false) }

    DisposableEffect(lifecycleOwner, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityOn = activity?.isAccessibilityEnabled() ?: false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val providerLabel = when (config.provider) {
        "gemini" -> "Google Gemini"
        "cloudflare" -> "Cloudflare Workers AI"
        "custom" -> "OpenAI-compatible API"
        "local" -> "On-device model"
        else -> config.provider.replaceFirstChar { it.uppercase() }
    }

    var query by remember { mutableStateOf("") }
    var savedTab by rememberSaveable(key = "settings_tab") { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = savedTab) { settingsTabs.size }
    LaunchedEffect(pagerState.currentPage) { savedTab = pagerState.currentPage }

    val searchEntries = remember { settingsSearchEntries() }
    val openSearchResult: (SettingsSearchEntry) -> Unit = { entry ->
        query = ""
        if (entry.route.startsWith("http")) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry.route)))
        } else {
            onNavigate(entry.route)
        }
    }

    AppScaffold(
        topBar = { AppTopBar(title = "Settings", large = true) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AppSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search settings",
                modifier = Modifier.padding(horizontal = Spacing.screen)
            )
            PillTabRow(
                items = settingsTabs,
                selectedIndex = pagerState.currentPage,
                onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } }
            )
            if (query.isNotBlank()) {
                SettingsSearchPage(
                    query = query,
                    entries = searchEntries,
                    onOpen = openSearchResult,
                    modifier = Modifier.weight(1f)
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f)
                ) { page ->
                    when (page) {
                        0 -> AssistantTabPage(config, providerLabel, onNavigate)
                        1 -> BehaviourTabPage(config, onNavigate)
                        2 -> AppearanceTabPage(
                            config = config,
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            visualStyle = visualStyle,
                            onVisualStyleChange = onVisualStyleChange,
                            accentPreset = accentPreset,
                            onAccentPresetChange = onAccentPresetChange,
                            onSave = onSave,
                            onNavigate = onNavigate
                        )
                        3 -> ReliabilityTabPage(accessibilityOn, onNavigate)
                        4 -> DataTabPage(onNavigate)
                        else -> AboutTabPage(onNavigate)
                    }
                }
            }
        }
    }
}

/** The shared page body: a vertically scrolling list with the screen's standard insets. */
@Composable
private fun SettingsTabPageList(
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.screen,
            end = Spacing.screen,
            top = Spacing.sm,
            bottom = Spacing.xxxl
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        content = content
    )
}

/** Search results across every tab, or a quiet empty state when nothing matches. */
@Composable
private fun SettingsSearchPage(
    query: String,
    entries: List<SettingsSearchEntry>,
    onOpen: (SettingsSearchEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmed = query.trim()
    val matches = entries.filter {
        it.label.contains(trimmed, ignoreCase = true) || it.description.contains(trimmed, ignoreCase = true)
    }
    SettingsTabPageList(modifier = modifier) {
        if (matches.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Default.Search,
                    title = "No settings found",
                    description = "Nothing matches \"$trimmed\". Try a different word."
                )
            }
        } else {
            item {
                GroupCard(title = "Results") {
                    matches.forEachIndexed { index, entry ->
                        if (index > 0) RowDivider()
                        NavRow(
                            title = entry.label,
                            description = "${settingsTabs[entry.tab]} · ${entry.description}",
                            onClick = { onOpen(entry) }
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------ Assistant ------------------------------

@Composable
private fun AssistantTabPage(
    config: AppConfig,
    providerLabel: String,
    onNavigate: (String) -> Unit
) {
    SettingsTabPageList {
        item {
            GroupCard(title = "Provider & model") {
                NavRow(
                    title = "Provider & model",
                    description = "Which AI answers, and which model it uses.",
                    icon = Icons.Default.Bolt,
                    value = providerLabel,
                    onClick = { onNavigate("settings/provider") }
                )
                RowDivider()
                NavRow(
                    title = "Local model",
                    description = "Run a model on this device, no network needed.",
                    icon = Icons.Default.Memory,
                    onClick = { onNavigate("settings/local") }
                )
                RowDivider()
                NavRow(
                    title = "Text generation",
                    description = "How literal the answers are, and how long they may be.",
                    icon = Icons.Default.Speed,
                    value = GenerationSettings.summary(config),
                    onClick = { onNavigate("settings/generation") }
                )
            }
        }
    }
}

// ------------------------------ Behaviour ------------------------------

@Composable
private fun BehaviourTabPage(
    config: AppConfig,
    onNavigate: (String) -> Unit
) {
    SettingsTabPageList {
        item {
            GroupCard(title = "Replies & triggers") {
                NavRow(
                    title = "Triggers & text",
                    description = "The words that summon the assistant, and how text is captured.",
                    icon = Icons.Default.TextFields,
                    onClick = { onNavigate("settings/behaviour") }
                )
                RowDivider()
                NavRow(
                    title = "Replies",
                    description = "Tone and length of written replies.",
                    icon = Icons.Default.Chat,
                    value = ReplyStyle.summary(config.replyTone, config.replyLength),
                    onClick = { onNavigate("settings/behaviour") }
                )
                RowDivider()
                NavRow(
                    title = "Drafted replies",
                    description = "Suggestions prepared before you finish typing.",
                    icon = Icons.Default.AutoFixHigh,
                    onClick = { onNavigate("settings/behaviour") }
                )
                RowDivider()
                NavRow(
                    title = "Screen context",
                    description = "What the assistant may read from the current screen.",
                    icon = Icons.Default.Visibility,
                    onClick = { onNavigate("settings/behaviour") }
                )
            }
        }
        item {
            GroupCard(title = "History & network") {
                NavRow(
                    title = "History retention",
                    description = "How long replies stay on this device.",
                    icon = Icons.Default.Schedule,
                    value = "${config.historyRetentionMinutes} min",
                    onClick = { onNavigate("settings/behaviour") }
                )
                RowDivider()
                NavRow(
                    title = "Network timeout",
                    description = "How long to wait for a provider before giving up.",
                    icon = Icons.Default.Wifi,
                    onClick = { onNavigate("settings/behaviour") }
                )
            }
        }
    }
}

// ------------------------------ Appearance ------------------------------

@Composable
private fun AppearanceTabPage(
    config: AppConfig,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    visualStyle: String,
    onVisualStyleChange: (String) -> Unit,
    accentPreset: String,
    onAccentPresetChange: (String) -> Unit,
    onSave: (AppConfig) -> Unit,
    onNavigate: (String) -> Unit
) {
    val selectedMode = AppThemeMode.sanitize(themeMode)
    var showLoadingSheet by remember { mutableStateOf(false) }
    val currentLoadingStyle = LoadingIndicatorStyle.normalizeStyle(
        LoadingIndicatorStyle.styleIdOf(config.loadingIndicatorStyle)
    )
    SettingsTabPageList {
        item {
            AppCard {
                SectionHeader(
                    title = "Theme",
                    description = "Light, dark or AMOLED black. Tap a look to apply it."
                )
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    themeSwatchOptions.forEach { swatch ->
                        ThemeSwatchBox(
                            swatch = swatch,
                            selected = swatch.mode == selectedMode,
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeModeChange(swatch.mode) }
                        )
                    }
                }
            }
        }
        item {
            GroupCard(title = "Visual style", description = "How the app is drawn, not what it does.") {
                VisualStyles.ALL.forEachIndexed { index, style ->
                    ChoiceRow(
                        title = style.label,
                        description = style.description,
                        selected = style.id == VisualStyles.sanitize(visualStyle),
                        useRadio = false,
                        onSelect = { onVisualStyleChange(style.id) }
                    )
                    if (index != VisualStyles.ALL.lastIndex) RowDivider()
                }
            }
        }
        item {
            AppCard {
                SectionHeader(
                    title = "Accent colour",
                    description = "The hue that buttons, chips and highlights wear."
                )
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    AccentPresets.ALL.forEach { preset ->
                        AccentSwatchDot(
                            preset = preset,
                            selected = preset.id == AccentPresets.sanitize(accentPreset),
                            modifier = Modifier.weight(1f),
                            onClick = { onAccentPresetChange(preset.id) }
                        )
                    }
                }
            }
        }
        item {
            GroupCard(title = "Indicator & controls") {
                NavRow(
                    title = "Loading indicator",
                    description = "The small marker shown while a reply streams.",
                    icon = Icons.Default.Refresh,
                    onClick = { showLoadingSheet = true }
                )
                RowDivider()
                NavRow(
                    title = "Floating controls",
                    description = "Buttons that float over other apps.",
                    icon = Icons.Default.Tune,
                    onClick = { onNavigate("settings/appearance") }
                )
            }
        }
        item {
            CollapsibleCard(
                title = "Advanced",
                description = "Fine tuning for the floating indicator."
            ) {
                NavRow(
                    title = "Indicator colour & size",
                    description = "Tint and scale of the loading indicator.",
                    icon = Icons.Default.ColorLens,
                    onClick = { onNavigate("settings/appearance") }
                )
            }
        }
    }

    if (showLoadingSheet) {
        AppSheet(onDismissRequest = { showLoadingSheet = false }) {
            SheetHeader(
                title = "Loading indicator",
                description = "The marker shown while a reply streams in.",
                onClose = { showLoadingSheet = false }
            )
            Spacer(Modifier.height(Spacing.md))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color(0xFF141518)),
                contentAlignment = Alignment.Center
            ) {
                LoadingStylePreview(styleId = currentLoadingStyle, scale = 1f)
            }
            Spacer(Modifier.height(Spacing.sm))
            LOADING_STYLES.forEachIndexed { index, option ->
                ChoiceRow(
                    title = option.name,
                    description = option.description,
                    selected = currentLoadingStyle == option.id,
                    useRadio = false,
                    onSelect = { onSave(config.copy(loadingIndicatorStyle = option.id)) }
                )
                if (index != LOADING_STYLES.lastIndex) RowDivider()
            }
        }
    }
}

/** One accent preset: a colour dot with a check when it is the active accent. */
@Composable
private fun AccentSwatchDot(
    preset: AccentPreset,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color(preset.swatch))
                .border(
                    width = if (selected) 2.dp else Sizes.hairline,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.extra.hairline,
                    shape = androidx.compose.foundation.shape.CircleShape
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "${preset.label} selected",
                    tint = if (preset.id == "lime" || preset.id == "sunset") Color(0xFF171E06) else Color.White,
                    modifier = Modifier.size(Sizes.icon)
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = preset.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/** A theme preview: a rounded box in that theme's canvas colour, checked when it is the current one. */
@Composable
private fun ThemeSwatchBox(
    swatch: ThemeSwatchOption,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = Sizes.touchTarget)
            .height(64.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(swatch.background)
            .border(
                width = if (selected) 2.dp else Sizes.hairline,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.extra.hairline,
                shape = MaterialTheme.shapes.medium
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = swatch.onBackground,
                    modifier = Modifier.size(Sizes.icon)
                )
                Spacer(Modifier.height(Spacing.xxs))
            }
            Text(
                text = swatch.label,
                style = MaterialTheme.typography.labelMedium,
                color = swatch.onBackground
            )
        }
    }
}

// ------------------------------ Reliability ------------------------------

@Composable
private fun ReliabilityTabPage(
    accessibilityOn: Boolean,
    onNavigate: (String) -> Unit
) {
    SettingsTabPageList {
        item {
            GroupCard(title = "Service health") {
                SettingRow(
                    title = "Accessibility service",
                    description = if (accessibilityOn) {
                        "Connected and reading text events."
                    } else {
                        "Not connected yet. Open service health to enable it."
                    },
                    icon = Icons.Default.Accessibility
                ) {
                    StatusPill(
                        text = if (accessibilityOn) "Service on" else "Needs setup",
                        tone = if (accessibilityOn) StatusTone.Active else StatusTone.Warning
                    )
                }
                RowDivider()
                NavRow(
                    title = "Permissions & service health",
                    description = "Accessibility, notifications and battery settings.",
                    icon = Icons.Default.Security,
                    onClick = { onNavigate("permissions") }
                )
            }
        }
        item {
            GroupCard(title = "Diagnostics") {
                NavRow(
                    title = "Interface preview",
                    description = "Every colour, control and state in one place.",
                    icon = Icons.Default.Palette,
                    onClick = { onNavigate("preview") }
                )
            }
        }
    }
}

// ------------------------------ Data ------------------------------

@Composable
private fun DataTabPage(
    onNavigate: (String) -> Unit
) {
    SettingsTabPageList {
        item {
            GroupCard(title = "Usage") {
                NavRow(
                    title = "Token usage",
                    description = "Requests and tokens per provider, for this session and in total.",
                    icon = Icons.Default.Speed,
                    onClick = { onNavigate("settings/usage") }
                )
            }
        }
        item {
            GroupCard(title = "Backup") {
                NavRow(
                    title = "Backup & restore",
                    description = "Export everything to a file, or bring it back.",
                    icon = Icons.Default.Backup,
                    onClick = { onNavigate("backup") }
                )
                RowDivider()
                NavRow(
                    title = "Raw JSON editor",
                    description = "Edit the whole configuration as raw JSON.",
                    icon = Icons.Default.DataObject,
                    onClick = { onNavigate("backup") }
                )
            }
        }
    }
}

// ------------------------------ About ------------------------------

@Composable
private fun AboutTabPage(
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    SettingsTabPageList {
        item {
            GroupCard(title = "Learn") {
                NavRow(
                    title = "User guide",
                    description = "Every trigger, utility and shortcut.",
                    icon = Icons.Default.Info,
                    onClick = { onNavigate("guide") }
                )
                RowDivider()
                NavRow(
                    title = "Tips & examples",
                    description = "Features worth knowing about.",
                    icon = Icons.Default.Lightbulb,
                    onClick = { onNavigate("did_you_know") }
                )
            }
        }
        item {
            GroupCard(title = "About Prompt AI") {
                SettingRow(
                    title = "Version",
                    description = if (BuildConfig.SHOW_UPDATES) {
                        "Prompt AI ${BuildConfig.VERSION_NAME}"
                    } else {
                        "Prompt AI ${BuildConfig.VERSION_NAME} (F-Droid build)"
                    }
                ) {
                    Text(
                        text = BuildConfig.VERSION_NAME,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RowDivider()
                NavRow(
                    title = "Interface preview",
                    description = "Every colour, control and state in one place.",
                    icon = Icons.Default.Palette,
                    onClick = { onNavigate("preview") }
                )
                RowDivider()
                NavRow(
                    title = "Source code",
                    description = "Prompt AI is open source (GPL-3.0).",
                    icon = Icons.Default.Code,
                    onClick = {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/Stlucifer15t/TypeAssist")
                            )
                        )
                    }
                )
            }
        }
    }
}
