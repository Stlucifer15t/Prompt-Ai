package com.typeassist.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.typeassist.app.api.HttpClients
import com.typeassist.app.api.ModelDownloader
import com.typeassist.app.data.AppConfig
import com.typeassist.app.data.CatalogEntry
import com.typeassist.app.data.HuggingFaceCatalog
import com.typeassist.app.data.SnippetVariables
import com.typeassist.app.data.isReasoningModel
import com.typeassist.app.ui.MonoFamily
import com.typeassist.app.ui.Spacing
import com.typeassist.app.ui.components.AppCard
import com.typeassist.app.ui.components.AppScaffold
import com.typeassist.app.ui.components.AppSearchField
import com.typeassist.app.ui.components.AppTextField
import com.typeassist.app.ui.components.AppTopBar
import com.typeassist.app.ui.components.CardFact
import com.typeassist.app.ui.components.CardTone
import com.typeassist.app.ui.components.CollapsibleCard
import com.typeassist.app.ui.components.DangerButton
import com.typeassist.app.ui.components.GhostButton
import com.typeassist.app.ui.components.GroupCard
import com.typeassist.app.ui.components.InlineError
import com.typeassist.app.ui.components.NoticeCard
import com.typeassist.app.ui.components.NoticeTone
import com.typeassist.app.ui.components.PrimaryButton
import com.typeassist.app.ui.components.RowDivider
import com.typeassist.app.ui.components.ScreenIntro
import com.typeassist.app.ui.components.SecondaryButton
import com.typeassist.app.ui.components.SegmentedTabs
import com.typeassist.app.ui.components.SectionHeader
import com.typeassist.app.ui.components.SettingRow
import com.typeassist.app.ui.components.SmallButton
import com.typeassist.app.ui.components.StatusPill
import com.typeassist.app.ui.components.StatusTone
import com.typeassist.app.ui.components.SwitchRow
import com.typeassist.app.utils.DeviceProfile
import com.typeassist.app.utils.FitVerdict
import com.typeassist.app.utils.LocalTier
import com.typeassist.app.utils.ModelFit
import com.typeassist.app.utils.ModelFitEngine
import com.typeassist.app.utils.ModelSpeed
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * ============================== LOCAL MODEL ==============================
 *
 * Bring your own GGUF file and run everything on the device. The screen is built around the three
 * things that actually go wrong with local inference: no model selected, the model still sitting in
 * app storage, and a reasoning model's thinking tokens leaking into the answer. Each of those has a
 * control or an explanation right next to it.
 */
