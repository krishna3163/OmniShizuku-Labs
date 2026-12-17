// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.presets

import com.krishna.omnishizuku.modules.ghostnetwork.core.AllowedOperationType
import com.krishna.omnishizuku.modules.ghostnetwork.core.OemFamily
import com.krishna.omnishizuku.modules.ghostnetwork.core.OperationRisk
import com.krishna.omnishizuku.modules.ghostnetwork.core.TypedOperation

data class NetworkPreset(
    val id: String,
    val name: String,
    val description: String,
    val supportedOems: Set<OemFamily>,
    val minApiLevel: Int,
    val maxApiLevel: Int,
    val requiredCapabilities: List<String>,
    val requiredPermissions: List<String>,
    val applyOperations: List<TypedOperation>,
    val restoreOperations: List<TypedOperation>,
    val risk: OperationRisk,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val isBuiltIn: Boolean = false
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MAX_IMPORT_BYTES = 16_384
    }
}

sealed class PresetImportResult {
    data class Success(val preset: NetworkPreset) : PresetImportResult()
    data class Rejected(val reason: String) : PresetImportResult()
}

class NetworkPresetCatalog {

    private val customPresets = linkedMapOf<String, NetworkPreset>()

    private val builtInPresets: List<NetworkPreset> = listOf(
        preset(
            id = "universal-android",
            name = "Universal Android",
            description = "Conservative baseline profile using allowlisted telephony state policies while prioritizing mobile data continuity.",
            oems = OemFamily.entries.toSet(),
            minApi = 31,
            maxApi = 36,
            risk = OperationRisk.MEDIUM,
            applyValue = "data_preferred_voice_paused"
        ),
        preset(
            id = "stock-pixel",
            name = "Stock Android / Pixel",
            description = "Tuned for Google Pixel and near-AOSP telephony stacks with IMS inspection before applying voice suppression.",
            oems = setOf(OemFamily.PIXEL_AOSP, OemFamily.OTHER_AOSP),
            minApi = 31,
            maxApi = 36,
            risk = OperationRisk.MEDIUM,
            applyValue = "pixel_ims_data_only"
        ),
        preset(
            id = "samsung-one-ui",
            name = "Samsung One UI",
            description = "Conservative One UI profile that avoids unsupported CSC-specific IMS toggles.",
            oems = setOf(OemFamily.SAMSUNG_ONE_UI),
            minApi = 31,
            maxApi = 36,
            risk = OperationRisk.MEDIUM,
            applyValue = "oneui_call_policy_guarded"
        ),
        preset(
            id = "xiaomi-hyperos",
            name = "Xiaomi HyperOS / MIUI",
            description = "Profile accounting for MIUI/HyperOS radio policy resets across reboots.",
            oems = setOf(OemFamily.XIAOMI_HYPER_OS),
            minApi = 31,
            maxApi = 36,
            risk = OperationRisk.MEDIUM,
            applyValue = "hyperos_data_keep_alive"
        ),
        preset(
            id = "oneplus-oxygenos",
            name = "OnePlus OxygenOS",
            description = "Dual-SIM aware OxygenOS profile with mandatory VoLTE verification step.",
            oems = setOf(OemFamily.ONEPLUS_OXYGEN_OS),
            minApi = 31,
            maxApi = 36,
            risk = OperationRisk.MEDIUM,
            applyValue = "oxygen_dual_sim_guarded"
        ),
        preset(
            id = "vivo-iqoo",
            name = "vivo / iQOO",
            description = "Guarded profile for FuntouchOS and OriginOS builds with strict fallback to read-only inspection.",
            oems = setOf(OemFamily.VIVO_IQOO),
            minApi = 31,
            maxApi = 36,
            risk = OperationRisk.HIGH,
            applyValue = "vivo_guarded_policy"
        ),
        preset(
            id = "legacy-android",
            name = "Legacy Android (8-11)",
            description = "Inspection-focused profile for Android 8-11 devices lacking modern telephony shell capabilities.",
            oems = setOf(OemFamily.LEGACY_ANDROID),
            minApi = 26,
            maxApi = 30,
            risk = OperationRisk.LOW,
            applyValue = "inspect_only"
        )
    )

