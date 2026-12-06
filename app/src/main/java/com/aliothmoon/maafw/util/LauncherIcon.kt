package com.aliothmoon.maafw.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import com.aliothmoon.maafw.R

/**
 * 桌面图标款式的开关。三个 alias 同指 MainActivity，靠组件的 enable/disable 决定桌面上挂哪个，
 * 只改 icon + label，不动任何进程/任务逻辑。
 */
enum class LauncherIconStyle(val component: String, @param:StringRes val label: Int) {
    DEFAULT("com.aliothmoon.maafw.launcher.IconDefault", R.string.settings_app_icon_default),
    MONO_LIGHT("com.aliothmoon.maafw.launcher.IconMonoLight", R.string.settings_app_icon_mono_light),
    MONO_DARK("com.aliothmoon.maafw.launcher.IconMonoDark", R.string.settings_app_icon_mono_dark),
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
