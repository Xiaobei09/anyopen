package com.rt334.anyopen.engine

/**
 * Pure policy deciding whether the router may auto-launch the matched rule's default
 * target instead of showing the chooser.
 *
 * [allowAutoLaunch] is false when this Activity instance was restored after a
 * configuration change or process death. The system replays the original Intent in
 * that case, and the previous instance may already have dispatched it; auto-launching
 * again would open the target app twice. A genuinely new request delivered through
 * `onNewIntent` resets the flag to true.
 */
object AutoLaunchPolicy {

    /**
     * True when auto-launch is enabled but the rule has no bound app. The setting
     * stays saved and starts working once a target is added, so the UI explains the
     * pending state instead of silently ignoring the toggle.
     */
    fun isWaitingForTarget(autoLaunch: Boolean, targetCount: Int): Boolean =
        autoLaunch && targetCount <= 0

    fun shouldAutoLaunch(
        allowAutoLaunch: Boolean,
        bypassAutoLaunch: Boolean,
        ruleAutoLaunch: Boolean,
        hasTargets: Boolean
    ): Boolean = allowAutoLaunch && !bypassAutoLaunch && ruleAutoLaunch && hasTargets
}
