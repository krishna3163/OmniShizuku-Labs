// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.app.Activity
import android.content.Intent
import android.os.Build

sealed interface SplitLaunchResult {
    data object LaunchRequested : SplitLaunchResult
    data object UnsupportedByPlatform : SplitLaunchResult
    data class Failed(val reason: String) : SplitLaunchResult
}

/**
 * Requests an adjacent-task launch using Android's public multi-window intent flag.
 * Android/OEM policy chooses the actual window arrangement; this API cannot force a split ratio.
 */
class AndroidSplitScreenGateway(private val activity: Activity) {
    fun launch(plan: SplitScreenPlan): SplitLaunchResult {
        MultitaskingPolicy.validate(plan)?.let { return SplitLaunchResult.Failed(it) }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return SplitLaunchResult.UnsupportedByPlatform
        }
        return try {
            val primary = activity.packageManager.getLaunchIntentForPackage(plan.primaryPackage)
                ?: return SplitLaunchResult.Failed("Primary app has no launchable activity.")
            val secondary = activity.packageManager.getLaunchIntentForPackage(plan.secondaryPackage)
                ?: return SplitLaunchResult.Failed("Secondary app has no launchable activity.")

            primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            secondary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            activity.startActivities(arrayOf(primary, secondary))
            SplitLaunchResult.LaunchRequested
        } catch (error: SecurityException) {
            SplitLaunchResult.Failed("Android denied the adjacent-task launch.")
        } catch (error: Throwable) {
            SplitLaunchResult.Failed(error.message ?: "Unable to request split-screen launch.")
        }
    }
}
