package com.rt334.anyopen.data.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class MatchCategory(val labelZh: String, val hintZh: String) {
    EXTENSION("文件扩展名", "如 md, txt, log, json（逗号分隔）"),
    MIME_TYPE("MIME 类型", "如 image/*, video/*, application/pdf, */*"),
    URL_SCHEME("网页与协议", "如 http, https, github.com, magnet"),
    SHARE_ACTION("系统分享", "如 text/plain, image/*, */*")
}

enum class ForwardActionMode(val labelZh: String, val shortLabel: String) {
    KEEP_ORIGINAL("保持原始方式", "原方式"),
    FORCE_VIEW("强制查看 (VIEW)", "VIEW"),
    FORCE_SEND("转为分享发送 (SEND)", "SEND"),
    FORCE_EDIT("强制编辑 (EDIT)", "EDIT"),
    LAUNCH_ONLY("仅打开目标应用", "直启")
}

@Entity(tableName = "open_rules")
data class OpenRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val matchCategory: String,
    val matchPattern: String,
    val sourceAction: String = "ANY",
    val overrideMimeType: String = "",
    val forwardActionMode: String = ForwardActionMode.KEEP_ORIGINAL.name,
    val autoLaunch: Boolean = false,
    val iconKey: String = "file",
    val isPreset: Boolean = false,
    @ColumnInfo(defaultValue = "1")
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun categoryEnum(): MatchCategory =
        MatchCategory.entries.firstOrNull { it.name == matchCategory } ?: MatchCategory.MIME_TYPE

    fun forwardModeEnum(): ForwardActionMode =
        ForwardActionMode.entries.firstOrNull { it.name == forwardActionMode }
            ?: ForwardActionMode.KEEP_ORIGINAL
}

@Entity(
    tableName = "rule_target_apps",
    foreignKeys = [
        ForeignKey(
            entity = OpenRuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ruleId"]), Index(value = ["packageName"])]
)
data class RuleTargetAppEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val packageName: String,
    val activityName: String = "",
    val customOverrideMime: String = "",
    val customForwardMode: String = "",
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
) {
    /**
     * Resolves the MIME actually forwarded to this target:
     * - [MIME_KEEP_ORIGINAL] explicitly keeps the incoming type,
     * - empty inherits the parent rule's override,
     * - anything else is a concrete override.
     */
    fun effectiveOverrideMime(ruleOverrideMime: String): String = when (customOverrideMime) {
        MIME_KEEP_ORIGINAL -> ""
        "" -> ruleOverrideMime
        else -> customOverrideMime
    }

    fun effectiveForwardMode(ruleMode: ForwardActionMode): ForwardActionMode =
        ForwardActionMode.entries.firstOrNull { it.name == customForwardMode } ?: ruleMode

    companion object {
        const val MIME_KEEP_ORIGINAL = "__anyopen_keep_original__"
    }
}

data class RuleWithTargets(
    @Embedded val rule: OpenRuleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "ruleId"
    )
    val targets: List<RuleTargetAppEntity>
) {
    val sortedTargets: List<RuleTargetAppEntity>
        get() = targets.sortedWith(
            compareByDescending<RuleTargetAppEntity> { it.isDefault }
                .thenBy { it.sortOrder }
                .thenBy { it.addedAt }
        )
}

@Entity(tableName = "open_history")
data class OpenHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val uriString: String,
    val mimeType: String,
    val sourceAction: String,
    val targetPackageName: String,
    val targetAppName: String,
    val matchedRuleName: String,
    /** Rule id at capture time; 0 for entries written before schema v3. */
    val matchedRuleId: Long = 0,
    val overrideMimeUsed: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
