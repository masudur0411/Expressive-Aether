// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ui.masud.basic.parts.MasudGlyphs
import ui.masud.effect.elastic.masudPressDeform
import ui.masud.effect.glass.LocalMasudGlassShadow
import ui.masud.effect.glass.MasudNoGlassShadow
import ui.masud.effect.mask.masudScrollFadeMask
import ui.masud.effect.overscroll.masudContainedScroll
import ui.masud.effect.overscroll.rememberMasudOverscrollEffect
import ui.masud.list.MasudListCard
import ui.masud.list.MasudListDefaults
import ui.masud.list.MasudListLeadingStyle
import ui.masud.list.MasudListRow
import ui.masud.list.MasudListSection
import ui.masud.list.MasudListSectionFooter
import ui.masud.list.MasudListSectionHeader
import ui.masud.list.masudReorderable
import ui.masud.list.rememberMasudReorderState
import ui.masud.navigation.MasudBackButton
import ui.masud.navigation.MasudNavDefaults
import ui.masud.navigation.MasudNavHost
import ui.masud.navigation.rememberMasudNavigator
import ui.masud.shape.MasudCapsule
import ui.masud.shape.MasudRoundedRectangle
import ui.masud.theme.LocalMasudSheetGlass
import ui.masud.theme.MasudTheme
import ui.masud.theme.emphasized

private const val ShareRouteMain = "main"
private const val ShareRouteEdit = "edit"
private const val ShareTrailingNavId = "share.trailing"
private val ShareFloatInset = 8.dp
private val ShareTopCornerMax = 48.dp

/**
 * 应用自己的分享面板，可以显示常用联系人、分享目标和一列操作，例如「复制链接」「存储到文件」。
 * 只需要交给系统处理时，直接使用系统分享即可。
 *
 * 面板先停在半屏，可以拉到全屏。提供 [onActionsOrderChange] 后，用户可以收藏操作并调整顺序，新顺序需要由调用方保存。
 *
 * @param state 控制面板的开关，用 [rememberMasudSheetState] 创建。
 * @param preview 顶部显示的分享内容。
 * @param contacts 第一排的联系人。为空时不显示。
 * @param targets 第二排的应用或服务。为空时不显示。
 * @param actions 下方的操作列表。
 * @param editActionsLabel 编辑操作按钮的文字。
 * @param onActionsOrderChange 用户修改收藏或顺序后调用，参数是新的列表。传 `null` 时不显示编辑按钮。
 * @param dismissOnSelect 选择联系人、目标或操作后是否关闭面板。
 * @param hideNavigationBar 面板停在半屏时，是否暂时隐藏系统导航栏。
 */
@Composable
public fun MasudShareSheet(
    state: MasudSheetState,
    preview: MasudSharePreview,
    modifier: Modifier = Modifier,
    contacts: ImmutableList<MasudShareContact> = persistentListOf(),
    targets: ImmutableList<MasudShareTarget> = persistentListOf(),
    actions: ImmutableList<MasudShareAction> = persistentListOf(),
    editActionsLabel: String = "编辑操作…",
    onActionsOrderChange: ((updatedActions: List<MasudShareAction>) -> Unit)? = null,
    dismissOnSelect: Boolean = true,
    hideNavigationBar: Boolean = true,
    colors: MasudShareSheetColors = MasudShareSheetDefaults.colors(),
) {
    var session by rememberSaveable { mutableIntStateOf(0) }
    var wasComposed by remember { mutableStateOf(state.composed) }
    if (wasComposed && !state.composed) {
        session++
    }
    wasComposed = state.composed

    var liveActions by remember { mutableStateOf(actions) }
    LaunchedEffect(actions) { liveActions = actions }
    val currentOrderCallback by rememberUpdatedState(onActionsOrderChange)
    val nav = key(session) { rememberMasudNavigator(ShareRouteMain) }

    MasudSheet(
        state = state,
        modifier = modifier,
        color = colors.sheetBackground,
        hideNavigationBar = hideNavigationBar,
        navigator = nav,
    ) {
        val pageBackground = if (LocalMasudSheetGlass.current) Color.Transparent else colors.sheetBackground
        MasudNavHost(
            navigator = nav,
            spec = MasudNavDefaults.spec(pushBackdrop = pageBackground),
        ) { route ->
            if (route == ShareRouteEdit) {
                ShareEditRoute(
                    actions = liveActions,
                    pageBackground = pageBackground,
                    colors = colors,
                    onBack = { nav.pop() },
                    onActionsChange = { updated ->
                        liveActions = updated.toImmutableList()
                        currentOrderCallback?.invoke(updated)
                    },
                )
            } else {
                ShareMainRoute(
                    state = state,
                    preview = preview,
                    contacts = contacts,
                    targets = targets,
                    actions = liveActions,
                    editActionsLabel = editActionsLabel,
                    showEditButton = onActionsOrderChange != null,
                    dismissOnSelect = dismissOnSelect,
                    pageBackground = pageBackground,
                    colors = colors,
                    onOpenEdit = { nav.push(ShareRouteEdit) },
                )
            }
        }
    }
}

