// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist")

package ui.masud.navigation

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/** Enables system predictive-back previews in navigation hosts and sheets; ordinary back remains available. */
public val LocalMasudPredictiveBack: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { true }
