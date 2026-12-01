package com.typeassist.app.data

import java.io.Serializable

/** Per-provider model history; endpoint scoping prevents mixing IDs from unrelated custom APIs. */
data class ModelSelectionPreference(
    var provider: String = "",
    var endpoint: String = "",
    var modelId: String = "",
    var isFavorite: Boolean = false,
    var lastSelectedAt: Long = 0L
) : Serializable

object ModelSelectionPreferences {
    private const val MAX_STORED_MODELS = 100

    /** How long a selection counts as "recent" in the model picker: one day. */
    const val RECENT_WINDOW_MS = 24L * 60L * 60L * 1000L

    /**
     * The model IDs selected on this endpoint within [RECENT_WINDOW_MS], newest first. Older
     * selections stay stored (a favourite or a re-selection revives them) but stop being
     * suggested as recent, so the picker never fills up with stale entries.
     */
    fun recentModelIds(
        preferences: List<ModelSelectionPreference>?,
        provider: String,
        endpoint: String,
        now: Long = System.currentTimeMillis()
    ): List<String> =
        forEndpoint(preferences, provider, endpoint)
            .filter { it.lastSelectedAt > 0L && now - it.lastSelectedAt <= RECENT_WINDOW_MS }
            .sortedByDescending { it.lastSelectedAt }
            .map { it.modelId }
            .distinct()

    fun forEndpoint(
        preferences: List<ModelSelectionPreference>?,
        provider: String,
        endpoint: String
    ): List<ModelSelectionPreference> {
        val key = endpointKey(provider, endpoint)
        return preferences.orEmpty()
            .filter { it.provider == provider && it.endpoint == key && it.modelId.isNotBlank() }
    }

    fun recordSelection(
        preferences: List<ModelSelectionPreference>?,
        provider: String,
        endpoint: String,
        modelId: String,
        selectedAt: Long = System.currentTimeMillis()
    ): MutableList<ModelSelectionPreference> {
        val model = modelId.trim()
        if (model.isBlank()) return preferences.orEmpty().toMutableList()
        val key = endpointKey(provider, endpoint)
        val entries = preferences.orEmpty().toMutableList()
        val index = entries.indexOfFirst {
            it.provider == provider && it.endpoint == key && it.modelId.equals(model, ignoreCase = true)
        }
        val existing = if (index >= 0) entries.removeAt(index) else null
        entries.add(
            existing?.copy(modelId = model, lastSelectedAt = selectedAt)
                ?: ModelSelectionPreference(provider, key, model, isFavorite = false, lastSelectedAt = selectedAt)
        )
        return trim(entries)
    }

    fun toggleFavorite(
        preferences: List<ModelSelectionPreference>?,
        provider: String,
        endpoint: String,
        modelId: String
    ): MutableList<ModelSelectionPreference> {
        val model = modelId.trim()
        if (model.isBlank()) return preferences.orEmpty().toMutableList()
        val key = endpointKey(provider, endpoint)
        val entries = preferences.orEmpty().toMutableList()
        val index = entries.indexOfFirst {
            it.provider == provider && it.endpoint == key && it.modelId.equals(model, ignoreCase = true)
        }
        if (index >= 0) {
            val current = entries[index]
            entries[index] = current.copy(isFavorite = !current.isFavorite)
        } else {
            entries.add(ModelSelectionPreference(provider, key, model, isFavorite = true))
        }
        return trim(entries)
    }

    fun endpointKey(provider: String, endpoint: String): String {
        if (provider == "gemini") return "gemini"
        return endpoint.trim()
            .removeSuffix("/")
            .removeSuffix("/chat/completions")
            .removeSuffix("/models")
            .removeSuffix("/")
    }

    /**
     * Collapses duplicate entries for the same provider + endpoint + model ID (case-insensitive),
     * keeping one row per model. Favourites win, and the most recent selection time is kept.
     * Also drops blank model IDs and normalises endpoint/model strings.
     */
    fun sanitize(preferences: List<ModelSelectionPreference>?): MutableList<ModelSelectionPreference> {
        val byModel = LinkedHashMap<String, ModelSelectionPreference>()
        preferences.orEmpty().forEach { entry ->
            val provider = entry.provider.trim()
            val model = entry.modelId.trim()
            if (provider.isEmpty() || model.isEmpty()) return@forEach
            val endpoint = endpointKey(provider, entry.endpoint)
            val key = provider + "\u0000" + endpoint + "\u0000" + model.lowercase()
            val existing = byModel[key]
            byModel[key] = if (existing == null) {
                entry.copy(provider = provider, endpoint = endpoint, modelId = model)
            } else {
                existing.copy(
                    modelId = model,
                    isFavorite = existing.isFavorite || entry.isFavorite,
                    lastSelectedAt = maxOf(existing.lastSelectedAt, entry.lastSelectedAt)
                )
            }
        }
        return trim(byModel.values.toMutableList())
    }

    private fun trim(entries: MutableList<ModelSelectionPreference>): MutableList<ModelSelectionPreference> {
        if (entries.size <= MAX_STORED_MODELS) return entries
        val retained = entries
            .sortedWith(compareByDescending<ModelSelectionPreference> { it.isFavorite }
                .thenByDescending { it.lastSelectedAt })
            .take(MAX_STORED_MODELS)
        return retained.toMutableList()
    }
}
