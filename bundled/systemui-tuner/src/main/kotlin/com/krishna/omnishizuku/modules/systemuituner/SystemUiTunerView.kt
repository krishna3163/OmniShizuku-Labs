// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.systemuituner

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Host-embeddable tuner screen. The host injects its authorized gateway.
 * No Shizuku binding, shell execution, permission request or dynamic code
 * loading occurs in this library.
 */
class SystemUiTunerView(
    context: Context,
    private val gateway: SystemUiSettingsGateway,
    private val onMessage: (String) -> Unit = {}
) : ScrollView(context) {
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val page = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(24))
    }
    private val status = TextView(context)
    private val enabledControls = mutableListOf<View>()
    private val hiddenSlots = linkedSetOf<StatusBarSlot>()
    private val unknownSlots = linkedSetOf<String>()
    private var iconBlacklistReadable = false

    init {
        isFillViewport = true
        setBackgroundColor(0xFFF7F7F4.toInt())
        addView(page)
        buildHeader()
        buildStatusBar()
        buildImmersive()
        buildAnimations()
        buildDisclaimer()
        enabledControls.forEach { it.isEnabled = false }
        refresh()
    }

    private fun buildHeader() {
        page.addView(TextView(context).apply {
            text = "SystemUI Tuner"
            textSize = 24f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF171717.toInt())
        }, lp(bottom = 4))
        page.addView(TextView(context).apply {
            text = "Fine-tune supported status-bar indicators and system animations."
            textSize = 14f
            setTextColor(0xFF666660.toInt())
        }, lp(bottom = 12))
        status.text = "Checking Shizuku access…"
        status.textSize = 13f
        status.setTextColor(0xFF55554F.toInt())
        page.addView(status, lp(bottom = 12))
    }

    private fun buildStatusBar() {
        heading("Status bar")
        addToggle("Show clock seconds", SystemUiSetting.CLOCK_SECONDS)
        addToggle("Show battery percentage", SystemUiSetting.BATTERY_PERCENT)
        val panel = card()
        panel.addView(TextView(context).apply {
            text = "Visible icons"
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF242424.toInt())
            textSize = 15f
        }, lp(bottom = 4))
        StatusBarSlot.values().forEach { slot ->
            val check = CheckBox(context).apply {
                text = slot.settingValue.replace('_', ' ').replaceFirstChar { it.uppercase() }
                isEnabled = false
                setTextColor(0xFF292929.toInt())
                setOnCheckedChangeListener { _, checked ->
                    if (isEnabled) confirmIconChange(slot, checked)
                }
            }
            enabledControls += check
            panel.addView(check, lp())
        }
        page.addView(panel, lp(bottom = 10))
    }

    private fun buildImmersive() {
        heading("Immersive mode")
        val panel = card()
        listOf(
            "Standard" to SystemUiSettingValue.ImmersiveMode.Mode.STANDARD,
            "Full screen" to SystemUiSettingValue.ImmersiveMode.Mode.FULL,
            "Hide status bar" to SystemUiSettingValue.ImmersiveMode.Mode.HIDE_STATUS,
            "Hide navigation bar" to SystemUiSettingValue.ImmersiveMode.Mode.HIDE_NAVIGATION
        ).forEach { (label, mode) ->
            val button = action(label) {
                confirm(
                    "Apply $label immersive mode?",
                    SystemUiSetting.IMMERSIVE_POLICY,
                    SystemUiSettingValue.ImmersiveMode(mode)
                )
            }
            enabledControls += button
            panel.addView(button, lp(bottom = 6))
        }
        page.addView(panel, lp(bottom = 10))
    }

    private fun buildAnimations() {
        heading("Animation scales")
        val panel = card()
        listOf(
            "Window animation" to SystemUiSetting.WINDOW_ANIMATION_SCALE,
            "Transition animation" to SystemUiSetting.TRANSITION_ANIMATION_SCALE,
            "Animator duration" to SystemUiSetting.ANIMATOR_DURATION_SCALE
        ).forEach { (label, setting) ->
            panel.addView(TextView(context).apply {
                text = label
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(0xFF242424.toInt())
            }, lp(top = 8, bottom = 4))
            listOf(
                "0× · Off" to Multiplier.ZERO,
                "0.5× · Fast" to Multiplier.HALF,
                "1× · Default" to Multiplier.NORMAL,
                "1.5× · Slow" to Multiplier.ONE_AND_HALF
            ).forEach { (labelValue, multiplier) ->
                val button = action(labelValue) {
                    confirm(
                        "Set $label to ${multiplier.rawValue}×?",
                        setting,
                        SystemUiSettingValue.AnimationScale(multiplier)
                    )
                }
                enabledControls += button
                panel.addView(button, lp(bottom = 4))
            }
        }
        page.addView(panel, lp(bottom = 10))
    }

    private fun buildDisclaimer() {
        page.addView(TextView(context).apply {
            text = "Every write requires confirmation. Settings support varies by Android version and OEM; a successful write does not guarantee SystemUI applies it."
            textSize = 12f
            setTextColor(0xFF666660.toInt())
        }, lp(top = 8))
    }

    private fun addToggle(label: String, setting: SystemUiSetting) {
        val check = CheckBox(context).apply {
            text = label
            isEnabled = false
            setTextColor(0xFF292929.toInt())
            setOnCheckedChangeListener { _, checked ->
                if (isEnabled) confirm("Change $label?", setting, SystemUiSettingValue.Toggle(checked))
            }
        }
        enabledControls += check
        page.addView(card().apply { addView(check) }, lp(bottom = 8))
    }

    private fun confirmIconChange(slot: StatusBarSlot, visible: Boolean) {
        val nextKnown = hiddenSlots.toMutableSet().apply {
            if (visible) remove(slot) else add(slot)
        }
        val action = {
            confirm(
                "${if (visible) "Show" else "Hide"} ${slot.settingValue.replace('_', ' ')}?",
                SystemUiSetting.ICON_BLACKLIST,
                SystemUiSettingValue.HiddenIcons(nextKnown, unknownSlots.toSet())
            )
        }
        if (unknownSlots.isNotEmpty()) {
            AlertDialog.Builder(context)
                .setTitle("Keep OEM icon settings?")
                .setMessage("Existing unsupported entries will be preserved.")
                .setNegativeButton("Cancel") { _, _ -> refresh() }
                .setPositiveButton("Continue") { _, _ -> action() }
                .show()
        } else action()
    }

    private fun confirm(
        prompt: String,
        setting: SystemUiSetting,
        value: SystemUiSettingValue
    ) {
        AlertDialog.Builder(context)
            .setTitle("Confirm system change")
            .setMessage("$prompt\n\nYou can change it again from this screen.")
            .setNegativeButton("Cancel") { _, _ -> refresh() }
            .setPositiveButton("Apply") { _, _ ->
                runOperation("Applying change…") {
                    gateway.write(setting, value)
                }
            }
            .show()
    }

    /** Reload all allow-listed values from the injected host gateway. */
    fun refresh() {
        setStatus("Reading current settings…")
        worker.execute {
            val access = runCatching { gateway.accessState() }
                .getOrElse { SystemUiAccessState.Blocked(FailureReason.PLATFORM_ERROR) }
            if (access !is SystemUiAccessState.Ready) {
                post {
                    enabledControls.forEach { it.isEnabled = false }
                    val message = when (access) {
                        SystemUiAccessState.Unconfigured -> "Host Shizuku gateway is not configured."
                        SystemUiAccessState.Ready -> "Shizuku access ready."
                        is SystemUiAccessState.Blocked -> "Access unavailable: ${access.reason.label()}"
                    }
                    setStatus(message)
                }
                return@execute
            }
            val results = SystemUiSetting.values().associateWith { setting ->
                runCatching { gateway.read(setting) }
                    .getOrElse { SystemUiReadResult.Failure(FailureReason.PLATFORM_ERROR) }
            }
            post {
                var readable = 0
                results.forEach { (setting, result) ->
                    if (result is SystemUiReadResult.Success) {
                        readable++
                        when (setting) {
                            SystemUiSetting.CLOCK_SECONDS ->
                                setToggle("Show clock seconds", result.value == "1")
                            SystemUiSetting.BATTERY_PERCENT ->
                                setToggle("Show battery percentage", result.value == "1")
                            SystemUiSetting.ICON_BLACKLIST -> {
                                iconBlacklistReadable = true
                                hiddenSlots.clear()
                                unknownSlots.clear()
                                result.value.orEmpty().split(',').map(String::trim)
                                    .filter(String::isNotEmpty).forEach { token ->
                                        val known = StatusBarSlot.values().firstOrNull { it.settingValue == token }
                                        if (known != null) hiddenSlots += known
                                        else if (token.matches(Regex("[A-Za-z0-9_]+"))) unknownSlots += token
                                    }
                                updateIconChecks()
                            }
                            else -> Unit
                        }
                    } else if (setting == SystemUiSetting.ICON_BLACKLIST) {
                        iconBlacklistReadable = false
                    }
                }
                enabledControls.forEach { it.isEnabled = true }
                enabledControls.filterIsInstance<CheckBox>().filter {
                    it.text.toString() !in setOf("Show clock seconds", "Show battery percentage")
                }.forEach { it.isEnabled = iconBlacklistReadable }
                val animationSummary = listOf(
                    "window" to results[SystemUiSetting.WINDOW_ANIMATION_SCALE],
                    "transition" to results[SystemUiSetting.TRANSITION_ANIMATION_SCALE],
                    "animator" to results[SystemUiSetting.ANIMATOR_DURATION_SCALE]
                ).joinToString(" · ") { (name, result) ->
                    val current = (result as? SystemUiReadResult.Success)?.value ?: "unavailable"
                    "$name: ${current}×"
                }
                val immersive = (results[SystemUiSetting.IMMERSIVE_POLICY] as? SystemUiReadResult.Success)
                    ?.value?.takeUnless { it.isNullOrBlank() } ?: "standard"
                setStatus(
                    (if (readable == results.size) "Settings loaded." else "Some settings unavailable.") +
                        " Current: $animationSummary · immersive: $immersive"
                )
            }
        }
    }

    private fun setToggle(label: String, checked: Boolean) {
        page.findViews().filterIsInstance<CheckBox>().firstOrNull { it.text == label }?.apply {
            setOnCheckedChangeListener(null)
            isChecked = checked
            setOnCheckedChangeListener { _, value ->
                if (isEnabled) confirm(
                    "Change $label?", 
                    if (label == "Show clock seconds") SystemUiSetting.CLOCK_SECONDS
                    else SystemUiSetting.BATTERY_PERCENT,
                    SystemUiSettingValue.Toggle(value)
                )
            }
        }
    }

    private fun updateIconChecks() {
        page.findViews().filterIsInstance<CheckBox>().forEach { check ->
            val slot = StatusBarSlot.values().firstOrNull {
                it.settingValue.replace('_', ' ').equals(check.text.toString(), ignoreCase = true)
            } ?: return@forEach
            check.setOnCheckedChangeListener(null)
            check.isChecked = slot !in hiddenSlots
            check.setOnCheckedChangeListener { _, visible ->
                if (isEnabled) confirmIconChange(slot, visible)
            }
        }
    }

    private fun runOperation(message: String, operation: () -> SystemUiOperationResult) {
        setStatus(message)
        enabledControls.forEach { it.isEnabled = false }
        worker.execute {
            val result = runCatching(operation)
                .getOrElse { SystemUiOperationResult.Rejected(FailureReason.PLATFORM_ERROR) }
            post {
                when (result) {
                    SystemUiOperationResult.Applied -> {
                        onMessage("SystemUI setting updated")
                        setStatus("Applied. Refreshing current values…")
                        refresh()
                    }
                    is SystemUiOperationResult.Rejected -> {
                        setStatus("Not applied: ${result.reason.label()}")
                        refresh()
                    }
                }
            }
        }
    }

    private fun setStatus(message: String) = post { status.text = message }
    private fun post(block: () -> Unit) {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) block()
        else this@SystemUiTunerView.post(block)
    }

    private fun heading(label: String) {
        page.addView(TextView(context).apply {
            text = label
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF191919.toInt())
        }, lp(top = 10, bottom = 8))
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(10), dp(14), dp(10))
        setBackgroundColor(0xFFFFFFFF.toInt())
        elevation = dp(1).toFloat()
    }

    private fun action(label: String, onClick: () -> Unit) = TextView(context).apply {
        text = label
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(10))
        textSize = 14f
        setTextColor(0xFF292929.toInt())
        setBackgroundColor(0xFFFFF0B3.toInt())
        setOnClickListener { if (isEnabled) onClick() }
    }

    private fun lp(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            setMargins(0, dp(top), 0, dp(bottom))
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    /** Call when the host permanently removes this view. */
    fun dispose() { worker.shutdownNow() }
}

private fun LinearLayout.findViews(): Sequence<View> = sequence {
    for (i in 0 until childCount) {
        val child = getChildAt(i)
        yield(child)
        if (child is LinearLayout) yieldAll(child.findViews())
    }
}

private fun FailureReason.label(): String = when (this) {
    FailureReason.SHIZUKU_UNAVAILABLE -> "Shizuku is not running"
    FailureReason.PERMISSION_DENIED -> "Shizuku permission denied"
    FailureReason.USER_CONSENT_REQUIRED -> "user confirmation required"
    FailureReason.UNSUPPORTED_SETTING -> "setting not supported"
    FailureReason.UNSUPPORTED_DEVICE -> "Android/OEM build not supported"
    FailureReason.INVALID_VALUE -> "invalid value"
    FailureReason.PLATFORM_ERROR -> "system rejected the operation"
}
