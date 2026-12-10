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

    fun shouldAutoLaunch(
        allowAutoLaunch: Boolean,
        bypassAutoLaunch: Boolean,
        ruleAutoLaunch: Boolean,
        hasTargets: Boolean
    ): Boolean = allowAutoLaunch && !bypassAutoLaunch && ruleAutoLaunch && hasTargets
}