@Composable
private fun ShareMainRoute(
    state: MasudSheetState,
    preview: MasudSharePreview,
    contacts: ImmutableList<MasudShareContact>,
    targets: ImmutableList<MasudShareTarget>,
    actions: ImmutableList<MasudShareAction>,
    editActionsLabel: String,
    showEditButton: Boolean,
    dismissOnSelect: Boolean,
    pageBackground: Color,
    colors: MasudShareSheetColors,
    onOpenEdit: () -> Unit,
) {
    val pinnedActions = remember(actions) { actions.filter { it.pinned }.toImmutableList() }
    val unpinnedGroups = remember(actions) {
        actions.filter { !it.pinned }.groupBy { it.group }.values.map { it.toImmutableList() }.toImmutableList()
    }
    val listColors = MasudListDefaults.colors(
        content = colors.title,
        secondary = colors.subtitle,
        accent = colors.accent,
        destructive = colors.destructive,
    )

    MasudSheetScaffold(
        modifier = Modifier.fillMaxSize().background(pageBackground),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        header = { SharePreviewHeader(state = state, preview = preview, colors = colors) },
    ) {
        if (contacts.isNotEmpty()) {
            ShareContactsStrip(contacts = contacts, colors = colors) { contact ->
                contact.onClick()
                if (dismissOnSelect) state.hide()
            }
        }
        if (contacts.isNotEmpty() && targets.isNotEmpty()) {
            Spacer(Modifier.fillMaxWidth().height(0.5.dp).background(colors.divider))
        }
        if (targets.isNotEmpty()) {
            ShareTargetsStrip(targets = targets, colors = colors) { target ->
                target.onClick()
                if (dismissOnSelect) state.hide()
            }
        }
        if (pinnedActions.isNotEmpty()) {
            MasudListSection(colors = listColors) {
                for (i in pinnedActions.indices) {
                    val action = pinnedActions[i]
                    key(action.id) {
                        ShareActionRow(action = action, colors = colors, listColors = listColors) {
                            action.onClick()
                            if (dismissOnSelect) state.hide()
                        }
                    }
                }
            }
        }
        for (g in unpinnedGroups.indices) {
            val groupItems = unpinnedGroups[g]
            MasudListSection(colors = listColors) {
                for (i in groupItems.indices) {
                    val action = groupItems[i]
                    key(action.id) {
                        ShareActionRow(action = action, colors = colors, listColors = listColors) {
                            action.onClick()
                            if (dismissOnSelect) state.hide()
                        }
                    }
                }
            }
        }
        if (showEditButton) {
            Box(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp), contentAlignment = Alignment.CenterStart) {
                MasudButton(onClick = onOpenEdit, style = MasudButtonStyle.Tonal) {
                    Text(editActionsLabel)
                }
            }
        }
    }
}

