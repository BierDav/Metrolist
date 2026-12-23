package com.metrolist.shared.ui.utils

import com.metrolist.shared.utils.getAppArchitecture

internal actual suspend fun diagnosticDeviceInfo(): DiagnosticDeviceInfo =
    DiagnosticDeviceInfo(
        platform = ".NET",
        version = System.Environment.Version.ToString(),
        device = getAppArchitecture(),
        crashes = null,
    )
