// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.universaldebloater

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

/** Reusable native package manager screen. Privileged operations remain host-owned. */
class UniversalDebloaterView(
    context: Context,
    private val gateway: DebloaterGateway,
    private val onMessage: (String) -> Unit = {}
) : ScrollView(context) {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(24))
    }
    private val search = EditText(context).apply {
        hint = "Search app or package"
        isSingleLine = true
    }
    private val summary = TextView(context)
    private val results = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var apps = emptyList<DebloaterAppInfo>()
    private var filter = "all"
    private var disposed = false

    init {
        isFillViewport = true
        addView(body)
        body.addView(TextView(context).apply {
            text = "Universal Debloater"
            textSize = 24f
            setTypeface(typeface, Typeface.BOLD)
        })
        body.addView(TextView(context).apply {
            text = "Review each package before changing it. Core Android components are locked."
            textSize = 14f
        })
        body.addView(search)
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = render()
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })

        val filters = LinearLayout(context)
        listOf("All" to "all", "System" to "system", "User" to "user", "Disabled" to "disabled")
            .forEach { (label, value) ->
                filters.addView(Button(context).apply {
                    text = label
                    isAllCaps = false
                    setOnClickListener {
                        filter = value
                        render()
                    }
                }, LinearLayout.LayoutParams(0, dp(44), 1f))
            }
        body.addView(filters)
        body.addView(Button(context).apply {
            text = "Refresh installed apps"
            isAllCaps = false
            setOnClickListener { refresh() }
        })
        body.addView(summary)
        body.addView(results)
        refresh()
    }

    private fun refresh() {
        if (disposed) return
        summary.text = "Checking Shizuku access…"
        worker.execute {
            val access = gateway.accessState()
            if (access != DebloaterAccessState.Ready) {
                main.post {
                    if (disposed) return@post
                    apps = emptyList()
                    results.removeAllViews()
                    summary.text = when (access) {
                        DebloaterAccessState.Unconfigured -> "Host has not configured the package gateway."
                        DebloaterAccessState.ServiceUnavailable -> "Shizuku service is unavailable. Start it in the host app."
                        DebloaterAccessState.PermissionRequired -> "Shizuku permission is required. Grant it in the host app."
                        DebloaterAccessState.Ready -> "Loading installed apps…"
                    }
                }
                return@execute
            }

            val result = runCatching { gateway.getInstalledApps() }
            main.post {
                if (disposed) return@post
                result.onSuccess { list ->
                    apps = list.filter { PackageSafetyPolicy.isValidPackageName(it.packageName) }
                        .distinctBy { it.packageName }
                        .sortedBy { it.label.lowercase() }
                    render()
                }.onFailure {
                    apps = emptyList()
                    results.removeAllViews()
                    summary.text = "Unable to read installed apps."
                    onMessage(it.message ?: "Unable to read installed apps.")
                }
            }
        }
    }

    private fun render() {
        if (disposed) return
        results.removeAllViews()
        val query = search.text?.toString()?.trim()?.lowercase().orEmpty()
        val visible = apps.filter { app ->
            val matchesFilter = when (filter) {
                "system" -> app.isSystemApp
                "user" -> !app.isSystemApp
                "disabled" -> !app.isEnabled
                else -> true
            }
            matchesFilter && (query.isBlank() ||
                app.label.lowercase().contains(query) ||
                app.packageName.lowercase().contains(query))
        }

        summary.text = apps.size.toString() + " apps • " +
            apps.count { !it.isEnabled }.toString() + " disabled • " + visible.size + " shown"
        visible.forEach { app ->
            val risk = PackageSafetyPolicy.classify(app)
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    setColor(0xFFF4F4F0.toInt())
                    cornerRadius = dp(12).toFloat()
                }
            }
            card.addView(TextView(context).apply {
                text = app.label.ifBlank { app.packageName }
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
            })
            card.addView(TextView(context).apply {
                text = app.packageName
                textSize = 12f
            })
            card.addView(TextView(context).apply {
                text = (if (app.isSystemApp) "System" else "User") +
                    " • " + (if (app.isEnabled) "Enabled" else "Disabled") +
                    " • " + when (risk) {
                        PackageRisk.PROTECTED -> "Protected"
                        PackageRisk.SYSTEM_REVIEW -> "Review carefully"
                        PackageRisk.USER_APP -> "Standard"
                    } + (app.versionName?.let { " • v" + it } ?: "")
                textSize = 12f
            })
            card.addView(Button(context).apply {
                isAllCaps = false
                text = when {
                    risk == PackageRisk.PROTECTED -> "Protected"
                    app.isEnabled -> "Disable"
                    else -> "Restore"
                }
                isEnabled = PackageSafetyPolicy.canChangeState(app)
                setOnClickListener { confirm(app, this) }
            })
            results.addView(card, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            })
        }
        if (visible.isEmpty()) {
            results.addView(TextView(context).apply {
                text = if (apps.isEmpty()) "No package inventory available." else "No matching apps."
                textSize = 14f
            })
        }
    }

    private fun confirm(app: DebloaterAppInfo, actionButton: Button) {
        if (!PackageSafetyPolicy.canChangeState(app)) return
        val enable = !app.isEnabled
        val warning = if (app.isSystemApp && !enable) {
            "\n\nWarning: disabling a system app may break device, update, calling, or OEM features."
        } else {
            ""
        }

        AlertDialog.Builder(context)
            .setTitle(if (enable) "Restore app?" else "Disable app?")
            .setMessage(
                "Package: " + app.packageName + "\n\n" +
                    (if (enable) "Enable this app again?" else "Disable for the current Android user?") +
                    warning + "\n\nNo APK or user data will be deleted."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton(if (enable) "Restore" else "Disable") { _, _ ->
                actionButton.isEnabled = false
                actionButton.text = "Working…"
                worker.execute {
                    val outcome = gateway.setPackageEnabled(
                        packageName = app.packageName,
                        enabled = enable,
                        confirmedByUser = true
                    )
                    main.post {
                        if (disposed) return@post
                        when (outcome) {
                            DebloaterResult.Success -> {
                                onMessage("Package state updated.")
                                refresh()
                            }
                            is DebloaterResult.Failure -> {
                                onMessage(outcome.message)
                                actionButton.isEnabled = true
                                actionButton.text = if (enable) "Restore" else "Disable"
                            }
                        }
                    }
                }
            }
            .show()
    }

    fun dispose() {
        disposed = true
        worker.shutdownNow()
        main.removeCallbacksAndMessages(null)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
