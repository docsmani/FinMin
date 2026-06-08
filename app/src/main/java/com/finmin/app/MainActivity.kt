package com.finmin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.finmin.app.ui.navigation.FinMinNavGraph
import com.finmin.app.ui.theme.FinMinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = applicationContext as FinMinApp
        val prefs = getSharedPreferences("finmin_prefs", MODE_PRIVATE)
        setContent {
            var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
            FinMinTheme(darkTheme = darkMode) {
                FinMinNavGraph(app = app, onThemeChange = { darkMode = it; prefs.edit().putBoolean("dark_mode", it).apply() })
            }
        }
    }
}
