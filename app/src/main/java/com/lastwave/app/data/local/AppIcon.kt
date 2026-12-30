package com.lastwave.app.data.local

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.lastwave.app.R

/**
 * Launcher-icon variants. Since 5.5.0 the artwork is the neon "LW" mark on an
 * obsidian field (drawable/ic_launcher_background) and the four choices only
 * change the hue of the mark: blue, red, green and yellow.
 *
 * The `componentName`s deliberately keep the pre-5.5 alias names
 * (`.MainActivity` = blue, `.MainActivityDesktop` = red, `.MainActivityWhite` =
 * green, `.MainActivityBlack` = yellow). Dropping an `<activity-alias>` from
 * the manifest orphans the home-screen entry that still points at it, so the
 * aliases are reused instead of renamed and [AppIconManager] keeps disabling
 * every alias but the selected one.
 */
enum class AppIcon(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val componentName: String,
    @DrawableRes val logoRes: Int,
    @ColorRes val backgroundRes: Int,
) {
    BLUE(
        id = "blue",
        titleRes = R.string.app_icon_blue,
        subtitleRes = R.string.app_icon_blue_sub,
        componentName = "com.lastwave.app.MainActivity",
        logoRes = R.drawable.ic_launcher_logo,
        backgroundRes = R.color.ic_launcher_field,
    ),
    RED(
        id = "red",
        titleRes = R.string.app_icon_red,
        subtitleRes = R.string.app_icon_red_sub,
        componentName = "com.lastwave.app.MainActivityDesktop",
        logoRes = R.drawable.ic_launcher_logo_red,
        backgroundRes = R.color.ic_launcher_field,
    ),
    GREEN(
        id = "green",
        titleRes = R.string.app_icon_green,
        subtitleRes = R.string.app_icon_green_sub,
        componentName = "com.lastwave.app.MainActivityWhite",
        logoRes = R.drawable.ic_launcher_logo_green,
        backgroundRes = R.color.ic_launcher_field,
    ),
    YELLOW(
        id = "yellow",
        titleRes = R.string.app_icon_yellow,
        subtitleRes = R.string.app_icon_yellow_sub,
        componentName = "com.lastwave.app.MainActivityBlack",
        logoRes = R.drawable.ic_launcher_logo_yellow,
        backgroundRes = R.color.ic_launcher_field,
    );

    companion object {
        /** Pre-5.5 ids still sitting in prefs; each maps to the same alias as before. */
        private val LEGACY_IDS = mapOf(
            "default" to BLUE,
            "desktop" to RED,
            "white" to GREEN,
            "black" to YELLOW,
        )

        fun fromId(id: String?): AppIcon =
            entries.firstOrNull { it.id == id } ?: LEGACY_IDS[id] ?: BLUE
    }
}


