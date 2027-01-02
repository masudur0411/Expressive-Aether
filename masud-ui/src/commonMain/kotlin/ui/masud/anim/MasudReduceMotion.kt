// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist") // 公开给应用设置「减弱动态效果」

package ui.masud.anim

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.currentValueOf

/**
 * 减弱动态效果：true 时库里的内容变换、流式文字、菜单和弹出框的弹性都直接到位，不飞、不弹、不糊。
 * 默认 null = 跟系统（开发者选项或无障碍里把动画缩放关成 0）。应用自己有「减弱动态效果」开关时在根部提供：
 *
 * ```kotlin
 * CompositionLocalProvider(LocalMasudReduceMotion provides settings.reduceMotion) { … }
 * ```
 */
public val LocalMasudReduceMotion: ProvidableCompositionLocal<Boolean?> = compositionLocalOf { null }

/**
 * 是否应该减弱动态效果。自己写动画时先读取它，为 `true` 时直接跳到最终状态。
 *
 * 优先使用 [LocalMasudReduceMotion] 的值。应用没有设置时，跟随系统的动画开关并随之更新。
 */
@Composable
public fun masudReduceMotion(): Boolean {
    LocalMasudReduceMotion.current?.let { return it }
    return systemMotionDisabled()
}

internal fun CompositionLocalConsumerModifierNode.isReduceMotion(): Boolean =
    if (!node.isAttached) true else currentValueOf(LocalMasudReduceMotion) ?: isNodeMotionDisabled()

@Composable
internal expect fun systemMotionDisabled(): Boolean

internal expect fun CompositionLocalConsumerModifierNode.isNodeMotionDisabled(): Boolean
