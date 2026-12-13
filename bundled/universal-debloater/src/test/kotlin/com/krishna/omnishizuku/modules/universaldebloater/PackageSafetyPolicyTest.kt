// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.universaldebloater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageSafetyPolicyTest {
    @Test fun rejectsMalformedPackageNames() {
        assertFalse(PackageSafetyPolicy.isValidPackageName("com"))
        assertFalse(PackageSafetyPolicy.isValidPackageName("com.example;pm disable"))
        assertFalse(PackageSafetyPolicy.isValidPackageName("com.example/path"))
        assertFalse(PackageSafetyPolicy.canChangeState(app("bad-name", false)))
    }

    @Test fun protectsCoreAndroidPackagesAndProviderNamespaces() {
        listOf("android", "com.android.systemui", "com.android.settings",
            "com.android.providers.contacts", "com.android.providers.telephony",
            "com.android.permissioncontroller").forEach {
            assertTrue("$it must be protected", PackageSafetyPolicy.isProtectedPackage(it))
        }
    }

    @Test fun allowsNormalUserAppsAndFlagsSystemAppsForReview() {
        assertEquals(PackageRisk.USER_APP, PackageSafetyPolicy.classify(app("org.example.game", false)))
        assertEquals(PackageRisk.SYSTEM_REVIEW, PackageSafetyPolicy.classify(app("org.example.oem", true)))
        assertTrue(PackageSafetyPolicy.canChangeState(app("org.example.game", false)))
        assertFalse(PackageSafetyPolicy.canChangeState(app("org.example.oem", true)))
        assertTrue(PackageSafetyPolicy.canChangeState(app("org.example.oem", true), true))
    }

    @Test fun gatewayFailsClosedWithoutShizukuAccess() {
        val backend = FakeBackend(access = DebloaterAccessState.PermissionRequired)
        val gateway = GuardedDebloaterGateway(backend)
        assertEquals(DebloaterAccessState.PermissionRequired, gateway.accessState())
        assertTrue(runCatching { gateway.getInstalledApps() }.isFailure)
        assertTrue(gateway.setPackageEnabled("org.example.app", false, true) is DebloaterResult.Failure)
        assertEquals(0, backend.mutations)
    }

    @Test fun gatewayFailsClosedWhenAccessCheckThrows() {
        val backend = FakeBackend(throwsOnAccess = true)
        val gateway = GuardedDebloaterGateway(backend)
        assertEquals(DebloaterAccessState.ServiceUnavailable, gateway.accessState())
        assertTrue(gateway.setPackageEnabled("org.example.app", false, true) is DebloaterResult.Failure)
        assertEquals(0, backend.mutations)
    }

    @Test fun gatewayRequiresExplicitUserConfirmation() {
        val backend = FakeBackend()
        assertTrue(GuardedDebloaterGateway(backend)
            .setPackageEnabled("org.example.app", false, false) is DebloaterResult.Failure)
        assertEquals(0, backend.mutations)
    }

    @Test fun gatewayRevalidatesPackageAndCurrentStateBeforeMutation() {
        val backend = FakeBackend()
        val gateway = GuardedDebloaterGateway(backend)
        assertTrue(gateway.setPackageEnabled("org.example.missing", false, true) is DebloaterResult.Failure)
        assertTrue(gateway.setPackageEnabled("org.example.app", true, true) is DebloaterResult.Failure)
        assertEquals(0, backend.mutations)
    }

    @Test fun duplicateInventoryEntryIsRejectedAsAmbiguous() {
        val duplicate = app("org.example.app", false)
        val backend = FakeBackend(apps = listOf(duplicate, duplicate.copy(label = "Duplicate")))
        val result = GuardedDebloaterGateway(backend).setPackageEnabled("org.example.app", false, true)
        assertTrue(result is DebloaterResult.Failure)
        assertEquals(0, backend.mutations)
    }

    @Test fun revokedAuthorizationBetweenInventoryAndMutationBlocksChange() {
        val backend = FakeBackend(accessSequence = listOf(
            DebloaterAccessState.Ready, DebloaterAccessState.PermissionRequired
        ))
        val result = GuardedDebloaterGateway(backend)
            .setPackageEnabled("org.example.app", false, true)
        assertTrue(result is DebloaterResult.Failure)
        assertEquals(0, backend.mutations)
    }

    @Test fun gatewayBlocksProtectedPackagesEvenWhenBackendListsThem() {
        val backend = FakeBackend(apps = listOf(app("com.android.systemui", true)))
        assertTrue(GuardedDebloaterGateway(backend)
            .setPackageEnabled("com.android.systemui", false, true) is DebloaterResult.Failure)
        assertEquals(0, backend.mutations)
    }

    @Test fun gatewayPassesOnlyValidatedTypedOperationToBackend() {
        val backend = FakeBackend()
        assertEquals(DebloaterResult.Success, GuardedDebloaterGateway(backend)
            .setPackageEnabled("org.example.app", false, true))
        assertEquals(1, backend.mutations)
        assertEquals("org.example.app" to false, backend.lastMutation)
    }

    private fun app(packageName: String, system: Boolean) = DebloaterAppInfo(
        packageName = packageName, label = packageName, isSystemApp = system, isEnabled = true
    )

    private class FakeBackend(
        private val access: DebloaterAccessState = DebloaterAccessState.Ready,
        var apps: List<DebloaterAppInfo> = listOf(DebloaterAppInfo("org.example.app", "Example", false, true)),
        private val throwsOnAccess: Boolean = false,
        private val accessSequence: List<DebloaterAccessState> = emptyList()
    ) : DebloaterBackend {
        var mutations = 0
        var lastMutation: Pair<String, Boolean>? = null
        private var accessCalls = 0
        override fun accessState(): DebloaterAccessState {
            if (throwsOnAccess) error("service binder unavailable")
            val result = accessSequence.getOrNull(accessCalls) ?: access
            accessCalls++
            return result
        }
        override fun getInstalledApps() = apps
        override fun setPackageEnabled(packageName: String, enabled: Boolean): DebloaterResult {
            mutations++
            lastMutation = packageName to enabled
            return DebloaterResult.Success
        }
    }
}