    fun listAll(): List<NetworkPreset> = builtInPresets + customPresets.values.toList()

    fun findById(id: String): NetworkPreset? = listAll().firstOrNull { it.id == id }

    fun compatibleFor(oemFamily: OemFamily, apiLevel: Int): List<NetworkPreset> =
        listAll().filter { oemFamily in it.supportedOems && apiLevel in it.minApiLevel..it.maxApiLevel }

    fun saveCustomPreset(preset: NetworkPreset): PresetImportResult {
        val validationError = validatePreset(preset)
        if (validationError != null) return PresetImportResult.Rejected(validationError)
        if (builtInPresets.any { it.id == preset.id }) {
            return PresetImportResult.Rejected("Cannot overwrite built-in preset '${preset.id}'.")
        }
        val stored = preset.copy(isBuiltIn = false)
        customPresets[stored.id] = stored
        return PresetImportResult.Success(stored)
    }

    fun deleteCustomPreset(id: String): Boolean = customPresets.remove(id) != null

    fun duplicatePreset(sourceId: String, newId: String, newName: String): PresetImportResult {
        val source = findById(sourceId)
            ?: return PresetImportResult.Rejected("Source preset '$sourceId' not found.")
        return saveCustomPreset(
            source.copy(
                id = newId.trim(),
                name = newName.trim(),
                isBuiltIn = false
            )
        )
    }

    fun previewChanges(preset: NetworkPreset): List<String> =
        preset.applyOperations.map { op ->
            val slotText = op.targetSlotIndex?.let { "SIM ${it + 1}" } ?: "default SIM"
            "${op.type.name} -> ${op.targetValue} ($slotText)"
        }

    fun exportToJson(preset: NetworkPreset): String {
        val oems = preset.supportedOems.joinToString(",") { "\"${escapeJson(it.name)}\"" }
        val ops = preset.applyOperations.joinToString(",") { op ->
            "{\"id\":\"${escapeJson(op.id)}\",\"type\":\"${escapeJson(op.type.name)}\",\"value\":\"${escapeJson(op.targetValue)}\",\"mandatory\":${op.mandatory}}"
        }
        return buildString {
            append('{')
            append("\"schemaVersion\":").append(preset.schemaVersion).append(',')
            append("\"id\":\"").append(escapeJson(preset.id)).append("\",")
            append("\"name\":\"").append(escapeJson(preset.name)).append("\",")
            append("\"description\":\"").append(escapeJson(preset.description)).append("\",")
            append("\"risk\":\"").append(escapeJson(preset.risk.name)).append("\",")
            append("\"minApiLevel\":").append(preset.minApiLevel).append(',')
            append("\"maxApiLevel\":").append(preset.maxApiLevel).append(',')
            append("\"supportedOems\":[").append(oems).append("],")
            append("\"operations\":[").append(ops).append(']')
            append('}')
        }
    }

    /**
     * Parses untrusted JSON without executing any shell syntax or relying on
     * Android stub org.json classes during JVM unit tests.
     */
    fun importFromJson(rawJson: String): PresetImportResult {
        if (rawJson.toByteArray(Charsets.UTF_8).size > NetworkPreset.MAX_IMPORT_BYTES) {
            return PresetImportResult.Rejected("Preset payload exceeds maximum allowed size (${NetworkPreset.MAX_IMPORT_BYTES} bytes).")
        }
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            return PresetImportResult.Rejected("Malformed JSON object.")
        }
        // Reject raw shell execution keys outright.
        val forbiddenKeys = listOf("\"command\"", "\"shell\"", "\"exec\"", "\"script\"", "\"su \"", "rm -rf", ";", "&&", "|", "`", "$(")
        if (forbiddenKeys.any { trimmed.contains(it, ignoreCase = true) }) {
            return PresetImportResult.Rejected("Imported preset contains forbidden shell or script directives.")
        }

