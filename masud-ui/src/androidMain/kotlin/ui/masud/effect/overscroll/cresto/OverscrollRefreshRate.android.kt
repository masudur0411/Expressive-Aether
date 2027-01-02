// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.effect.overscroll.cresto

import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.currentValueOf

internal actual fun CompositionLocalConsumerModifierNode.overscrollRefreshRate(): Float? =
    currentValueOf(androidx.compose.ui.platform.LocalView).display?.refreshRate
