package com.metrolist.shared.settings

import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.Settings as MultiplatformSettings

/** In memory, so nothing here can hold somebody's data. */
internal actual fun defaultMultiplatformSettings(): MultiplatformSettings = MapSettings()

internal actual fun defaultMinimizeToTrayOnClose(): Boolean = System.OperatingSystem.IsMacOS()

internal actual fun isDesktopMac(): Boolean = false
