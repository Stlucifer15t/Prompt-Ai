package com.typeassist.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.typeassist.app.data.AppConfig
import com.typeassist.app.data.InlineCommand
import com.typeassist.app.data.Trigger
import com.typeassist.app.ui.MonoFamily
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.components.AppScaffold
import com.typeassist.app.ui.components.AppSearchField
import com.typeassist.app.ui.components.AppSheet
import com.typeassist.app.ui.components.AppTextField
import com.typeassist.app.ui.components.AppTopBar
import com.typeassist.app.ui.components.ConfirmDialog
import com.typeassist.app.ui.components.EmptyState
import com.typeassist.app.ui.components.GhostButton
import com.typeassist.app.ui.components.NoticeCard
import com.typeassist.app.ui.components.NoticeTone
import com.typeassist.app.ui.components.PrimaryButton
import com.typeassist.app.ui.components.SectionHeader
import com.typeassist.app.ui.components.SegmentedTabs
import com.typeassist.app.ui.components.SheetActions
import com.typeassist.app.ui.components.SheetHeader
import com.typeassist.app.ui.components.SheetTextActions
import com.typeassist.app.ui.components.SheetTextToolbar
import com.typeassist.app.ui.components.ShortcutCard

/**
 * ============================== COMMANDS ==============================
 *
 * Two kinds of shortcut, one list each: standard triggers that end a sentence, and inline commands
 * that run anywhere inside one. Editing happens in a sheet, so the fields get the full width of the
 * screen and the keyboard never fights the list.
 */
