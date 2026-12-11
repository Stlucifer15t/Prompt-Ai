package com.typeassist.app.selection

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.gson.GsonBuilder
import com.typeassist.app.api.ApiErrorFormatter
import com.typeassist.app.api.CloudflareApiClient
import com.typeassist.app.api.CustomApiClient
import com.typeassist.app.api.GeminiApiClient
import com.typeassist.app.api.HttpClients
import com.typeassist.app.data.AppConfig
import com.typeassist.app.data.ConfigMigrations
import com.typeassist.app.data.LoadingIndicatorStyle
import com.typeassist.app.data.SecretStore
import com.typeassist.app.data.Secrets
import com.typeassist.app.ui.AccentPresets
import com.typeassist.app.ui.AppTheme
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.VisualStyles
import com.typeassist.app.ui.components.AppMark
import com.typeassist.app.ui.components.InlineSpinner
import com.typeassist.app.ui.components.SecondaryButton
import com.typeassist.app.ui.components.SmallButton
import com.typeassist.app.ui.components.StatusPill
import com.typeassist.app.ui.components.StatusTone
import kotlinx.coroutines.CancellationException

/**
 * ============================== SELECTION ACTIONS ==============================
 *
 * The "Prompt AI" entry in the system text-selection menu. Selecting text anywhere and tapping it
 * opens this dialog: pick an action, the selected text runs through the same provider pipeline the
 * triggers use, and the answer can replace the selection (the platform's PROCESS_TEXT reply), be
 * copied, or be retried.
 *
 * One menu entry on purpose: launchers truncate long PROCESS_TEXT menus, so everything else lives
 * behind this single dialog. The on-device model is not offered here because it is loaded inside
 * the accessibility service's process; the dialog says so plainly when it is the active provider.
 */
class SelectionActivity : ComponentActivity() {

    private var selectedText: String = ""
    private var readOnly: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val text = intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        selectedText = text
        readOnly = intent?.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false) ?: false

        val prefs = getSharedPreferences("GeminiConfig", Context.MODE_PRIVATE)
        val themeMode = prefs.getString("theme_mode", null) ?: "system"
        val visualStyle = VisualStyles.sanitize(prefs.getString(VisualStyles.PREFERENCE_KEY, null))
        val accentPreset = AccentPresets.sanitize(prefs.getString("accent_preset", null))
        val config = loadConfig(prefs)

        setContent {
            AppTheme(
                themeMode = themeMode,
                visualStyle = visualStyle,
                accentPreset = accentPreset
            ) {
                SelectionDialog(
                    config = config,
                    selectedText = selectedText,
                    readOnly = readOnly,
                    onClose = { finish() },
                    onReplaceSelection = { result ->
                        val data = Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, result)
                        setResult(Activity.RESULT_OK, data)
                        finish()
                    }
                )
            }
        }
    }

    /** The same config the app and the service read, decrypted the same way. */
    private fun loadConfig(prefs: android.content.SharedPreferences): AppConfig = try {
        val json = prefs.getString("config_json", null)
        val raw = if (json != null) {
            GsonBuilder().create().fromJson(json, AppConfig::class.java)
        } else {
            AppConfig()
        }
        val migrated = ConfigMigrations.apply(LoadingIndicatorStyle.sanitize(raw))
        Secrets.decryptConfig(migrated, SecretStore()::decrypt)
    } catch (e: Exception) {
        Log.w("SelectionActivity", "Config could not be read: ${e.message}")
        AppConfig()
    }
}

/** One selectable action: its label, the system prompt it sends, and the user text it sends. */
private data class SelectionAction(
    val label: String,
    val prompt: String,
    /** When null the selected text is the whole user message; otherwise it is prepended. */
    val wrapsSelection: Boolean = false
)

