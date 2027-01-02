// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.effect.overscroll

import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType

internal actual fun isDiscreteWheelScroll(event: PointerEvent): Boolean = event.type == PointerEventType.Scroll

internal actual fun isPanGestureEvent(event: PointerEvent): Boolean = false
