package com.rt334.anyopen.ui

import com.rt334.anyopen.data.model.RuleTargetAppEntity

/**
 * Builds the confirmation copy shown before removing one target from a rule.
 *
 * Removing a row also discards its per-target MIME override, forward mode and
 * preferred status, so the prompt spells those out while making clear that the
 * rule itself and its remaining targets stay intact.
 */
object TargetRemovalPrompt {

    fun message(label: String, target: RuleTargetAppEntity): String {
        val name = label.ifBlank { target.packageName }
        val customized = target.customOverrideMime.isNotBlank() ||
            target.customForwardMode.isNotBlank()
        return when {
            customized && target.isDefault ->
                "将移除首选应用「$name」及其单独配置的转发参数，规则本身不会删除。"
            customized ->
                "将移除「$name」及其单独配置的转发参数，规则本身不会删除。"
            target.isDefault ->
                "「$name」当前是首选应用，移除后由剩余目标接管，规则本身不会删除。"
            else ->
                "将移除「$name」，规则本身不会删除。"
        }
    }
}
