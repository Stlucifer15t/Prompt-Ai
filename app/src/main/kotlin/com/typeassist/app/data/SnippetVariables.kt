package com.typeassist.app.data

import android.content.ClipboardManager
import android.content.Context
import com.typeassist.app.utils.UtilityBelt

/**
 * ============================== SNIPPET VARIABLES ==============================
 *
 * Snippets can carry placeholders that are filled in at the moment the snippet is inserted, not
 * when it is saved: `{{clipboard}}`, `{{date}}`, `{{time}}` and `{{app}}`. That turns a static
 * snippet into a small template - a greeting that always carries today's date, or a signature that
 * pulls the copied text in - without any AI and without leaving the phone.
 *
 * Unknown placeholders are left exactly as written, so a snippet that legitimately contains
 * `{{something}}` for another tool is never mangled. An empty clipboard resolves to an empty
 * string; the caller decides whether to warn about it.
 */
object SnippetVariables {

    const val CLIPBOARD = "{{clipboard}}"
    const val DATE = "{{date}}"
    const val TIME = "{{time}}"
    const val APP = "{{app}}"

    /** The variables on offer, with the labels the editor shows. */
    val ALL: List<Pair<String, String>> = listOf(
        CLIPBOARD to "Clipboard",
        DATE to "Date",
        TIME to "Time",
        APP to "App name"
    )

    /**
     * Replaces every known variable in [text]. [appLabel] is the human-readable name of the app
     * the snippet is being typed into; when it cannot be determined the raw package name is used.
     */
    fun resolve(text: String, clipboard: String?, appLabel: String?): String {
        if (!text.contains("{{")) return text
        return text
            .replace(CLIPBOARD, clipboard.orEmpty())
            .replace(DATE, UtilityBelt.getDate())
            .replace(TIME, UtilityBelt.getTime())
            .replace(APP, appLabel.orEmpty().ifBlank { "this app" })
    }

    /** Convenience for call sites that already hold a [Context]. */
    fun resolve(text: String, context: Context, packageName: String?): String {
        val clipboard = try {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            manager?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        } catch (e: Exception) {
            null
        }
        return resolve(text, clipboard, appLabelFor(context, packageName))
    }

    /** The display name of an app, best effort; the package name is the fallback. */
    fun appLabelFor(context: Context, packageName: String?): String? {
        if (packageName.isNullOrBlank()) return null
        return try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (e: Exception) {
            packageName
        }
    }
}