@Composable
fun CommandsScreen(
    config: AppConfig,
    onSave: (AppConfig) -> Unit,
    onBack: () -> Unit,
    onNavigateLibrary: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var editorOpen by remember { mutableStateOf(false) }
    var editingPattern by remember { mutableStateOf<String?>(null) }
    var draftPattern by remember { mutableStateOf(TextFieldValue()) }
    var draftPrompt by remember { mutableStateOf(TextFieldValue()) }
    var pendingDelete by remember { mutableStateOf<Trigger?>(null) }
    var pendingDeleteInline by remember { mutableStateOf<InlineCommand?>(null) }

    val triggers = config.triggers.orEmpty()
    val inlineCommands = config.inlineCommands.orEmpty()
    val query = searchQuery.trim()
    val visibleTriggers = triggers.filter {
        query.isBlank() || it.pattern.contains(query, true) || it.prompt.contains(query, true)
    }
    val visibleInline = inlineCommands.filter {
        query.isBlank() || it.pattern.contains(query, true) || it.prompt.contains(query, true)
    }
    val inlineMode = selectedTab == 1

    fun openEditor(pattern: String, prompt: String, original: String?) {
        draftPattern = TextFieldValue(pattern)
        draftPrompt = TextFieldValue(prompt)
        editingPattern = original
        editorOpen = true
    }

    fun commitDraft() {
        val pattern = draftPattern.text
        val prompt = draftPrompt.text
        if (pattern.isBlank() || prompt.isBlank()) return
        if (inlineMode) {
            val updated = inlineCommands.toMutableList().apply {
                editingPattern?.let { original -> removeIf { it.pattern == original } }
                removeIf { it.pattern == pattern }
                add(InlineCommand(pattern.trim(), prompt.trim()))
            }
            onSave(config.copy(inlineCommands = updated))
        } else {
            val updated = triggers.toMutableList().apply {
                editingPattern?.let { original -> removeIf { it.pattern == original } }
                removeIf { it.pattern == pattern }
                add(Trigger(pattern.trim(), prompt.trim()))
            }
            onSave(config.copy(triggers = updated))
        }
        editorOpen = false
    }

    AppScaffold(
        topBar = {
            AppTopBar(
                title = "Commands",
                onBack = onBack,
                large = true,
                actions = {
                    GhostButton(text = "Gallery", onClick = onNavigateLibrary)
                }
            )
        },
        floatingAction = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 2.dp
            ) {
                IconButton(
                    onClick = {
                        openEditor(
                            pattern = if (inlineMode) "(.ta:%)" else "@",
                            prompt = "",
                            original = null
                        )
                    },
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add command",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.screen,
                end = Spacing.screen,
                top = Spacing.sm,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.listGap)
        ) {
            item {
                Column {
                    SegmentedTabs(
                        items = listOf("Standard", "Inline"),
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it }
                    )
                    Spacer(Modifier.height(Spacing.md))
                    AppSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search commands"
                    )
                }
            }

            if (inlineMode) {
                item {
                    NoticeCard(
                        title = "Inline commands run mid-sentence",
                        message = "Place one anywhere in your text and the % is replaced with the " +
                            "surrounding words - handy for synonyms or a quick rewrite without " +
                            "losing context.",
                        tone = NoticeTone.Info,
                        icon = Icons.Default.Info
                    )
                }
            }

            val visibleCount = if (inlineMode) visibleInline.size else visibleTriggers.size
            item {
                SectionHeader(
                    title = if (inlineMode) "Inline commands" else "Standard commands",
                    description = when {
                        query.isNotBlank() -> "$visibleCount matching ${if (visibleCount == 1) "command" else "commands"}"
                        visibleCount == 0 -> "None yet"
                        else -> "$visibleCount ${if (visibleCount == 1) "command" else "commands"}, " +
                            if (inlineMode) "usable anywhere in a sentence" else "used at the end of your text"
                    }
                )
            }

            if (visibleCount == 0) {
                item {
                    EmptyState(
                        icon = Icons.Default.Bolt,
                        title = if (query.isBlank()) "No commands yet" else "Nothing matched",
                        description = if (query.isBlank()) {
                            "Add your own shortcut, or start from a ready-made prompt in the gallery."
                        } else {
                            "Try a different word, or clear the search."
                        },
                        actionLabel = if (query.isBlank()) "Browse the gallery" else null,
                        onAction = if (query.isBlank()) onNavigateLibrary else null
                    )
                }
            } else if (inlineMode) {
                items(visibleInline) { command ->
                    CommandCard(
                        pattern = command.pattern,
                        prompt = command.prompt,
                        inline = true,
                        onClick = { openEditor(command.pattern, command.prompt, command.pattern) },
                        onDelete = { pendingDeleteInline = command }
                    )
                }
            } else {
                items(visibleTriggers) { trigger ->
                    CommandCard(
                        pattern = trigger.pattern,
                        prompt = trigger.prompt,
                        inline = false,
                        onClick = { openEditor(trigger.pattern, trigger.prompt, trigger.pattern) },
                        onDelete = { pendingDelete = trigger }
                    )
                }
            }
        }
    }

    if (editorOpen) {
        val textToolbar = remember { SheetTextToolbar() }
        var focusedField by remember { mutableStateOf<CommandField?>(null) }

        fun trackFocus(field: CommandField): Modifier = Modifier.onFocusChanged { focus ->
            if (focus.isFocused && focusedField != field) {
                textToolbar.hide()
                focusedField = field
            } else if (!focus.isFocused && focusedField == field) {
                textToolbar.hide()
                focusedField = null
            }
        }

        AppSheet(onDismissRequest = { editorOpen = false }) {
            SheetHeader(
                title = if (editingPattern == null) "New command" else "Edit command",
                description = if (inlineMode) {
                    "Inline command: runs wherever you put it and replaces % with your text."
                } else {
                    "Standard command: runs when you finish your text with this trigger."
                },
                onClose = { editorOpen = false }
            )
            Spacer(Modifier.height(Spacing.lg))
            // The body scrolls and is height-bounded; Save/Cancel stay pinned below it, so a
            // long instruction can never push the buttons off the sheet.
            CompositionLocalProvider(LocalTextToolbar provides textToolbar) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    AppTextField(
                        value = draftPattern,
                        onValueChange = { draftPattern = it },
                        modifier = trackFocus(CommandField.Pattern),
                        label = if (inlineMode) "Pattern" else "Trigger",
                        placeholder = if (inlineMode) "(.ta:%)" else ".ta",
                        supporting = if (inlineMode) "Use % where your text should be inserted." else null
                    )
                    Spacer(Modifier.height(Spacing.md))
                    AppTextField(
                        value = draftPrompt,
                        onValueChange = { draftPrompt = it },
                        modifier = trackFocus(CommandField.Instruction),
                        label = "Instruction for the AI",
                        placeholder = "Rewrite this so it sounds professional",
                        singleLine = false,
                        minLines = 4
                    )
                }
            }
            val menuModifier = Modifier.padding(top = Spacing.sm)
            when (focusedField) {
                CommandField.Pattern -> SheetTextActions(draftPattern, { draftPattern = it }, textToolbar, menuModifier)
                CommandField.Instruction -> SheetTextActions(draftPrompt, { draftPrompt = it }, textToolbar, menuModifier)
                null -> Unit
            }
            SheetActions {
                PrimaryButton(
                    text = "Save",
                    onClick = { commitDraft() },
                    modifier = Modifier.weight(1f),
                    enabled = draftPattern.text.isNotBlank() && draftPrompt.text.isNotBlank()
                )
                GhostButton(text = "Cancel", onClick = { editorOpen = false })
            }
        }
    }

    pendingDelete?.let { target ->
        ConfirmDialog(
            title = "Delete “${target.pattern}”?",
            message = "This shortcut is removed from your commands. You can add it again from the gallery.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onSave(config.copy(triggers = triggers.toMutableList().apply { remove(target) }))
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    pendingDeleteInline?.let { target ->
        ConfirmDialog(
            title = "Delete “${target.pattern}”?",
            message = "This inline command is removed from your commands.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                onSave(
                    config.copy(
                        inlineCommands = inlineCommands.toMutableList().apply { remove(target) }
                    )
                )
                pendingDeleteInline = null
            },
            onDismiss = { pendingDeleteInline = null }
        )
    }
}

private enum class CommandField { Pattern, Instruction }

/** One command as its own card: the trigger as a chip, the prompt as a muted preview line. */
@Composable
private fun CommandCard(
    pattern: String,
    prompt: String,
    inline: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    // A tap edits; a long press copies the command, since the card's clickable area would
    // otherwise swallow the gesture and the text cannot be selected.
    fun copyCommand() {
        val text = if (prompt.isBlank()) pattern else "$pattern $prompt"
        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
            as? android.content.ClipboardManager
        clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Prompt AI command", text))
        android.widget.Toast.makeText(context, "Command copied", android.widget.Toast.LENGTH_SHORT).show()
    }
    ShortcutCard(
        trigger = pattern,
        preview = prompt,
        badge = if (inline) "Inline" else null,
        onEdit = onClick,
        onCopy = ::copyCommand,
        onDelete = onDelete,
        deleteLabel = "Delete command"
    )
}

/** Kept public: the guide and the gallery both show a trigger the same way. */
@Composable
fun TriggerChipStyle(pattern: String) {
    Text(
        text = pattern,
        style = MaterialTheme.typography.bodyMedium,
        fontFamily = MonoFamily,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    )
}
