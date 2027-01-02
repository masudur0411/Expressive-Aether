// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.theme

import androidx.compose.runtime.Composable

internal expect val graphicsSupportsShaders: Boolean

internal expect val supportsSoftShadows: Boolean

@Composable
internal expect fun MasudRendererEffect()

@Composable
internal expect fun MasudGraphicsWindowEffect()

@Composable
internal expect fun MasudSystemBarsEffect(dark: Boolean)

@Composable
internal expect fun MasudForceDarkStatusBarsEffect(enabled: Boolean)

@Composable
internal expect fun MasudWideGamutWindowEffect()