@Composable
fun LocalLlmScreen(
    config: AppConfig,
    onSave: (AppConfig) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var modelPath by remember { mutableStateOf(config.localLlmConfig.modelPath) }
    var temperature by remember { mutableFloatStateOf(config.localLlmConfig.temperature) }
    var topP by remember { mutableFloatStateOf(config.localLlmConfig.topP) }
    var maxTokens by remember { mutableFloatStateOf(config.localLlmConfig.maxTokens.toFloat()) }
    var threads by remember { mutableFloatStateOf(config.localLlmConfig.numThreads.toFloat()) }
    var useGpu by remember { mutableStateOf(config.localLlmConfig.useGpu) }
    var disableReasoning by remember { mutableStateOf(config.localLlmConfig.disableReasoning) }

    val cacheFile = remember(modelPath) { File(context.cacheDir, "local_model.gguf") }
    var cachedSize by remember(modelPath) {
        mutableLongStateOf(if (cacheFile.exists()) cacheFile.length() else 0L)
    }

    // -- In-app model download --
    val downloader = remember { ModelDownloader(HttpClients.shared()) }
    var downloadUrl by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }
    var downloadError by remember { mutableStateOf<String?>(null) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(-1L) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                Log.w("LocalLlmScreen", "Could not take persistable permission: ${e.message}")
            }
            val picked = it.toString()
            modelPath = picked
            onSave(config.copy(localLlmConfig = config.localLlmConfig.copy(modelPath = picked)))
        }
    }

    fun clearLocalModelStorage() {
        val freedBytes = if (cacheFile.exists()) cacheFile.length() else 0L
        if (cacheFile.exists()) {
            try {
                cacheFile.delete()
            } catch (e: Exception) {
                Log.e("LocalLlmScreen", "Failed to delete cached model file: ${e.message}")
            }
        }
        cachedSize = 0L
        modelPath = ""
        onSave(config.copy(localLlmConfig = config.localLlmConfig.copy(modelPath = "")))
        val freedText = if (freedBytes > 0) " Freed ${formatFileSize(freedBytes)}." else ""
        Toast.makeText(context, "Local model reference cleared.$freedText", Toast.LENGTH_LONG).show()
    }

    val isActive = config.provider == "local"
    val fileName = modelName(context, modelPath)
    val looksLikeReasoningModel = isReasoningModel(modelPath)

    // The device profile drives the Discover tab: what fits, and what one-tap setup writes.
    val profile = remember { DeviceProfile.read(context) }

    /**
     * Downloads a GGUF from [url] into the app cache. When [applyRecommended] is set (the Discover
     * tab's one-tap setup), the recommended threads and GPU setting for this phone are written
     * together with the model path, so the model is ready to use the moment it lands.
     */
    fun startDownload(url: String, applyRecommended: Boolean) {
        if (url.isBlank() || downloading) return
        downloading = true
        downloadedBytes = 0L
        totalBytes = -1L
        downloadError = null
        downloader.download(
            url = url,
            destination = cacheFile,
            onProgress = { done, total ->
                downloadedBytes = done
                totalBytes = total
            },
            onFinished = { result ->
                downloading = false
                result.fold(
                    onSuccess = { file ->
                        modelPath = file.absolutePath
                        cachedSize = file.length()
                        val recommended = ModelFitEngine.recommendedSettings(profile)
                        val newLocalConfig = if (applyRecommended) {
                            config.localLlmConfig.copy(
                                modelPath = file.absolutePath,
                                numThreads = recommended.first,
                                useGpu = recommended.second
                            )
                        } else {
                            config.localLlmConfig.copy(modelPath = file.absolutePath)
                        }
                        onSave(config.copy(localLlmConfig = newLocalConfig))
                        Toast.makeText(
                            context,
                            if (applyRecommended) {
                                "Model downloaded and set up for your phone"
                            } else {
                                "Model downloaded and ready"
                            },
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    onFailure = { error ->
                        downloadError = error.message ?: "The download failed."
                    }
                )
            }
        )
    }

    // Discover first when nothing is set up yet: the fastest path to a working offline model.
    var tab by rememberSaveable { mutableIntStateOf(if (modelPath.isBlank()) 0 else 1) }

    AppScaffold(
        topBar = { AppTopBar(title = "Local model", onBack = onBack, large = true) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SegmentedTabs(
                items = listOf("Discover", "On device"),
                selectedIndex = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = Spacing.screen)
            )
            if (tab == 0) {
                DiscoverContent(
                    profile = profile,
                    hasModel = modelPath.isNotBlank(),
                    downloading = downloading,
                    downloadedBytes = downloadedBytes,
                    totalBytes = totalBytes,
                    downloadError = downloadError,
                    onDownload = { url -> startDownload(url, applyRecommended = true) },
                    onOpenOnDevice = { tab = 1 }
                )
            } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = Spacing.screen,
                end = Spacing.screen,
                top = Spacing.sm,
                bottom = Spacing.xxxl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            item {
                ScreenIntro(
                    "Runs a GGUF model with llama.cpp, entirely on this device. Nothing is sent " +
                        "anywhere and no API key is needed."
                )
            }

            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fileName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontFamily = MonoFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(Spacing.xs))
                            StatusPill(
                                text = when {
                                    modelPath.isBlank() -> "No model selected"
                                    isActive -> "Active provider"
                                    else -> "Selected"
                                },
                                tone = when {
                                    modelPath.isBlank() -> StatusTone.Warning
                                    isActive -> StatusTone.Active
                                    else -> StatusTone.Idle
                                }
                            )
                        }
                    }
                    if (cachedSize > 0L) {
                        Spacer(Modifier.height(Spacing.md))
                        CardFact(
                            label = "Copied into app storage",
                            value = formatFileSize(cachedSize)
                        )
                    }
                    Spacer(Modifier.height(Spacing.lg))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SmallButton(
                            text = if (modelPath.isBlank()) "Select model" else "Change model",
                            primary = modelPath.isBlank(),
                            onClick = { launcher.launch(arrayOf("*/*")) }
                        )
                        if (modelPath.isNotBlank() || cachedSize > 0L) {
                            SmallButton(
                                text = "Clear model cache",
                                onClick = { clearLocalModelStorage() }
                            )
                        }
                    }
                }
            }

            item {
                NoticeCard(
                    title = "Small models need simple instructions",
                    message = "Models under roughly 1.5B parameters often ignore complex prompts, " +
                        "answer with nothing when the token budget is low, or reply off-topic. If " +
                        "results look wrong, raise max tokens or pick a bigger model.",
                    tone = NoticeTone.Warning,
                    icon = Icons.Default.Info
                )
            }

            item {
                PrimaryButton(
                    text = if (isActive) "Local model is the active provider" else "Set as active provider",
                    onClick = {
                        onSave(config.copy(provider = "local"))
                        Toast.makeText(
                            context,
                            "Local model saved as the active provider.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isActive
                )
            }

            item { SectionHeader(title = "Performance") }
            item {
                GroupCard {
                    SwitchRow(
                        title = "Use GPU acceleration (Vulkan)",
                        description = "Much faster on modern Mali and Adreno GPUs. Leave it off if " +
                            "the device gets hot or output looks corrupted.",
                        checked = useGpu,
                        onCheckedChange = {
                            useGpu = it
                            onSave(config.copy(localLlmConfig = config.localLlmConfig.copy(useGpu = it)))
                        }
                    )
                    RowDivider()
                    SettingRow(
                        title = "CPU threads",
                        description = "Match your device's performance cores, usually 4 or 8.",
                        icon = Icons.Default.Memory
                    ) {
                        Text(
                            text = "${threads.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Slider(
                        value = threads,
                        onValueChange = { threads = it },
                        onValueChangeFinished = {
                            onSave(
                                config.copy(
                                    localLlmConfig = config.localLlmConfig.copy(numThreads = threads.toInt())
                                )
                            )
                        },
                        valueRange = 1f..8f,
                        steps = 7
                    )
                }
            }

            if (looksLikeReasoningModel || disableReasoning) {
                item {
                    CollapsibleCard(
                        title = "Advanced",
                        description = "Reasoning-model handling.",
                        initiallyExpanded = looksLikeReasoningModel
                    ) {
                        NoticeCard(
                            title = "Reasoning model detected",
                            message = "This model writes its internal thinking (<think>…</think>) before " +
                                "the answer. Prompt AI strips it from the final text automatically, and the " +
                                "switch below can suppress it completely.",
                            tone = NoticeTone.Info,
                            icon = Icons.Default.Info
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        GroupCard {
                            SwitchRow(
                                title = "Disable reasoning output",
                                description = if (looksLikeReasoningModel) {
                                    "Sends a /no_think hint and removes <think> blocks from the answer."
                                } else {
                                    "For reasoning models: suppress thinking tokens and strip <think> blocks."
                                },
                                checked = disableReasoning,
                                onCheckedChange = {
                                    disableReasoning = it
                                    onSave(
                                        config.copy(
                                            localLlmConfig = config.localLlmConfig.copy(disableReasoning = it)
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item { SectionHeader(title = "Sampling") }
            item {
                AppCard {
                    SettingRow(
                        title = "Temperature",
                        description = "Higher is more creative, lower is more literal."
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2f", temperature),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Slider(
                        value = temperature,
                        onValueChange = {
                            temperature = it
                            onSave(
                                config.copy(localLlmConfig = config.localLlmConfig.copy(temperature = it))
                            )
                        },
                        valueRange = 0f..2f
                    )
                    RowDivider(insetStart = false)
                    Spacer(Modifier.height(Spacing.sm))
                    SettingRow(
                        title = "Top-P",
                        description = "Limits the model to the most likely tokens."
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2f", topP),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Slider(
                        value = topP,
                        onValueChange = {
                            topP = it
                            onSave(config.copy(localLlmConfig = config.localLlmConfig.copy(topP = it)))
                        },
                        valueRange = 0f..1f
                    )
                    RowDivider(insetStart = false)
                    Spacer(Modifier.height(Spacing.sm))
                    SettingRow(
                        title = "Max tokens",
                        description = "The longest answer the model may produce."
                    ) {
                        Text(
                            text = "${maxTokens.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Slider(
                        value = maxTokens,
                        onValueChange = {
                            maxTokens = it
                            onSave(
                                config.copy(
                                    localLlmConfig = config.localLlmConfig.copy(maxTokens = it.toInt())
                                )
                            )
                        },
                        valueRange = 64f..2048f,
                        steps = 31
                    )
                }
            }

            item { SectionHeader(title = "Getting a model") }
            item {
                AppCard {
                    Text(
                        text = "Download a GGUF model straight into the app by pasting its link, or " +
                            "download it yourself (for example Qwen2-0.5B-Instruct-GGUF from Hugging " +
                            "Face) and select it above. Either way Prompt AI uses the private app " +
                            "storage copy, which is what the cache figure refers to.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(Spacing.md))

                    // -- Download from a direct link --
                    val urlHint = when {
                        downloadError != null -> downloadError
                        downloadUrl.isNotBlank() && !downloader.looksLikeModelUrl(downloadUrl) ->
                            "That link does not end in .gguf — it may still work if it redirects to the file."
                        else -> null
                    }
                    AppTextField(
                        value = downloadUrl,
                        onValueChange = { downloadUrl = it; downloadError = null },
                        label = "Model link",
                        placeholder = "https://huggingface.co/…/resolve/main/model.gguf",
                        supporting = urlHint,
                        isError = downloadError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    if (downloading) {
                        val percent = if (totalBytes > 0) {
                            ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
                        } else -1
                        Text(
                            text = if (totalBytes > 0) {
                                "${formatFileSize(downloadedBytes)} of ${formatFileSize(totalBytes)} ($percent%)"
                            } else {
                                "${formatFileSize(downloadedBytes)} downloaded"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        LinearProgressIndicator(
                            progress = {
                                if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        GhostButton(text = "Cancel download", onClick = {
                            downloader.cancel()
                            downloading = false
                        })
                    } else {
                        SecondaryButton(
                            text = "Download model",
                            onClick = {
                                if (downloadUrl.isBlank()) {
                                    downloadError = "Paste a link to a .gguf file first."
                                } else {
                                    startDownload(downloadUrl, applyRecommended = false)
                                }
                            },
                            enabled = downloadUrl.isNotBlank()
                        )
                    }
                    if (downloadError != null) {
                        Spacer(Modifier.height(Spacing.xs))
                    }
                    Spacer(Modifier.height(Spacing.md))
                    DangerButton(
                        text = "Clear model cache",
                        onClick = { clearLocalModelStorage() },
                        enabled = cachedSize > 0L
                    )
                }
            }
        }
        }
        }
    }
}

/**
 * ============================== DISCOVER ==============================
 *
 * The model catalogue, ranked for this phone. The device profile decides what gets a green badge,
 * the curated shortlist guarantees the screen is useful offline, and live Hugging Face search keeps
 * it current. Downloading from here is one tap: the recommended threads and GPU setting for this
 * phone are written together with the model.
 */
@Composable
private fun DiscoverContent(
    profile: DeviceProfile,
    hasModel: Boolean,
    downloading: Boolean,
    downloadedBytes: Long,
    totalBytes: Long,
    downloadError: String?,
    onDownload: (String) -> Unit,
    onOpenOnDevice: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<CatalogEntry>?>(null) }
    var searching by remember { mutableStateOf(false) }

    val tier = LocalTier.forProfile(profile)
    val curated = remember {
        HuggingFaceCatalog.curated()
            .map { Pair(it, ModelFitEngine.fit(it.info, it.fileSizeBytes, profile)) }
            .sortedWith(
                compareBy({ it.second.verdict.ordinal }, { it.first.info?.paramsB ?: 99.0 })
            )
    }

    fun search(query: String) {
        searching = true
        scope.launch {
            val results = HuggingFaceCatalog.search(HttpClients.shared(), query)
            searchResults = results
            searching = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.screen,
            end = Spacing.screen,
            top = Spacing.sm,
            bottom = Spacing.xxxl
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        item {
            ScreenIntro(
                "Models that fit this phone, ranked before you download. Everything here runs " +
                    "on the device - no API key, no network at answer time."
            )
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "This phone: ${tier.label}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        Text(
                            text = "${"%.1f".format(profile.totalRamGb)} GB RAM · ${profile.cores} cores · ${profile.socModel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "Up to ${tier.maxParamsB.toBigDecimal().stripTrailingZeros().toPlainString()}B",
                        tone = StatusTone.Active
                    )
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = tier.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!hasModel) {
            item {
                AppCard(tone = CardTone.Accent) {
                    Text(
                        text = "Get a model that fits",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = "One tap downloads the best model for this phone and sets it up - " +
                            "threads, GPU and all. You can change it later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(Spacing.md))
                    val pick = curated.firstOrNull { it.second.verdict == FitVerdict.GREAT }
                        ?: curated.firstOrNull()
                    PrimaryButton(
                        text = if (pick != null) "Set up ${pick.first.title}" else "No model fits this phone",
                        onClick = { pick?.let { onDownload(it.first.downloadUrl) } },
                        enabled = pick != null && !downloading,
                        loading = downloading,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (downloading) {
            item {
                AppCard {
                    val percent = if (totalBytes > 0) {
                        ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
                    } else -1
                    Text(
                        text = if (totalBytes > 0) {
                            "Downloading… ${formatFileSize(downloadedBytes)} of ${formatFileSize(totalBytes)} ($percent%)"
                        } else {
                            "Downloading… ${formatFileSize(downloadedBytes)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    LinearProgressIndicator(
                        progress = {
                            if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        downloadError?.let { message ->
            item { InlineError(message = message) }
        }

        item {
            AppSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search Hugging Face GGUF models"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SmallButton(
                    text = if (searching) "Searching…" else "Search",
                    onClick = { search(searchQuery) },
                    enabled = searchQuery.isNotBlank() && !searching
                )
                if (searchResults != null) {
                    SmallButton(
                        text = "Show recommended",
                        onClick = { searchResults = null; searchQuery = "" }
                    )
                }
            }
        }

        val shown: List<Pair<CatalogEntry, ModelFit>> = if (searchResults != null) {
            (searchResults ?: emptyList()).map {
                Pair(it, ModelFitEngine.fit(it.info, it.fileSizeBytes, profile))
            }
        } else {
            curated
        }

        items(shown.size) { index ->
            val (entry, fit) = shown[index]
            CatalogCard(
                entry = entry,
                fit = fit,
                speedEstimate = ModelSpeed.estimateForParams(context, entry.info?.paramsB),
                enabled = !downloading,
                onDownload = { onDownload(entry.downloadUrl) }
            )
        }

        item {
            GhostButton(
                text = "Manage the model on this device",
                onClick = onOpenOnDevice
            )
        }
    }
}

/** One catalogue model: name, size facts, the fit verdict for this phone, and a download button. */
@Composable
private fun CatalogCard(
    entry: CatalogEntry,
    fit: ModelFit,
    speedEstimate: Float?,
    enabled: Boolean,
    onDownload: () -> Unit
) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = buildString {
                        entry.info?.paramsB?.let { params ->
                            append("${params.toBigDecimal().stripTrailingZeros().toPlainString()}B")
                            entry.info?.quant?.let { quant -> append(" · $quant") }
                            append(" · ")
                        }
                        append(formatFileSize(entry.fileSizeBytes))
                        speedEstimate?.let { speed -> append(" · ≈ ${speed.toInt()} tok/s") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            StatusPill(
                text = fit.verdict.label,
                tone = when (fit.verdict) {
                    FitVerdict.GREAT -> StatusTone.Active
                    FitVerdict.TIGHT -> StatusTone.Warning
                    FitVerdict.TOO_BIG -> StatusTone.Critical
                }
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = fit.reason,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.sm))
        SmallButton(
            text = if (fit.verdict == FitVerdict.TOO_BIG) "Too big for this phone" else "Download & set up",
            onClick = onDownload,
            enabled = enabled && fit.verdict != FitVerdict.TOO_BIG
        )
    }
}

/** Best-effort file name for a SAF uri or a plain path. */
private fun modelName(context: android.content.Context, uriOrPath: String): String {    if (uriOrPath.isBlank()) return "No model selected"
    if (!uriOrPath.startsWith("content://")) {
        return uriOrPath.substringAfterLast('/').ifBlank { uriOrPath }
    }
    return try {
        val cursor = context.contentResolver.query(
            Uri.parse(uriOrPath),
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0) it.getString(index) else "Selected model"
            } else "Selected model"
        } ?: "Selected model"
    } catch (e: Exception) {
        "Selected model"
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
