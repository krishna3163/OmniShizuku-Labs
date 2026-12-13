// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.shizutools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizuToolsPolicyTest {
    @Test fun rejectsOutOfRangeAudioBrightnessAndTimeoutValues() {
        assertTrue(ToolActionPolicy.validate(ToolAction.ApplyAudioProfile(mapOf(AudioStream.MEDIA to 101))) != null)
        assertTrue(ToolActionPolicy.validate(ToolAction.ApplyAudioProfile(emptyMap())) != null)
        assertTrue(ToolActionPolicy.validate(ToolAction.SetDisplayTimeout(1)) != null)
        assertTrue(ToolActionPolicy.validate(ToolAction.SetScreenBrightness(0)) != null)
        assertTrue(ToolActionPolicy.validate(ToolAction.SetScreenBrightness(101)) != null)
    }

    @Test fun appSuspensionRequiresConfirmationButRestoreDoesNot() {
        val backend = FakeBackend()
        val controller = ShizuToolsController(backend)
        val suspend = ToolAction.SetAppSuspended("org.example.app", true)
        assertTrue(controller.execute(suspend) is ToolResult.Rejected)
        assertEquals(0, backend.mutations)
        assertEquals(ToolResult.Success, controller.execute(suspend, confirmedByUser = true))
        assertEquals(ToolResult.Success,
            controller.execute(ToolAction.SetAppSuspended("org.example.app", false)))
        assertEquals(2, backend.mutations)
    }

    @Test fun silentModeRequiresConfirmation() {
        val backend = FakeBackend()
        val controller = ShizuToolsController(backend)
        val action = ToolAction.SetRingerMode(RingerMode.SILENT)
        assertTrue(controller.execute(action) is ToolResult.Rejected)
        assertEquals(0, backend.mutations)
        assertEquals(ToolResult.Success, controller.execute(action, confirmedByUser = true))
    }

    @Test fun nonSilentRingerModesDoNotRequireConfirmation() {
        val backend = FakeBackend()
        assertEquals(ToolResult.Success,
            ShizuToolsController(backend).execute(ToolAction.SetRingerMode(RingerMode.VIBRATE)))
    }

    @Test fun invalidPackageNamesAreRejected() {
        assertTrue(ToolActionPolicy.validate(ToolAction.SetAppSuspended("org.example;pm", true)) != null)
    }

    @Test fun unavailableAccessFailsClosed() {
        val backend = FakeBackend(ToolAccessState.PERMISSION_REQUIRED)
        val result = ShizuToolsController(backend).execute(
            ToolAction.ApplyAudioProfile(mapOf(AudioStream.MEDIA to 50))
        )
        assertTrue(result is ToolResult.Rejected)
        assertEquals(0, backend.mutations)
    }

    @Test fun accessStateExceptionFailsClosed() {
        val backend = FakeBackend(throwsOnAccess = true)
        val result = ShizuToolsController(backend).execute(
            ToolAction.SetRotationLock(true)
        )
        assertTrue(result is ToolResult.Rejected)
        assertEquals(0, backend.mutations)
    }

    @Test fun backendExceptionIsReturnedAsRejectedResult() {
        val backend = FakeBackend(throwsOnExecute = true)
        val result = ShizuToolsController(backend).execute(ToolAction.SetRotationLock(true))
        assertTrue(result is ToolResult.Rejected)
        assertEquals(1, backend.mutations)
    }

    @Test fun catalogIdsAreUniqueAndActionsAreTyped() {
        val ids = ShizuToolsCatalog.builtIns.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ShizuToolsCatalog.builtIns.any { it.id == "screen-brightness" })
        assertTrue(ShizuToolsCatalog.builtIns.any { it.id == "ringer-mode" })
        assertTrue(ShizuToolsCatalog.builtIns.any { it.id == "rotation-lock" })
    }

    private class FakeBackend(
        private val state: ToolAccessState = ToolAccessState.READY,
        private val throwsOnAccess: Boolean = false,
        private val throwsOnExecute: Boolean = false
    ) : ShizuToolsBackend {
        var mutations = 0
        override fun accessState(): ToolAccessState {
            if (throwsOnAccess) error("service binder unavailable")
            return state
        }
        override fun execute(action: ToolAction): ToolResult {
            mutations++
            if (throwsOnExecute) error("backend operation failed")
            return ToolResult.Success
        }
    }
}
