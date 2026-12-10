package com.igold.app.data

import android.content.Context
import android.content.SharedPreferences

/** 极简本地设置：主题、默认刷新、默认计价单位、汇率基准 */
object Prefs {
    private const val NAME = "igold_prefs"
    private const val KEY_THEME = "theme_mode"

    const val THEME_LIGHT = 0
    const val THEME_DARK = 1
    const val THEME_SYSTEM = 2

    /** 冷启动固定默认值：每次彻底关闭后重开都回到这四项 */
    const val DEFAULT_INTERVAL = 1
    const val DEFAULT_UNIT = 1
    const val DEFAULT_FX_BASE = "CNY"
    const val DEFAULT_FX_AMOUNT = "100"

    private var sp: SharedPreferences? = null

    fun init(context: Context) {
        if (sp == null) {
            sp = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        }
    }

    var themeMode: Int
        get() = sp?.getInt(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = sp?.edit()?.putInt(KEY_THEME, value)?.apply() ?: Unit

    fun reset() {
        themeMode = THEME_SYSTEM
    }
}