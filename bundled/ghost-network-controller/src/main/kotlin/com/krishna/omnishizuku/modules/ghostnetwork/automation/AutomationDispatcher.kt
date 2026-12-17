// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.automation

enum class AutomationAction {
    TURN_ON,
    TURN_OFF,
    TOGGLE,
    GET_STATUS,
    RESTORE,
    RUN_DIAGNOSTICS
}

data class AutomationRequest(
    val action: AutomationAction,
    val callerPackage: String,
    val nonce: String,
    val timestampEpochMs: Long,
    val minutesExtra: Double? = null,
    val secondsExtra: Double? = null,
    val untilEpochMsExtra: Long? = null
)

data class AutomationValidationResult(
    val accepted: Boolean,
    val resolvedExpiryEpochMs: Long? = null,
    val rejectionReason: String? = null
)

class AutomationDispatcher(
    private val allowedCallers: Set<String> = emptySet(),
    private val replayWindowMs: Long = 120_000L
) {
    private val seenNonces = linkedSetOf<String>()

    var isAutomationEnabled: Boolean = false

    fun validateAndResolveTimer(
        request: AutomationRequest,
        nowEpochMs: Long
    ): AutomationValidationResult {
        if (!isAutomationEnabled) {
            return AutomationValidationResult(false, rejectionReason = "Automation integration is disabled.")
        }
        if (allowedCallers.isNotEmpty() && request.callerPackage !in allowedCallers) {
            return AutomationValidationResult(false, rejectionReason = "Caller '${request.callerPackage}' is not authorized.")
        }
        if (request.nonce.isBlank()) {
            return AutomationValidationResult(false, rejectionReason = "Missing replay-protection nonce.")
        }
        if (request.nonce in seenNonces) {
            return AutomationValidationResult(false, rejectionReason = "Replayed automation request rejected.")
        }
        val skew = kotlin.math.abs(nowEpochMs - request.timestampEpochMs)
        if (skew > replayWindowMs) {
            return AutomationValidationResult(false, rejectionReason = "Request timestamp outside allowed replay window.")
        }

        // Timer precedence: until > seconds > minutes; bounded to [1s, 7 days].
        val resolvedExpiry = resolveExpiry(request, nowEpochMs)
        if (hasAnyTimer(request) && resolvedExpiry == null) {
            return AutomationValidationResult(false, rejectionReason = "Timer must be between 1 second and 7 days from now.")
        }

        seenNonces.add(request.nonce)
        if (seenNonces.size > 512) {
            val first = seenNonces.firstOrNull()
            if (first != null) seenNonces.remove(first)
        }
        return AutomationValidationResult(accepted = true, resolvedExpiryEpochMs = resolvedExpiry)
    }

    private fun hasAnyTimer(r: AutomationRequest): Boolean =
        r.untilEpochMsExtra != null || r.secondsExtra != null || r.minutesExtra != null

    private fun resolveExpiry(r: AutomationRequest, nowEpochMs: Long): Long? {
        val minMs = 1_000L
        val maxMs = 7L * 24L * 60L * 60L * 1_000L
        val candidate = when {
            r.untilEpochMsExtra != null -> {
                if (r.untilEpochMsExtra < 1_000_000_000_000L) r.untilEpochMsExtra * 1_000L else r.untilEpochMsExtra
            }
            r.secondsExtra != null -> nowEpochMs + (r.secondsExtra * 1_000.0).toLong()
            r.minutesExtra != null -> nowEpochMs + (r.minutesExtra * 60_000.0).toLong()
            else -> return null
        }
        val delta = candidate - nowEpochMs
        return if (delta in minMs..maxMs) candidate else null
    }
}
