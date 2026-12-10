package com.igold.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.igold.app.data.Prefs
import com.igold.app.ui.DocScreen
import com.igold.app.ui.Docs
import com.igold.app.ui.HomeScreen
import com.igold.app.ui.IGoldTheme
import com.igold.app.ui.Screen
import com.igold.app.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        Prefs.init(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)
        setContent {
            var themeMode by remember { mutableIntStateOf(Prefs.themeMode) }
            // 刷新间隔与计价单位不持久化：每次冷启动都回到 1 秒 / 元每克
            var intervalSec by remember { mutableIntStateOf(Prefs.DEFAULT_INTERVAL) }
            var unitIndex by remember { mutableIntStateOf(Prefs.DEFAULT_UNIT) }
            var screen by remember { mutableStateOf<Screen>(Screen.Home) }

            val systemDark = isSystemInDarkTheme()
            val dark = when (themeMode) {
                Prefs.THEME_LIGHT -> false
                Prefs.THEME_DARK -> true
                else -> systemDark
            }

            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            IGoldTheme(dark = dark) {
                BackHandler(enabled = screen != Screen.Home) {
                    screen = if (screen is Screen.Doc) Screen.Settings else Screen.Home
                }

                when (val current = screen) {
                    is Screen.Home -> HomeScreen(
                        initialIntervalSec = intervalSec,
                        initialUnitIndex = unitIndex,
                        initialFxBase = Prefs.DEFAULT_FX_BASE,
                        onIntervalChange = { intervalSec = it },
                        onUnitChange = { unitIndex = it },
                        onFxBaseChange = { },
                        onOpenSettings = { screen = Screen.Settings }
                    )

                    is Screen.Settings -> SettingsScreen(
                        onBack = { screen = Screen.Home },
                        onOpenDoc = { },
                        themeMode = themeMode,
                        onThemeMode = { themeMode = it; Prefs.themeMode = it },
                        intervalSec = intervalSec,
                        onInterval = { intervalSec = it },
                        unitIndex = unitIndex,
                        onUnit = { unitIndex = it },
                        onReset = {
                            Prefs.reset()
                            themeMode = Prefs.themeMode
                            intervalSec = Prefs.DEFAULT_INTERVAL
                            unitIndex = Prefs.DEFAULT_UNIT
                        }
                    )

                    is Screen.Doc -> DocScreen(
                        title = current.title,
                        body = current.body,
                        onBack = { screen = Screen.Settings }
                    )
                }
            }
        }
    }
}