@Composable
private fun SharePreviewHeader(state: MasudSheetState, preview: MasudSharePreview, colors: MasudShareSheetColors) {
    val corner = LocalMasudSheetCorner.current
    val thumbShape = remember { MasudRoundedRectangle(MasudShareSheetDefaults.PreviewThumbnailCorner) }
    val titleStyle = MasudTheme.textStyles.body.emphasized()
    val subtitleStyle = MasudTheme.textStyles.footnote
    val optionsStyle = MasudTheme.textStyles.footnote.emphasized()
    val dividerColor = colors.divider.copy(alpha = 0.4f)

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val gap = if (MasudSheetDetent.Medium in state.detents) {
                    (ShareFloatInset.toPx() * (1f - state.largeness.coerceIn(0f, 1f))).roundToInt().toFloat()
                } else {
                    0f
                }
                val hPx = 0.5.dp.toPx()
                val left = (gap + 16.dp.toPx()).coerceAtMost(size.width * 0.5f)
                val right = (size.width - left).coerceAtLeast(left)
                drawLine(dividerColor, Offset(left, size.height - hPx * 0.5f), Offset(right, size.height - hPx * 0.5f), hPx)
            },
        content = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val thumb = preview.thumbnail
                if (thumb != null) {
                    Box(
                        Modifier
                            .size(MasudShareSheetDefaults.PreviewThumbnailSize)
                            .background(colors.thumbnailContainer, thumbShape)
                            .clip(thumbShape),
                        contentAlignment = Alignment.Center,
                    ) { thumb() }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(preview.title, style = titleStyle, color = colors.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (preview.subtitle != null) {
                        Text(
                            preview.subtitle,
                            style = subtitleStyle,
                            color = colors.subtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (preview.optionsLabel != null) {
                        val optionsClick = preview.onOptionsClick
                        Box(
                            Modifier
                                .padding(top = 2.dp)
                                .then(
                                    if (optionsClick != null) {
                                        Modifier
                                            .masudPressDeform()
                                            .background(colors.accent.copy(alpha = 0.12f), MasudCapsule)
                                            .clickable(
                                                remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                                onClick = optionsClick,
                                            )
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Text("${preview.optionsLabel} ›", style = optionsStyle, color = colors.accent, maxLines = 1)
                        }
                    }
                }
            }
            Box {
                CompositionLocalProvider(LocalMasudGlassShadow provides MasudNoGlassShadow) {
                    MasudBarIconButton(
                        onClick = { state.hide() },
                        modifier = Modifier.semantics { contentDescription = "关闭分享面板" },
                        navId = ShareTrailingNavId,
                        contentKey = "close",
                    ) { MasudGlyphs.Close(colors.title, size = 14.dp) }
                }
            }
        },
    ) { ms, c ->
        val itemPx = MasudButtonDefaults.BarItemSize.roundToPx()
        val hasFloating = MasudSheetDetent.Medium in state.detents
        val floatGapMax = if (hasFloating) ShareFloatInset.roundToPx() else 0
        val curR = corner?.invoke() ?: 32.dp.toPx()
        val curGap = if (hasFloating) (ShareFloatInset.toPx() * (1f - state.largeness.coerceIn(0f, 1f))).roundToInt() else 0
        val stableR = (curR + curGap).coerceAtMost(ShareTopCornerMax.toPx())
        val lockedTop = (stableR - itemPx / 2f).roundToInt().coerceAtLeast(12.dp.roundToPx())
        val sideGuard = maxOf(lockedTop, floatGapMax + 12.dp.roundToPx())
        val bottomPad = 10.dp.roundToPx()

        val loose = c.copy(minWidth = 0, minHeight = 0)
        val closeBtn = ms[1].measure(loose)
        val infoMaxW = (c.maxWidth - sideGuard * 2 - closeBtn.width - 12.dp.roundToPx()).coerceAtLeast(0)
        val info = ms[0].measure(loose.copy(minWidth = infoMaxW, maxWidth = infoMaxW))
        val rowH = maxOf(itemPx, info.height, closeBtn.height)

        layout(c.maxWidth, lockedTop + rowH + bottomPad) {
            val gap = if (hasFloating) (ShareFloatInset.toPx() * (1f - state.largeness.coerceIn(0f, 1f))).roundToInt() else 0
            val r = corner?.invoke() ?: 32.dp.toPx()
            val curInset = (r - itemPx / 2f).roundToInt().coerceAtLeast(12.dp.roundToPx())
            val sideX = gap + curInset
            val topY = curInset.coerceAtMost(lockedTop)
            info.placeRelative(sideX, topY + (rowH - info.height) / 2)
            closeBtn.placeRelative(c.maxWidth - sideX - closeBtn.width, topY)
        }
    }
}

@Composable
private fun ShareContactsStrip(
    contacts: ImmutableList<MasudShareContact>,
    colors: MasudShareSheetColors,
    onSelect: (MasudShareContact) -> Unit,
) {
    val rowState = rememberLazyListState()
    val overscroll = rememberMasudOverscrollEffect()
    val nameStyle = MasudTheme.textStyles.bodySmall.copy(textAlign = TextAlign.Center)
    val channelStyle = MasudTheme.textStyles.labelSmall.copy(textAlign = TextAlign.Center)

    LazyRow(
        state = rowState,
        overscrollEffect = overscroll,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .masudScrollFadeMask(rowState, extent = 16.dp, vertical = false)
            .masudContainedScroll(overscroll),
    ) {
        items(contacts, key = { it.id }) { contact ->
            Column(
                modifier = Modifier
                    .width(MasudShareSheetDefaults.ContactCellWidth)
                    .masudPressDeform()
                    .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { onSelect(contact) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(MasudShareSheetDefaults.ContactAvatarSize)) {
                    Box(Modifier.matchParentSize().clip(CircleShape), contentAlignment = Alignment.Center) { contact.avatar() }
                    val badge = contact.badge
                    if (badge != null) {
                        Box(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(MasudShareSheetDefaults.ContactBadgeSize)
                                .background(colors.targetContainer, CircleShape)
                                .padding(1.5.dp)
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { badge() }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    contact.name,
                    style = nameStyle,
                    color = colors.title,
                    maxLines = if (contact.channelLabel != null) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (contact.channelLabel != null) {
                    Text(
                        contact.channelLabel,
                        style = channelStyle,
                        color = colors.subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareEditRoute(
    actions: ImmutableList<MasudShareAction>,
    pageBackground: Color,
    colors: MasudShareSheetColors,
    onBack: () -> Unit,
    onActionsChange: (List<MasudShareAction>) -> Unit,
) {
    val pinned = remember(actions) { actions.filter { it.pinned }.toImmutableList() }
    val unpinned = remember(actions) { actions.filter { !it.pinned }.toImmutableList() }
    val listColors = MasudListDefaults.colors(
        content = colors.title,
        secondary = colors.subtitle,
        accent = colors.accent,
        destructive = colors.destructive,
    )
    val currentPinned by rememberUpdatedState(pinned)
    val currentUnpinned by rememberUpdatedState(unpinned)
    val currentOnUpdated by rememberUpdatedState(onActionsChange)

    val reorderState = rememberMasudReorderState { from, to ->
        val mutable = currentPinned.toMutableList()
        if (from in mutable.indices && to in mutable.indices && from != to) {
            val moved = mutable.removeAt(from)
            mutable.add(to, moved)
            currentOnUpdated(mutable + currentUnpinned)
        }
    }

    MasudSheetScaffold(
        modifier = Modifier.fillMaxSize().background(pageBackground),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        header = {
            MasudSheetHeader(
                title = "编辑操作",
                navigationIcon = { MasudBackButton(onClick = onBack) },
                actions = { MasudBarButton("完成", onClick = onBack, navId = ShareTrailingNavId) },
            )
        },
    ) {
        Column(Modifier.fillMaxWidth()) {
            MasudListSectionHeader("个人收藏", color = listColors.secondary)
            MasudListCard(colors = listColors, showDividers = !reorderState.isDragging) {
                if (pinned.isEmpty()) {
                    MasudListRow(title = "暂无收藏操作", enabled = false, colors = listColors)
                } else {
                    for (index in pinned.indices) {
                        val action = pinned[index]
                        key(action.id) {
                            MasudListRow(
                                title = action.label,
                                subtitle = action.subtitle,
                                destructive = action.destructive,
                                colors = listColors,
                                leadingStyle = MasudListLeadingStyle.Tile,
                                modifier = Modifier.masudReorderable(reorderState, action.id, index, listColors.container),
                                leading = {
                                    ShareEditCircleGlyph(
                                        plus = false,
                                        containerColor = colors.destructive,
                                        iconColor = MasudTheme.colorScheme.onError,
                                        description = "移除 ${action.label}",
                                        onClick = {
                                            val nextPinned = currentPinned.filter { it.id != action.id }
                                            val nextUnpinned = currentUnpinned + action.copy(pinned = false)
                                            currentOnUpdated(nextPinned + nextUnpinned)
                                        },
                                    )
                                },
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        action.icon?.let { slot ->
                                            val tint = if (action.destructive) colors.destructive else colors.subtitle
                                            Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { slot(tint) }
                                        }
                                        ShareDragHandleGlyph(colors.subtitle.copy(alpha = 0.6f))
                                    }
                                },
                            )
                        }
                    }
                }
            }
            if (pinned.size > 1) {
                MasudListSectionFooter("长按操作行并上下拖动可调整显示顺序。", color = listColors.secondary)
            }
        }

        if (unpinned.isNotEmpty()) {
            MasudListSection(header = "其他操作", colors = listColors) {
                for (i in unpinned.indices) {
                    val action = unpinned[i]
                    key(action.id) {
                        MasudListRow(
                            title = action.label,
                            subtitle = action.subtitle,
                            destructive = action.destructive,
                            colors = listColors,
                            leadingStyle = MasudListLeadingStyle.Tile,
                            leading = {
                                ShareEditCircleGlyph(
                                    plus = true,
                                    containerColor = colors.accent,
                                    iconColor = MasudTheme.colorScheme.onPrimary,
                                    description = "添加 ${action.label}",
                                    onClick = {
                                        val nextPinned = currentPinned + action.copy(pinned = true)
                                        val nextUnpinned = currentUnpinned.filter { it.id != action.id }
                                        currentOnUpdated(nextPinned + nextUnpinned)
                                    },
                                )
                            },
                            trailing = action.icon?.let { slot ->
                                {
                                    val tint = if (action.destructive) colors.destructive else colors.title
                                    Box(Modifier.size(MasudShareSheetDefaults.ActionIconSize), contentAlignment = Alignment.Center) {
                                        slot(tint)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
