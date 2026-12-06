package com.aliothmoon.maafw.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.aliothmoon.maafw.R

/**
 * 桌面图标款式的开关。三个 alias 同指 MainActivity，靠组件的 enable/disable 决定桌面上挂哪个，
 * 只改 icon + label，不动任何进程/任务逻辑。
 */
enum class LauncherIconStyle(
    val component: String,
    @param:StringRes val label: Int,
    /** 预览用的图标资源；默认款用 profile 图标，这里给 null 由 UI 取应用自身图标 */
    @param:DrawableRes val preview: Int? = null,
) {
    DEFAULT("com.aliothmoon.maafw.launcher.IconDefault", R.string.settings_app_icon_default),
    PIXEL_25002("com.aliothmoon.maafw.launcher.IconPixel25002", R.string.settings_app_icon_pixel_1, R.drawable.ic_pixel_25002),
    PIXEL_25003("com.aliothmoon.maafw.launcher.IconPixel25003", R.string.settings_app_icon_pixel_2, R.drawable.ic_pixel_25003),
    PIXEL_25004("com.aliothmoon.maafw.launcher.IconPixel25004", R.string.settings_app_icon_pixel_3, R.drawable.ic_pixel_25004),
    PIXEL_25005("com.aliothmoon.maafw.launcher.IconPixel25005", R.string.settings_app_icon_pixel_4, R.drawable.ic_pixel_25005),
    PIXEL_25006("com.aliothmoon.maafw.launcher.IconPixel25006", R.string.settings_app_icon_pixel_5, R.drawable.ic_pixel_25006),
    PIXEL_25007("com.aliothmoon.maafw.launcher.IconPixel25007", R.string.settings_app_icon_pixel_6, R.drawable.ic_pixel_25007),
    PIXEL_25008("com.aliothmoon.maafw.launcher.IconPixel25008", R.string.settings_app_icon_pixel_7, R.drawable.ic_pixel_25008),
}

object LauncherIcon {

    private const val PREFS = "maa_launcher_icon"
    private const val KEY_STYLE = "style"

    fun current(context: Context): LauncherIconStyle {
        val pm = context.packageManager
        LauncherIconStyle.entries.forEach { style ->
            val state = pm.getComponentEnabledSetting(ComponentName(context, style.component))
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return style
        }
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_STYLE, null)
        return LauncherIconStyle.entries.firstOrNull { it.name == stored } ?: LauncherIconStyle.DEFAULT
    }

    /** 只启用目标 alias、禁用其余；DONT_KILL_APP 免得把正在跑的任务进程一起带走 */
    fun apply(context: Context, style: LauncherIconStyle) {
        val pm = context.packageManager
        LauncherIconStyle.entries.forEach { candidate ->
            val state = if (candidate == style) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(ComponentName(context, candidate.component), state, PackageManager.DONT_KILL_APP)
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_STYLE, style.name).apply()
    }
}