        val schema = extractInt(trimmed, "schemaVersion")
            ?: return PresetImportResult.Rejected("Missing required field: schemaVersion.")
        if (schema != NetworkPreset.CURRENT_SCHEMA_VERSION) {
            return PresetImportResult.Rejected("Unsupported schemaVersion: $schema.")
        }

        val id = extractString(trimmed, "id")
            ?: return PresetImportResult.Rejected("Missing required field: id.")
        val name = extractString(trimmed, "name")
            ?: return PresetImportResult.Rejected("Missing required field: name.")
        val description = extractString(trimmed, "description") ?: ""
        val riskRaw = extractString(trimmed, "risk") ?: OperationRisk.MEDIUM.name
        val risk = OperationRisk.entries.firstOrNull { it.name == riskRaw }
            ?: return PresetImportResult.Rejected("Invalid risk classification: $riskRaw.")
        val minApi = extractInt(trimmed, "minApiLevel") ?: 31
        val maxApi = extractInt(trimmed, "maxApiLevel") ?: 36

        val oemNames = extractStringArray(trimmed, "supportedOems")
        val oems = if (oemNames.isEmpty()) {
            setOf(OemFamily.OTHER_AOSP)
        } else {
            val mapped = oemNames.mapNotNull { n -> OemFamily.entries.firstOrNull { it.name == n } }.toSet()
            if (mapped.isEmpty()) return PresetImportResult.Rejected("No valid OEM families found in supportedOems.")
            mapped
        }

        val ops = parseAllowlistedOperations(trimmed)
            ?: return PresetImportResult.Rejected("One or more operations are invalid or not allowlisted.")

