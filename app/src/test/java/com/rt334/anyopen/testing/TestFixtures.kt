package com.rt334.anyopen.testing

import android.content.Intent
import android.net.Uri
import com.rt334.anyopen.data.local.PresetSeedStore
import com.rt334.anyopen.data.model.MatchCategory
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import com.rt334.anyopen.engine.IncomingIntentInfo
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Shared fixtures for the JVM/Robolectric regression tests.
 *
 * Keeping builders here avoids copy-pasted test data and makes the regression
 * suite easier to extend when a fix needs a new scenario.
 */

fun rule(
    id: Long,
    category: MatchCategory,
    pattern: String,
    sourceAction: String = "ANY",
    isPreset: Boolean = false,
    enabled: Boolean = true,
    name: String = "rule-$id",
    targets: List<RuleTargetAppEntity> = emptyList()
) = RuleWithTargets(
    rule = OpenRuleEntity(
        id = id,
        name = name,
        matchCategory = category.name,
        matchPattern = pattern,
        sourceAction = sourceAction,
        isPreset = isPreset,
        enabled = enabled
    ),
    targets = targets
)

fun incoming(
    action: String = Intent.ACTION_VIEW,
    uri: Uri? = Uri.parse("content://docs/notes.md"),
    extension: String = "md",
    mimeType: String = "application/octet-stream",
    scheme: String = "content",
    host: String = "",
    sharedText: String? = null,
    displayName: String = "notes.md",
    sharedSubject: String? = null,
    extraUris: List<Uri> = emptyList()
) = IncomingIntentInfo(
    action = action,
    primaryUri = uri,
    extraUris = extraUris,
    sharedText = sharedText,
    sharedSubject = sharedSubject,
    displayName = displayName,
    extension = extension,
    mimeType = mimeType,
    scheme = scheme,
    host = host
)

/** Thread-safe in-memory [PresetSeedStore] for repository tests. */
class FakePresetSeedStore(initialSeeded: Boolean = false) : PresetSeedStore {

    private val seeded = AtomicBoolean(initialSeeded)

    override fun hasSeededPresets(): Boolean = seeded.get()

    override fun markPresetsSeeded() {
        seeded.set(true)
    }
}

fun testTarget(
    id: Long,
    ruleId: Long = 1,
    packageName: String = "com.rt334.anyopen.target$id",
    activityName: String = "",
    customOverrideMime: String = "",
    customForwardMode: String = "",
    isDefault: Boolean = false,
    sortOrder: Int = 0,
    addedAt: Long = 0
) = RuleTargetAppEntity(
    id = id,
    ruleId = ruleId,
    packageName = packageName,
    activityName = activityName,
    customOverrideMime = customOverrideMime,
    customForwardMode = customForwardMode,
    isDefault = isDefault,
    sortOrder = sortOrder,
    addedAt = addedAt
)
