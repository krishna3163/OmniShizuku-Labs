// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.workprofile

import com.krishna.omnishizuku.modules.ghostnetwork.core.WorkProfileStatus

/**
 * Inspects managed-profile visibility strictly within documented Android API
 * boundaries. Personal profiles must never assume control over work profiles.
 */
object WorkProfileProbe {
    fun evaluate(
        hasManagedProfile: Boolean,
        isProfileOwnerAuthorized: Boolean
    ): WorkProfileStatus {
        return when {
            !hasManagedProfile -> WorkProfileStatus(
                hasManagedProfile = false,
                isControlledViaSupportedApi = false,
                detail = "No Work Profile detected on this device."
            )
            isProfileOwnerAuthorized -> WorkProfileStatus(
                hasManagedProfile = true,
                isControlledViaSupportedApi = true,
                detail = "Work Profile detected. Trigger-only rules are available within authorized API boundaries."
            )
            else -> WorkProfileStatus(
                hasManagedProfile = true,
                isControlledViaSupportedApi = false,
                detail = "Work Profile detected, but cross-profile telephony control is restricted without explicit device/profile owner authorization."
            )
        }
    }
}