        val candidate = NetworkPreset(
            id = id,
            name = name,
            description = description,
            supportedOems = oems,
            minApiLevel = minApi,
            maxApiLevel = maxApi,
            requiredCapabilities = listOf("telephony_inspection"),
            requiredPermissions = listOf("READ_PHONE_STATE"),
            applyOperations = ops,
            restoreOperations = ops.map { op ->
                op.copy(
                    id = "restore-${op.id}",
                    type = restoreTypeFor(op.type),
                    targetValue = "original"
                )
            },
            risk = risk,
            schemaVersion = schema,
            isBuiltIn = false
        )
        return saveCustomPreset(candidate)
    }

    private fun validatePreset(preset: NetworkPreset): String? {
        if (!Regex("^[a-z0-9][a-z0-9-]{1,47}$").matches(preset.id)) {
            return "Preset id must be lowercase alphanumeric with hyphens (2-48 chars)."
        }
        if (preset.name.isBlank() || preset.name.length > 64) {
            return "Preset name must be 1-64 characters."
        }
        if (preset.schemaVersion != NetworkPreset.CURRENT_SCHEMA_VERSION) {
            return "Unsupported schema version ${preset.schemaVersion}."
        }
        if (preset.minApiLevel < 26 || preset.maxApiLevel > 36 || preset.minApiLevel > preset.maxApiLevel) {
            return "Invalid Android API level range."
        }
        if (preset.applyOperations.isEmpty()) {
            return "Preset must define at least one allowlisted operation."
        }
        if (preset.applyOperations.any { it.touchesEmergencyPath }) {
            return "Presets may never modify emergency calling paths."
        }
        if (preset.risk == OperationRisk.BLOCKED) {
            return "Blocked risk presets cannot be saved."
        }
        return null
    }

    private fun parseAllowlistedOperations(json: String): List<TypedOperation>? {
        val opRegex = Regex("\\{([^{}]*)\\}")
        val arrayStart = json.indexOf("\"operations\"")
        if (arrayStart < 0) return null
        val bracketStart = json.indexOf('[', arrayStart)
        val bracketEnd = json.indexOf(']', bracketStart.coerceAtLeast(0))
        if (bracketStart < 0 || bracketEnd <= bracketStart) return null
        val slice = json.substring(bracketStart + 1, bracketEnd)
        val results = mutableListOf<TypedOperation>()
        for (match in opRegex.findAll(slice)) {
            val obj = match.value
            val opId = extractString(obj, "id") ?: return null
            val typeName = extractString(obj, "type") ?: return null
            val value = extractString(obj, "value") ?: return null
            val type = AllowedOperationType.entries.firstOrNull { it.name == typeName } ?: return null
            if (!Regex("^[A-Za-z0-9_.,:=\\-/]{1,64}$").matches(value)) return null
            val mandatory = extractBoolean(obj, "mandatory") ?: true
            val touchesEmergency = extractBoolean(obj, "touchesEmergencyPath") ?: false
            if (touchesEmergency) return null
            results.add(
                TypedOperation(
                    id = opId,
                    type = type,
                    targetValue = value,
                    mandatory = mandatory,
                    touchesEmergencyPath = false
                )
            )
        }
        return results.takeIf { it.isNotEmpty() }
    }

    private fun restoreTypeFor(type: AllowedOperationType): AllowedOperationType = when (type) {
        AllowedOperationType.SET_PREFERRED_NETWORK_TYPE -> AllowedOperationType.RESTORE_NETWORK_TYPE
        AllowedOperationType.SET_CELLULAR_CALL_POLICY -> AllowedOperationType.RESTORE_CELLULAR_CALL_POLICY
        AllowedOperationType.SET_IMS_VOICE_STATE -> AllowedOperationType.RESTORE_IMS_VOICE_STATE
        AllowedOperationType.SET_MOBILE_DATA_KEEP_ALIVE -> AllowedOperationType.RESTORE_MOBILE_DATA_KEEP_ALIVE
        else -> type
    }

    private fun preset(
        id: String,
        name: String,
        description: String,
        oems: Set<OemFamily>,
        minApi: Int,
        maxApi: Int,
        risk: OperationRisk,
        applyValue: String
    ): NetworkPreset = NetworkPreset(
        id = id,
        name = name,
        description = description,
        supportedOems = oems,
        minApiLevel = minApi,
        maxApiLevel = maxApi,
        requiredCapabilities = listOf("telephony_inspection"),
        requiredPermissions = listOf("READ_PHONE_STATE"),
        applyOperations = listOf(
            TypedOperation(
                id = "$id-query-ims",
                type = AllowedOperationType.QUERY_IMS_CAPABILITY,
                targetValue = "status",
                mandatory = false
            ),
            TypedOperation(
                id = "$id-apply",
                type = if (applyValue == "inspect_only") {
                    AllowedOperationType.QUERY_NETWORK_STATE
                } else {
                    AllowedOperationType.SET_CELLULAR_CALL_POLICY
                },
                targetValue = applyValue,
                mandatory = true
            )
        ),
        restoreOperations = listOf(
            TypedOperation(
                id = "$id-restore",
                type = AllowedOperationType.RESTORE_CELLULAR_CALL_POLICY,
                targetValue = "original",
                mandatory = true
            )
        ),
        risk = risk,
        isBuiltIn = true
    )

    private fun extractString(json: String, key: String): String? {
        val m = Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"").find(json) ?: return null
        return m.groupValues[1]
    }

    private fun extractInt(json: String, key: String): Int? {
        val m = Regex("\"$key\"\\s*:\\s*(-?\\d+)").find(json) ?: return null
        return m.groupValues[1].toIntOrNull()
    }

    private fun extractBoolean(json: String, key: String): Boolean? {
        val m = Regex("\"$key\"\\s*:\\s*(true|false)").find(json) ?: return null
        return m.groupValues[1].toBooleanStrictOrNull()
    }

    private fun extractStringArray(json: String, key: String): List<String> {
        val m = Regex("\"$key\"\\s*:\\s*\\[(.*?)]").find(json) ?: return emptyList()
        return Regex("\"([^\"]+)\"").findAll(m.groupValues[1]).map { it.groupValues[1] }.toList()
    }

    private fun escapeJson(raw: String): String =
        raw.replace("\\", "\\\\").replace("\"", "\\\"")
}