private val ACTIONS = listOf(
    SelectionAction(
        "Fix grammar",
        "Fix all grammar, spelling, and punctuation errors in the provided text. " +
            "Return ONLY the corrected text."
    ),
    SelectionAction(
        "Improve writing",
        "Fix all grammar, spelling, and punctuation errors in the provided text. Additionally, " +
            "improve the flow, clarity, and word choice to make it sound more natural and " +
            "professional. Return ONLY the improved text."
    ),
    SelectionAction(
        "Summarise",
        "Summarize the following text into 3-5 concise bullet points. Focus on the most important " +
            "information. Output only the bullet points."
    ),
    SelectionAction(
        "Make formal",
        "Rewrite the provided text in a formal, professional tone. Keep the meaning exactly. " +
            "Return ONLY the rewritten text."
    ),
    SelectionAction(
        "Make casual",
        "Rewrite the provided text in a relaxed, friendly, conversational tone. Keep the meaning " +
            "exactly. Return ONLY the rewritten text."
    )
)

@Composable
private fun SelectionDialog(
    config: AppConfig,
    selectedText: String,
    readOnly: Boolean,
    onClose: () -> Unit,
    onReplaceSelection: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var runningAction by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun run(action: SelectionAction) {
        if (selectedText.isBlank()) return
        runningAction = action.label
        result = null
        error = null
        val provider = when (config.provider) {
            "cloudflare" -> CloudflareApiClient(HttpClients.shared())
            "custom" -> CustomApiClient(HttpClients.shared())
            "local" -> null
            else -> GeminiApiClient(HttpClients.shared())
        }
        if (provider == null) {
            runningAction = null
            error = "The on-device model runs inside the writing service, so it cannot be used " +
                "from the selection menu. Use a cloud provider here, or run the trigger in the " +
                "field as usual."
            return
        }
        try {
            provider.generateResponse(
                prompt = action.prompt,
                userText = selectedText,
                config = config,
                image = null
            ) { outcome ->
                // The provider answers on a background thread; the UI is touched on the main one.
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    runningAction = null
                    outcome.fold(
                        onSuccess = { text ->
                            val cleaned = text.trim()
                            if (cleaned.isBlank()) {
                                error = "The model returned an empty answer. Try again or pick " +
                                    "another action."
                            } else {
                                result = cleaned
                            }
                        },
                        onFailure = { failure ->
                            if (failure is CancellationException) return@fold
                            error = ApiErrorFormatter.explain(failure)
                        }
                    )
                }
            }
        } catch (e: Exception) {
            runningAction = null
            error = ApiErrorFormatter.explain(e)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f))
            .padding(Spacing.lg),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xl)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppMark(size = 28.dp)
                    Spacer(Modifier.width(Spacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Prompt AI",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (readOnly) "Read-only selection" else "Selected text",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(Spacing.md))
                Text(
                    text = selectedText.ifBlank { "Nothing is selected." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(Spacing.md)
                )

                Spacer(Modifier.height(Spacing.lg))

                when {
                    runningAction != null -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            InlineSpinner()
                            Spacer(Modifier.width(Spacing.md))
                            Text(
                                text = "${runningAction}…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    result != null -> {
                        StatusPill(text = "Done", tone = StatusTone.Active)
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            text = result.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState())
                        )
                        error?.let { message ->
                            Spacer(Modifier.height(Spacing.sm))
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(Spacing.lg))
                        if (!readOnly) {
                            SecondaryButton(
                                text = "Replace selection",
                                onClick = { onReplaceSelection(result.orEmpty()) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(Spacing.sm))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SmallButton(
                                text = "Copy",
                                onClick = {
                                    val clipboard = context.getSystemService(
                                        android.content.Context.CLIPBOARD_SERVICE
                                    ) as android.content.ClipboardManager
                                    clipboard.setPrimaryClip(
                                        android.content.ClipData.newPlainText(
                                            "Prompt AI", result.orEmpty()
                                        )
                                    )
                                }
                            )
                            SmallButton(text = "Close", onClick = onClose)
                        }
                    }
                    else -> {
                        error?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(Spacing.md))
                        }
                        ACTIONS.forEachIndexed { index, action ->
                            SmallButton(
                                text = action.label,
                                onClick = { run(action) },
                                enabled = selectedText.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = com.typeassist.app.ui.Sizes.touchTarget)
                            )
                            if (index != ACTIONS.lastIndex) Spacer(Modifier.height(Spacing.sm))
                        }
                    }
                }
            }
        }
    }
}
