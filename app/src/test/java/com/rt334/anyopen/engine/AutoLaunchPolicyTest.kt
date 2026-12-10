package com.rt334.anyopen.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLaunchPolicyTest {

    /**
     * Fixture for the auto-launch decision. The defaults model a fresh open request
     * whose matched rule enables auto-launch and has at least one target.
     */
    private data class Scenario(
        val allowAutoLaunch: Boolean = true,
        val bypassAutoLaunch: Boolean = false,
        val ruleAutoLaunch: Boolean = true,
        val hasTargets: Boolean = true
    ) {
        fun shouldAutoLaunch(): Boolean = AutoLaunchPolicy.shouldAutoLaunch(
            allowAutoLaunch = allowAutoLaunch,
            bypassAutoLaunch = bypassAutoLaunch,
            ruleAutoLaunch = ruleAutoLaunch,
            hasTargets = hasTargets
        )
    }

    @Test
    fun `fresh request auto launches when all conditions hold`() {
        assertTrue(Scenario().shouldAutoLaunch())
    }

    @Test
    fun `activity recreation never auto launches again`() {
        // Regression for b67851b (introduced by 1be7351): the recreated instance
        // must not replay a dispatch that the previous instance may already have done.
        assertFalse(Scenario(allowAutoLaunch = false).shouldAutoLaunch())
    }

    @Test
    fun `new intent after recreation can auto launch`() {
        // onNewIntent resets the allowance, so a genuinely new request still works.
        assertTrue(Scenario(allowAutoLaunch = true).shouldAutoLaunch())
    }

    @Test
    fun `bypass extra suppresses auto launch`() {
        assertFalse(Scenario(bypassAutoLaunch = true).shouldAutoLaunch())
    }

    @Test
    fun `rule without auto launch flag stays on the chooser`() {
        assertFalse(Scenario(ruleAutoLaunch = false).shouldAutoLaunch())
    }

    @Test
    fun `rule without targets stays on the chooser`() {
        assertFalse(Scenario(hasTargets = false).shouldAutoLaunch())
    }

    @Test
    fun `enabled auto launch without targets waits for one`() {
        assertTrue(AutoLaunchPolicy.isWaitingForTarget(autoLaunch = true, targetCount = 0))
        assertFalse(AutoLaunchPolicy.isWaitingForTarget(autoLaunch = true, targetCount = 2))
    }

    @Test
    fun `disabled auto launch never waits for targets`() {
        assertFalse(AutoLaunchPolicy.isWaitingForTarget(autoLaunch = false, targetCount = 0))
        assertFalse(AutoLaunchPolicy.isWaitingForTarget(autoLaunch = false, targetCount = 3))
    }
}
