package com.typeassist.app.data

import com.typeassist.app.utils.ModelInfo
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * ============================== MODEL CATALOGUE ==============================
 *
 * Where the "Discover" tab gets its models. Two sources:
 *
 *  * A **curated shortlist** of known-good instruct GGUFs spanning the size range - always
 *    available, even offline, and the source of the first-run recommendation.
 *  * **Live search** against the public Hugging Face API (no key, no account), so the catalogue
 *    stays current without shipping an app update.
 *
 * Both produce [CatalogEntry]s; the fit engine in `ModelFit` judges each against the device.
 */
data class CatalogEntry(
    /** Hugging Face repo id, e.g. "bartowski/Llama-3.2-3B-Instruct-GGUF". */
    val repoId: String,
    val title: String,
    val description: String,
    /** The GGUF file to download, with its repo-relative path. */
    val fileName: String,
    val downloadUrl: String,
    val fileSizeBytes: Long,
    /** Parsed from the filename when possible; drives the fit verdict. */
    val info: ModelInfo?
)

object HuggingFaceCatalog {

    private const val API_BASE = "https://huggingface.co"
    private const val GB = 1024.0 * 1024.0 * 1024.0

    /** Cache so tab switches and re-renders do not refetch. */
    @Volatile private var cachedSearch: Pair<Long, List<CatalogEntry>>? = null
    private const val CACHE_MS = 5L * 60L * 1000L

    /**
     * Known-good instruct models, one per size band. File names are the standard bartowski
     * Q4_K_M uploads; sizes are approximate and refreshed from the API when it is reachable.
     */
    fun curated(): List<CatalogEntry> = listOf(
        entry(
            "bartowski/SmolLM2-360M-Instruct-GGUF",
            "SmolLM2 360M Instruct",
            "Tiny and quick. Answers feel simple, but it never leaves you waiting.",
            "SmolLM2-360M-Instruct-Q4_K_M.gguf",
            280L * 1024 * 1024
        ),
        entry(
            "bartowski/Qwen2.5-0.5B-Instruct-GGUF",
            "Qwen2.5 0.5B Instruct",
            "The smallest model that still follows instructions reliably.",
            "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf",
            400L * 1024 * 1024
        ),
        entry(
            "bartowski/Qwen2.5-1.5B-Instruct-GGUF",
            "Qwen2.5 1.5B Instruct",
            "A good balance for modest phones: capable, still quick.",
            "Qwen2.5-1.5B-Instruct-Q4_K_M.gguf",
            (1.1 * GB).toLong()
        ),
        entry(
            "bartowski/Llama-3.2-1B-Instruct-GGUF",
            "Llama 3.2 1B Instruct",
            "Meta's small model; strong everyday writing quality.",
            "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            808L * 1024 * 1024
        ),
        entry(
            "bartowski/Llama-3.2-3B-Instruct-GGUF",
            "Llama 3.2 3B Instruct",
            "The sweet spot on mid-range phones: noticeably smarter than 1B.",
            "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            (2.0 * GB).toLong()
        ),
        entry(
            "bartowski/Phi-3.5-mini-instruct-GGUF",
            "Phi 3.5 mini",
            "Microsoft's small model; punches above its size on reasoning.",
            "Phi-3.5-mini-instruct-Q4_K_M.gguf",
            (2.2 * GB).toLong()
        ),
        entry(
            "bartowski/gemma-2-2b-it-GGUF",
            "Gemma 2 2B",
            "Google's compact model with clean, natural writing.",
            "gemma-2-2b-it-Q4_K_M.gguf",
            (1.7 * GB).toLong()
        ),
        entry(
            "bartowski/Meta-Llama-3.1-8B-Instruct-GGUF",
            "Llama 3.1 8B Instruct",
            "Flagship quality. Needs a phone with plenty of memory.",
            "Meta-Llama-3.1-8B-Instruct-Q4_K_M.gguf",
            (4.9 * GB).toLong()
        ),
        entry(
            "bartowski/Qwen2.5-7B-Instruct-GGUF",
            "Qwen2.5 7B Instruct",
            "The strongest everyday model that still fits many phones.",
            "Qwen2.5-7B-Instruct-Q4_K_M.gguf",
            (4.7 * GB).toLong()
        )
    )

    private fun entry(repoId: String, title: String, description: String, fileName: String, sizeBytes: Long): CatalogEntry {
        val repo = repoId.substringBefore('/')
        val path = repoId.substringAfter('/')
        return CatalogEntry(
            repoId = repoId,
            title = title,
            description = description,
            fileName = fileName,
            downloadUrl = "$API_BASE/$repo/$path/resolve/main/$fileName",
            fileSizeBytes = sizeBytes,
            info = ModelInfo.parse(fileName)
        )
    }

    /**
     * Live search over Hugging Face GGUF models, sorted by downloads. Returns the curated list
     * unchanged when the network or the API is unavailable - the screen stays useful offline.
     */
    fun search(client: OkHttpClient, query: String, limit: Int = 30): List<CatalogEntry> {
        val effectiveQuery = query.trim()
        if (effectiveQuery.isBlank()) return curated()
        cachedSearch?.let { (at, entries) ->
            if (System.currentTimeMillis() - at < CACHE_MS) {
                return entries.filter { it.title.contains(effectiveQuery, true) || it.repoId.contains(effectiveQuery, true) }
            }
        }
        return try {
            val url = "$API_BASE/api/models?filter=gguf&search=${java.net.URLEncoder.encode(effectiveQuery, "UTF-8")}" +
                "&sort=downloads&direction=-1&limit=$limit"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return curated()
                val body = response.body?.string() ?: return curated()
                val array = JSONArray(body)
                (0 until array.length()).mapNotNull { index ->
                    parseModel(array.getJSONObject(index))
                }
            }
        } catch (e: Exception) {
            curated()
        }
    }

    /** Turns one HF API model object into an entry, picking its most useful GGUF file. */
    private fun parseModel(obj: JSONObject): CatalogEntry? {
        val repoId = obj.optString("id").orEmpty()
        if (repoId.isBlank() || !repoId.contains('/')) return null
        val siblings = obj.optJSONArray("siblings") ?: return null
        // Prefer a Q4_K_M file (the quality/size sweet spot), then any quantised file.
        val ggufFiles = (0 until siblings.length())
            .map { siblings.getJSONObject(it).optString("rfilename").orEmpty() }
            .filter { it.endsWith(".gguf") && !it.contains("split") }
        val chosen = ggufFiles.firstOrNull { it.contains("Q4_K_M") }
            ?: ggufFiles.firstOrNull { it.contains("Q4") }
            ?: ggufFiles.firstOrNull()
        if (chosen == null) return null
        val repo = repoId.substringBefore('/')
        val path = repoId.substringAfter('/')
        val size = obj.optLong("usedStorage", 0L)
        return CatalogEntry(
            repoId = repoId,
            title = repoId.substringAfter('/').removeSuffix("-GGUF"),
            description = "From Hugging Face · ${repo}",
            fileName = chosen,
            downloadUrl = "$API_BASE/$repoId/resolve/main/$chosen",
            fileSizeBytes = if (ggufFiles.size == 1) size else 0L,
            info = ModelInfo.parse(chosen)
        )
    }
}
