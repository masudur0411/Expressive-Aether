// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.runtime.Composable

@Composable
internal actual fun ComposerTextToolbar(modifier: androidx.compose.ui.Modifier, content: @Composable () -> Unit) {
    ProvideMasudTextToolbar(modifier, content = content)
}
