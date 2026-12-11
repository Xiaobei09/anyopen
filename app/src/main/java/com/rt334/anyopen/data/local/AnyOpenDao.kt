package com.rt334.anyopen.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity
import com.rt334.anyopen.data.model.RuleWithTargets
import kotlinx.coroutines.flow.Flow

@Dao
interface AnyOpenDao {

    @Transaction
    @Query("SELECT * FROM open_rules ORDER BY isPreset ASC, createdAt DESC")
    fun observeRulesWithTargets(): Flow<List<RuleWithTargets>>

    @Transaction
    @Query("SELECT * FROM open_rules ORDER BY isPreset ASC, createdAt DESC")
    suspend fun getAllRulesWithTargetsOnce(): List<RuleWithTargets>

    @Transaction
    @Query("SELECT * FROM open_rules WHERE id = :ruleId")
    fun observeRuleById(ruleId: Long): Flow<RuleWithTargets?>

    @Transaction
    @Query("SELECT * FROM open_rules WHERE id = :ruleId")
    suspend fun getRuleByIdOnce(ruleId: Long): RuleWithTargets?

    @Query("SELECT COUNT(*) FROM open_rules")
    suspend fun getRuleCount(): Int

    /**
     * Seeds presets only when the table is empty. The count check and the insert run
     * inside one transaction so concurrent first launches insert a single set.
     *
     * An empty table does not prove this is a fresh install: the user may have
     * deleted every rule. Callers must check [PresetSeedStore] before invoking this.
     */
    @Transaction
    suspend fun insertPresetsIfEmpty(presets: List<OpenRuleEntity>): Boolean {
        if (getRuleCount() > 0) return false
        insertRules(presets)
        return true
    }

    /**
     * Re-inserts only the missing presets, matching by name. Existing preset rows
     * keep their targets, overrides and enable state; their createdAt is
     * normalized to the canonical index so restored rows land in their authored
     * position instead of the end of the preset group.
     */
    @Transaction
    suspend fun restoreMissingPresets(presets: List<OpenRuleEntity>): Int {
        val existingByName = getAllRulesWithTargetsOnce()
            .filter { it.rule.isPreset }
            .associateBy { it.rule.name }
        var restored = 0
        presets.forEach { preset ->
            val current = existingByName[preset.name]
            when {
                current == null -> {
                    insertRule(preset)
                    restored++
                }
                current.rule.createdAt != preset.createdAt ->
                    updateRule(current.rule.copy(createdAt = preset.createdAt))
            }
        }
        return restored
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: OpenRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<OpenRuleEntity>)

    @Update
    suspend fun updateRule(rule: OpenRuleEntity)

    @Query("DELETE FROM open_rules WHERE id = :ruleId")
    suspend fun deleteRuleById(ruleId: Long)

    @Query("SELECT * FROM rule_target_apps WHERE ruleId = :ruleId AND packageName = :packageName AND activityName = :activityName LIMIT 1")
    suspend fun findTarget(ruleId: Long, packageName: String, activityName: String): RuleTargetAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTarget(target: RuleTargetAppEntity): Long

    /**
     * Imports one rule with its targets atomically. Target ids are regenerated and
     * sort orders follow the imported list order.
     */
    @Transaction
    suspend fun insertRuleWithTargets(rule: OpenRuleEntity, targets: List<RuleTargetAppEntity>): Long {
        val ruleId = insertRule(rule)
        targets.forEachIndexed { index, target ->
            insertTarget(target.copy(id = 0, ruleId = ruleId, sortOrder = index))
        }
        return ruleId
    }

    @Update
    suspend fun updateTarget(target: RuleTargetAppEntity)

    @Query("DELETE FROM rule_target_apps WHERE id = :targetId")
    suspend fun deleteTargetById(targetId: Long)

    @Query("DELETE FROM rule_target_apps WHERE ruleId = :ruleId AND packageName = :packageName")
    suspend fun deleteTargetsByRuleAndPackage(ruleId: Long, packageName: String)

    @Query("SELECT * FROM rule_target_apps WHERE ruleId = :ruleId")
    suspend fun getTargetsForRule(ruleId: Long): List<RuleTargetAppEntity>

    @Query("SELECT MAX(sortOrder) FROM rule_target_apps WHERE ruleId = :ruleId")
    suspend fun maxTargetSortOrder(ruleId: Long): Int?

    /**
     * Moves a target one slot inside its rule. The default target stays pinned to
     * the top, and sort orders are normalized to the display positions so later
     * inserts and moves keep a stable order.
     */
    @Transaction
    suspend fun moveTargetOrder(ruleId: Long, targetId: Long, offset: Int): Boolean {
        val targets = getTargetsForRule(ruleId).sortedWith(
            compareByDescending<RuleTargetAppEntity> { it.isDefault }
                .thenBy { it.sortOrder }
                .thenBy { it.addedAt }
        )
        val index = targets.indexOfFirst { it.id == targetId }
        if (index < 0) return false
        val destination = index + offset
        if (destination !in targets.indices) return false
        if (targets[destination].isDefault != targets[index].isDefault) return false

        val reordered = targets.toMutableList().apply { add(destination, removeAt(index)) }
        reordered.forEachIndexed { position, target ->
            if (target.sortOrder != position) {
                updateTarget(target.copy(sortOrder = position))
            }
        }
        return true
    }

    @Query("UPDATE rule_target_apps SET isDefault = 0 WHERE ruleId = :ruleId")
    suspend fun clearDefaultForRule(ruleId: Long)

    @Query("UPDATE rule_target_apps SET isDefault = :isDefault WHERE id = :targetId")
    suspend fun setTargetDefault(targetId: Long, isDefault: Boolean)

    /**
     * Clears and re-assigns the default target inside one transaction, so a
     * concurrent reader never observes a rule without a default target.
     */
    @Transaction
    suspend fun moveDefaultTarget(ruleId: Long, targetId: Long, makeDefault: Boolean) {
        clearDefaultForRule(ruleId)
        if (makeDefault) {
            setTargetDefault(targetId, true)
        }
    }

    @Query("SELECT * FROM open_history ORDER BY timestamp DESC LIMIT 100")
    fun observeHistory(): Flow<List<OpenHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: OpenHistoryEntity): Long

    /**
     * Inserts one entry and keeps only the newest [keep] rows. The history table
     * is otherwise unbounded, and every successful open writes a row.
     */
    @Transaction
    suspend fun insertHistoryAndTrim(entry: OpenHistoryEntity, keep: Int) {
        insertHistory(entry)
        trimHistory(keep)
    }

    @Query(
        "DELETE FROM open_history WHERE id NOT IN (" +
            "SELECT id FROM open_history ORDER BY timestamp DESC, id DESC LIMIT :keep)"
    )
    suspend fun trimHistory(keep: Int)

    @Query("DELETE FROM open_history")
    suspend fun clearHistory()

    @Query("DELETE FROM open_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM open_history WHERE id IN (:ids)")
    suspend fun deleteHistoryByIds(ids: List<Long>)
}
