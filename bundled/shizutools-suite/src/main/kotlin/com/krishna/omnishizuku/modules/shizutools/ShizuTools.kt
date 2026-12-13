// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.shizutools

object ShizuToolsModule {
    const val ID = "shizutools-suite"
    const val NAME = "ShizuTools Suite"
    const val VERSION = "0.2.0"
    const val MIN_ANDROID_API = 26
}

enum class ToolCategory { AUDIO, APP_CONTROL, DISPLAY, DEVICE }
enum class ToolAccessState { UNCONFIGURED, SERVICE_UNAVAILABLE, PERMISSION_REQUIRED, READY }

data class ToolDescriptor(
    val id: String,
    val title: String,
    val category: ToolCategory,
    val requiresPrivilegedAccess: Boolean,
    val destructive: Boolean
)

object ShizuToolsCatalog {
    val builtIns = listOf(
        ToolDescriptor("audio-profile", "Audio Profiles", ToolCategory.AUDIO, true, false),
        ToolDescriptor("app-suspend", "App Suspend", ToolCategory.APP_CONTROL, true, true),
        ToolDescriptor("display-timeout", "Display Timeout", ToolCategory.DISPLAY, true, false),
        ToolDescriptor("screen-brightness", "Screen Brightness", ToolCategory.DISPLAY, true, false),
        ToolDescriptor("ringer-mode", "Ringer Mode", ToolCategory.DEVICE, true, true),
        ToolDescriptor("rotation-lock", "Rotation Lock", ToolCategory.DISPLAY, true, false)
    )
}

enum class AudioStream { MEDIA, RING, ALARM, NOTIFICATION }
enum class RingerMode { NORMAL, VIBRATE, SILENT }

sealed interface ToolAction {
    data class ApplyAudioProfile(val levels: Map<AudioStream, Int>) : ToolAction
    data class SetAppSuspended(val packageName: String, val suspended: Boolean) : ToolAction
    data class SetDisplayTimeout(val seconds: Int) : ToolAction
    data class SetScreenBrightness(val percent: Int) : ToolAction
    data class SetRingerMode(val mode: RingerMode) : ToolAction
    data class SetRotationLock(val locked: Boolean) : ToolAction
}

sealed interface ToolResult {
    data object Success : ToolResult
    data class Rejected(val reason: String) : ToolResult
}

interface ShizuToolsBackend {
    /** READY must be returned only after checking the live service and authorization state. */
    fun accessState(): ToolAccessState
    /** Implementations must re-check authorization and API/OEM support for each action. */
    fun execute(action: ToolAction): ToolResult
}

object ToolActionPolicy {
    fun validate(action: ToolAction): String? = when (action) {
        is ToolAction.ApplyAudioProfile ->
            if (action.levels.isEmpty() || action.levels.values.any { it !in 0..100 }) {
                "Audio levels must contain values from 0 to 100."
            } else null
        is ToolAction.SetAppSuspended ->
            if (!PackageNames.isValid(action.packageName)) "Invalid package name." else null
        is ToolAction.SetDisplayTimeout ->
            if (action.seconds !in 15..86_400) "Display timeout must be between 15 and 86400 seconds." else null
        is ToolAction.SetScreenBrightness ->
            if (action.percent !in 1..100) "Screen brightness must be between 1 and 100 percent." else null
        is ToolAction.SetRingerMode -> null
        is ToolAction.SetRotationLock -> null
    }

    fun requiresConfirmation(action: ToolAction): Boolean = when (action) {
        is ToolAction.SetAppSuspended -> action.suspended
        is ToolAction.SetRingerMode -> action.mode == RingerMode.SILENT
        else -> false
    }
}

class ShizuToolsController(private val backend: ShizuToolsBackend) {
    fun execute(action: ToolAction, confirmedByUser: Boolean = false): ToolResult {
        ToolActionPolicy.validate(action)?.let { return ToolResult.Rejected(it) }
        if (ToolActionPolicy.requiresConfirmation(action) && !confirmedByUser) {
            return ToolResult.Rejected("Confirmation is required before this action.")
        }
        val access = runCatching { backend.accessState() }
            .getOrElse { return ToolResult.Rejected("Unable to verify Shizuku service authorization.") }
        if (access != ToolAccessState.READY) {
            return ToolResult.Rejected("Shizuku service and permission are required.")
        }
        return runCatching { backend.execute(action) }
            .getOrElse { ToolResult.Rejected(it.message ?: "Tool operation failed.") }
    }
}

private object PackageNames {
    private val pattern = Regex("^[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+$")
    fun isValid(value: String) = value.length in 3..255 && pattern.matches(value)
}
