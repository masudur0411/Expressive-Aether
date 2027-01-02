// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.utils

import androidx.compose.runtime.Composable
import ui.masud.R as AndroidR

@Composable
internal actual fun stringResource(id: MasudString, vararg args: Any): String {
    val resource = when (id) {
        MasudString.Back -> AndroidR.string.masud_back
        MasudString.Search -> AndroidR.string.masud_search
        MasudString.Clear -> AndroidR.string.masud_clear
        MasudString.Cancel -> AndroidR.string.masud_cancel
        MasudString.Done -> AndroidR.string.masud_done
        MasudString.PreviousField -> AndroidR.string.masud_previous_field
        MasudString.NextField -> AndroidR.string.masud_next_field
        MasudString.HidePassword -> AndroidR.string.masud_hide_password
        MasudString.ShowPassword -> AndroidR.string.masud_show_password
        MasudString.RemoveLabel -> AndroidR.string.masud_remove_label
        MasudString.MoreActions -> AndroidR.string.masud_more_actions
        MasudString.DismissTip -> AndroidR.string.masud_dismiss_tip
        MasudString.Index -> AndroidR.string.masud_index
        MasudString.PageOf -> AndroidR.string.masud_page_of
        MasudString.Hours -> AndroidR.string.masud_hours
        MasudString.Minutes -> AndroidR.string.masud_minutes
        MasudString.Seconds -> AndroidR.string.masud_seconds
        MasudString.Color -> AndroidR.string.masud_color
        MasudString.CustomThemeColor -> AndroidR.string.masud_custom_theme_color
        MasudString.CustomColor -> AndroidR.string.masud_custom_color
        MasudString.ThemeColor -> AndroidR.string.masud_theme_color
        MasudString.Close -> AndroidR.string.masud_close
        MasudString.Grid -> AndroidR.string.masud_grid
        MasudString.Spectrum -> AndroidR.string.masud_spectrum
        MasudString.Sliders -> AndroidR.string.masud_sliders
        MasudString.Opacity -> AndroidR.string.masud_opacity
        MasudString.Hue -> AndroidR.string.masud_hue
        MasudString.Saturation -> AndroidR.string.masud_saturation
        MasudString.Chroma -> AndroidR.string.masud_chroma
        MasudString.Lightness -> AndroidR.string.masud_lightness
        MasudString.Red -> AndroidR.string.masud_red
        MasudString.Green -> AndroidR.string.masud_green
        MasudString.Blue -> AndroidR.string.masud_blue
        MasudString.RecentColor -> AndroidR.string.masud_recent_color
        MasudString.RevertInitialColor -> AndroidR.string.masud_revert_initial_color
        MasudString.HexColorValue -> AndroidR.string.masud_hex_color_value
        MasudString.PreviousMonth -> AndroidR.string.masud_previous_month
        MasudString.NextMonth -> AndroidR.string.masud_next_month
        MasudString.DismissToast -> AndroidR.string.masud_dismiss_toast
        MasudString.BackOneLevel -> AndroidR.string.masud_back_one_level
        MasudString.CloseRadialMenu -> AndroidR.string.masud_close_radial_menu
        MasudString.BackToParentMenu -> AndroidR.string.masud_back_to_parent_menu
        MasudString.CloseMenu -> AndroidR.string.masud_close_menu
        MasudString.Menu -> AndroidR.string.masud_menu
        MasudString.Submenu -> AndroidR.string.masud_submenu
    }
    return androidx.compose.ui.res.stringResource(resource, *args)
}
