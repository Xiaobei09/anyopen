package com.rt334.anyopen.data.backup

import com.rt334.anyopen.data.model.ForwardActionMode
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.RuleWithTargets
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** A serializable rule target, decoupled from Room primary keys. */
data class BackupTarget(
    val packageName: String,
    val activityName: String = "",
    val customOverrideMime: String = "",
    val customForwardMode: String = "",
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

/** A serializable rule, decoupled from Room primary keys. */
data class BackupRule(
    val name: String,
    val category: String,
    val pattern: String,
    val sourceAction: String = "ANY",
    val overrideMime: String = "",
    val forwardMode: String = ForwardActionMode.KEEP_ORIGINAL.name,
    val autoLaunch: Boolean = false,
    val iconKey: String = "file",
    val enabled: Boolean = true,
    val targets: List<BackupTarget> = emptyList()
)

/** A decoded backup plus how many entries were dropped as malformed. */
data class BackupDecodeResult(
    val rules: List<BackupRule>,
    val skippedEntries: Int,
    val aliases: Map<String, Boolean> = emptyMap()
)

/**
 * JSON codec for exporting and importing the user's routes.
 *
 * The format is intentionally small and stable: presets are exported as regular
 * rules, and importing always creates custom rules so preset seeding cannot
 * interfere with restored data.
 */
object RuleBackupCodec {

    const val VERSION = 1

    fun encode(
        rules: List<RuleWithTargets>,
        aliases: Map<String, Boolean> = emptyMap()
    ): String {
        val root = JSONObject()
        root.put("version", VERSION)
        if (aliases.isNotEmpty()) {
            root.put("aliases", JSONObject().apply {
                aliases.forEach { (name, enabled) -> put(name, enabled) }
            })
        }

        val ruleArray = JSONArray()
        rules.forEach { item ->
            val rule = item.rule
            val json = JSONObject()
            json.put("name", rule.name)
            json.put("category", rule.matchCategory)
            json.put("pattern", rule.matchPattern)
            json.put("sourceAction", rule.sourceAction)
            json.put("overrideMime", rule.overrideMimeType)
            json.put("forwardMode", rule.forwardActionMode)
            json.put("autoLaunch", rule.autoLaunch)
            json.put("iconKey", rule.iconKey)
            json.put("enabled", rule.enabled)

            val targetArray = JSONArray()
            item.sortedTargets.forEach { target ->
                targetArray.put(
                    JSONObject().apply {
                        put("packageName", target.packageName)
                        put("activityName", target.activityName)
                        put("overrideMime", target.customOverrideMime)
                        put("forwardMode", target.customForwardMode)
                        put("isDefault", target.isDefault)
                        put("sortOrder", target.sortOrder)
                    }
                )
            }
            json.put("targets", targetArray)
            ruleArray.put(json)
        }
        root.put("rules", ruleArray)
        return root.toString(2)
    }

    /**
     * Returns the decoded rules, or null when the payload is not a supported
     * backup document. Individual malformed entries are skipped so one bad row
     * cannot block the whole import.
     */
    fun decode(json: String): List<BackupRule>? = decodeWithReport(json)?.rules

    /**
     * Same as [decode], but also reports how many entries were dropped because
     * they were not JSON objects or missed the required name/pattern fields.
     */
    fun decodeWithReport(json: String): BackupDecodeResult? {
        val root = try {
            JSONObject(json)
        } catch (_: JSONException) {
            return null
        }
        val version = root.optInt("version", VERSION)
        if (version < 1 || version > VERSION) return null
        val ruleArray = root.optJSONArray("rules") ?: return null

        val result = mutableListOf<BackupRule>()
        var skippedEntries = 0
        for (index in 0 until ruleArray.length()) {
            val entry = ruleArray.optJSONObject(index)
            if (entry == null) {
                skippedEntries++
                continue
            }
            val name = entry.optString("name").trim()
            val pattern = entry.optString("pattern").trim()
            if (name.isEmpty() || pattern.isEmpty()) {
                skippedEntries++
                continue
            }

            val targets = mutableListOf<BackupTarget>()
            val targetArray = entry.optJSONArray("targets")
            if (targetArray != null) {
                for (targetIndex in 0 until targetArray.length()) {
                    val target = targetArray.optJSONObject(targetIndex) ?: continue
                    val packageName = target.optString("packageName").trim()
                    if (packageName.isEmpty()) continue
                    targets += BackupTarget(
                        packageName = packageName,
                        activityName = target.optString("activityName"),
                        customOverrideMime = target.optString("overrideMime"),
                        customForwardMode = target.optString("forwardMode"),
                        isDefault = target.optBoolean("isDefault", false),
                        sortOrder = target.optInt("sortOrder", 0)
                    )
                }
            }

            // The chooser assumes a single default target per rule.
            val firstDefault = targets.indexOfFirst { it.isDefault }
            val normalizedTargets = targets.mapIndexed { targetIndex, target ->
                if (target.isDefault && targetIndex != firstDefault) {
                    target.copy(isDefault = false)
                } else {
                    target
                }
            }

            result += BackupRule(
                name = name,
                category = MatchCategory.entries.firstOrNull { it.name == entry.optString("category") }
                    ?.name ?: MatchCategory.MIME_TYPE.name,
                pattern = pattern,
                sourceAction = entry.optString("sourceAction").ifBlank { "ANY" },
                overrideMime = entry.optString("overrideMime"),
                forwardMode = ForwardActionMode.entries.firstOrNull {
                    it.name == entry.optString("forwardMode")
                }?.name ?: ForwardActionMode.KEEP_ORIGINAL.name,
                autoLaunch = entry.optBoolean("autoLaunch", false),
                iconKey = entry.optString("iconKey").ifBlank { "file" },
                enabled = entry.optBoolean("enabled", true),
                targets = normalizedTargets
            )
        }
        val aliases = mutableMapOf<String, Boolean>()
        root.optJSONObject("aliases")?.let { aliasObject ->
            val keys = aliasObject.keys()
            while (keys.hasNext()) {
                val name = keys.next()
                val value = aliasObject.opt(name)
                if (value is Boolean) {
                    aliases[name] = value
                }
            }
        }

        return BackupDecodeResult(result, skippedEntries, aliases)
    }
}
