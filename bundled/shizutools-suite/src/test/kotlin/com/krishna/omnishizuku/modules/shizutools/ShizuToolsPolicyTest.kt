// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.shizutools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizuToolsPolicyTest {
    @Test fun rejectsOutOfRangeAudioLevelsAndTimeouts() {
        assertTrue(ToolActionPolicy.validate(ToolAction.ApplyAudioProfile(mapOf(AudioStream.MEDIA to 101))) != null)
        assertTrue(ToolActionPolicy.validate(ToolAction.SetDisplayTimeout(1)) != null)
    }

    @Test fun appSuspensionRequiresConfirmation() {
        val backend = FakeBackend()
        val controller = ShizuToolsController(backend)
        val action = ToolAction.SetAppSuspended("org.example.app", true)
        assertTrue(controller.execute(action) is ToolResult.Rejected)
        assertEquals(0, backend.mutations)
        assertEquals(ToolResult.Success, controller.execute(action, confirmedByUser = true))
        assertEquals(1, backend.mutations)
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

    private class FakeBackend(private val state: ToolAccessState = ToolAccessState.READY) : ShizuToolsBackend {
        var mutations = 0
        override fun accessState() = state
        override fun execute(action: ToolAction): ToolResult { mutations++; return ToolResult.Success }
    }
}
