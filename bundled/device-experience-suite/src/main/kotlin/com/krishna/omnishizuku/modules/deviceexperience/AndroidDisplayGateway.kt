// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.app.UiModeManager
import android.content.Context
import android.os.Build

sealed interface DisplayApplyResult {
    data class Applied(val appColors: AppColorTokens) : DisplayApplyResult
    data object Unsupported : DisplayApplyResult
    data class Failed(val reason: String) : DisplayApplyResult
}

/** App-scoped display controls. This intentionally never changes global system overlays. */
data class AppColorTokens(
    val accentArgb: Int,
    val backgroundSaturation: Int
)

class AndroidDisplayGateway(context: Context) {
    private val appContext = context.applicationContext
    private val uiMode = appContext.getSystemService(UiModeManager::class.java)

    fun applyDarkMode(rule: PerAppDarkModeRule): DisplayApplyResult {
        DarkModePolicy.validate(rule)?.let { return DisplayApplyResult.Failed(it) }
        if (rule.packageName != appContext.packageName) {
            return DisplayApplyResult.Failed("This adapter can change only the host application's appearance.")
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return DisplayApplyResult.Unsupported
        return try {
            if (rule.scheduleStartMinute != null) {
                PerAppDarkModeScheduler(appContext).save(rule).getOrThrow()
            } else {
                uiMode.setApplicationNightMode(
                    if (rule.enabled) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
                )
            }
            DisplayApplyResult.Applied(AppColorTokens(0xFF6750A4.toInt(), 100))
        } catch (error: Throwable) {
            DisplayApplyResult.Failed(error.message ?: "Unable to apply host app night mode.")
        }
    }

    /** Returns validated app-theme tokens; the host UI consumes them in its Material theme. */
    fun resolveMaterialColors(profile: MaterialColorProfile): Result<AppColorTokens> {
        DisplayPolicy.validate(profile)?.let { return Result.failure(IllegalArgumentException(it)) }
        return runCatching {
            AppColorTokens(
                android.graphics.Color.parseColor(profile.accentHex),
                profile.backgroundSaturation
            )
        }
    }
}
