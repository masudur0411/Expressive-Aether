// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.ui.unit.Dp
import ui.masud.basic.parts.MinTouchTarget

/** 三态勾选圈和 [MasudCheckbox] 共用图形尺寸与 [MasudCheckboxDefaults.colors]。 */
public object MasudTriStateCheckboxDefaults {
    /** 独立操作时预留的最小触控区域。 */
    public val TouchSize: Dp = MinTouchTarget
}
