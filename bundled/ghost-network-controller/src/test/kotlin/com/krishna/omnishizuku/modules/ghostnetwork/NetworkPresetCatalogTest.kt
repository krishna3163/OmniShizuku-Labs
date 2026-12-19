// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork

import com.krishna.omnishizuku.modules.ghostnetwork.core.OemFamily
import com.krishna.omnishizuku.modules.ghostnetwork.presets.NetworkPreset
import com.krishna.omnishizuku.modules.ghostnetwork.presets.NetworkPresetCatalog
import com.krishna.omnishizuku.modules.ghostnetwork.presets.PresetImportResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkPresetCatalogTest {

    @Test
    fun catalogContainsAllSevenBuiltInProfiles() {
        val catalog = NetworkPresetCatalog()
        assertEquals(7, catalog.listAll().size)
        assertNotNull(catalog.findById("universal-android"))
        assertNotNull(catalog.findById("stock-pixel"))
        assertNotNull(catalog.findById("samsung-one-ui"))
        assertNotNull(catalog.findById("xiaomi-hyperos"))
        assertNotNull(catalog.findById("oneplus-oxygenos"))
        assertNotNull(catalog.findById("vivo-iqoo"))
        assertNotNull(catalog.findById("legacy-android"))
    }

    @Test
    fun duplicateExportAndImportRoundTripSucceeds() {
        val catalog = NetworkPresetCatalog()
        val dup = catalog.duplicatePreset("universal-android", "custom-travel", "Travel Profile")
        assertTrue(dup is PresetImportResult.Success)
        val created = (dup as PresetImportResult.Success).preset

        val json = catalog.exportToJson(created)
        assertTrue(catalog.deleteCustomPreset("custom-travel"))

        val imported = catalog.importFromJson(json)
        assertTrue(imported is PresetImportResult.Success)
        val roundTripped = (imported as PresetImportResult.Success).preset
        assertEquals("custom-travel", roundTripped.id)
        assertEquals("Travel Profile", roundTripped.name)
        assertFalse(roundTripped.isBuiltIn)
    }

    @Test
    fun rejectsMaliciousShellInjectionJson() {
        val catalog = NetworkPresetCatalog()
        val malicious = """
            {
              "schemaVersion": 1,
              "id": "bad-preset",
              "name": "Evil",
              "command": "rm -rf /",
              "operations": [{"id":"op1","type":"SET_CELLULAR_CALL_POLICY","value":"off"}]
            }
        """.trimIndent()
        val result = catalog.importFromJson(malicious)
        assertTrue(result is PresetImportResult.Rejected)
    }

    @Test
    fun rejectsUnknownSchemaVersionAndOversizedPayload() {
        val catalog = NetworkPresetCatalog()
        val badSchema = """
            {"schemaVersion":99,"id":"bad","name":"Bad","operations":[{"id":"o1","type":"QUERY_NETWORK_STATE","value":"ok"}]}
        """.trimIndent()
        assertTrue(catalog.importFromJson(badSchema) is PresetImportResult.Rejected)

        val oversized = "{" + "a".repeat(NetworkPreset.MAX_IMPORT_BYTES + 10) + "}"
        assertTrue(catalog.importFromJson(oversized) is PresetImportResult.Rejected)
    }

    @Test
    fun filtersCompatiblePresetsForSamsungAndLegacyDevices() {
        val catalog = NetworkPresetCatalog()
        val samsung = catalog.compatibleFor(OemFamily.SAMSUNG_ONE_UI, 34)
        assertTrue(samsung.any { it.id == "samsung-one-ui" })
        assertTrue(samsung.any { it.id == "universal-android" })
        assertFalse(samsung.any { it.id == "legacy-android" })

        val legacy = catalog.compatibleFor(OemFamily.LEGACY_ANDROID, 29)
        assertTrue(legacy.any { it.id == "legacy-android" })
    }
}
