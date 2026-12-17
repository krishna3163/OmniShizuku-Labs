// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.execution

import com.krishna.omnishizuku.modules.ghostnetwork.core.AllowedOperationType
import com.krishna.omnishizuku.modules.ghostnetwork.core.CapabilityStatus
import com.krishna.omnishizuku.modules.ghostnetwork.core.CommandLogEntry
import com.krishna.omnishizuku.modules.ghostnetwork.core.ExecutionProvider
import com.krishna.omnishizuku.modules.ghostnetwork.core.OperationExecutionResult
import com.krishna.omnishizuku.modules.ghostnetwork.core.PrivilegedCommandGateway
import com.krishna.omnishizuku.modules.ghostnetwork.core.TypedOperation
import java.util.concurrent.atomic.AtomicBoolean

class AllowlistedCommandEngine(
    private val gateway: PrivilegedCommandGateway,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val defaultTimeoutMs: Long = 10_000L,
    private val onLog: (CommandLogEntry) -> Unit = {}
) {
    private val operationInFlight = AtomicBoolean(false)

    private val allowedValuesPattern = Regex("^[A-Za-z0-9_.,:=\\-/]{1,64}$")

    fun detectCapabilities(): CapabilityStatus = gateway.detectCapabilities()

    fun selectBestProvider(
        capabilities: CapabilityStatus,
        requiresRoot: Boolean
    ): ExecutionProvider {
        if (requiresRoot) {
            return if (capabilities.rootAvailable) ExecutionProvider.ROOT else ExecutionProvider.UNAVAILABLE
        }
        return when {
            capabilities.shizukuRunning && capabilities.shizukuPermissionGranted -> ExecutionProvider.SHIZUKU
            capabilities.rootAvailable -> ExecutionProvider.ROOT
            capabilities.adbLocalAvailable -> ExecutionProvider.ADB_LOCAL
            else -> ExecutionProvider.UNAVAILABLE
        }
    }

    fun isOperationSafe(operation: TypedOperation): Boolean {
        if (operation.touchesEmergencyPath) return false
        if (!allowedValuesPattern.matches(operation.targetValue)) return false
        return operation.type in AllowedOperationType.entries
    }

    fun tryAcquireLock(): Boolean = operationInFlight.compareAndSet(false, true)

    fun releaseLock() {
        operationInFlight.set(false)
    }

    fun executeSingle(
        operation: TypedOperation,
        provider: ExecutionProvider,
        timeoutMs: Long = defaultTimeoutMs
    ): OperationExecutionResult {
        if (!isOperationSafe(operation)) {
            val rejected = OperationExecutionResult(
                operationId = operation.id,
                type = operation.type,
                provider = provider,
                exitCode = 126,
                stdout = "",
                stderr = "Operation rejected by allowlist safety policy",
                durationMs = 0L
            )
            onLog(
                CommandLogEntry(
                    timestampEpochMs = clockMs(),
                    provider = provider,
                    operationName = operation.type.name,
                    exitCode = rejected.exitCode,
                    succeeded = false,
                    summary = "Blocked unsafe operation ${operation.id}",
                    errorDetail = rejected.stderr
                )
            )
            return rejected
        }

        if (provider == ExecutionProvider.UNAVAILABLE) {
            val unavailable = OperationExecutionResult(
                operationId = operation.id,
                type = operation.type,
                provider = provider,
                exitCode = 127,
                stdout = "",
                stderr = "No authorized execution provider available",
                durationMs = 0L
            )
            onLog(
                CommandLogEntry(
                    timestampEpochMs = clockMs(),
                    provider = provider,
                    operationName = operation.type.name,
                    exitCode = unavailable.exitCode,
                    succeeded = false,
                    summary = "Provider unavailable for ${operation.id}",
                    errorDetail = unavailable.stderr
                )
            )
            return unavailable
        }

        val boundedTimeout = timeoutMs.coerceIn(500L, 60_000L)
        val result = gateway.execute(operation, provider, boundedTimeout)
        onLog(
            CommandLogEntry(
                timestampEpochMs = clockMs(),
                provider = provider,
                operationName = operation.type.name,
                exitCode = result.exitCode,
                succeeded = result.succeeded,
                summary = if (result.timedOut) {
                    "Timed out: ${operation.type.name}"
                } else if (result.succeeded) {
                    "Completed: ${operation.type.name}"
                } else {
                    "Failed (${result.exitCode}): ${operation.type.name}"
                },
                errorDetail = result.stderr.takeIf { it.isNotBlank() }
            )
        )
        return result
    }
}
