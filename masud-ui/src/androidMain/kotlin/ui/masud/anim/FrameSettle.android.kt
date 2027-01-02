// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.anim

import ui.masud.utils.HostView

@Suppress("DEPRECATION")
internal actual fun HostView.refreshRateHz(): Float? = nativeView.display?.refreshRate
