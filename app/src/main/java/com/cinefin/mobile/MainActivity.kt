package com.cinefin.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cinefin.mobile.ui.navigation.CinefinMobileRoot
import com.cinefin.mobile.ui.theme.CinefinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF060608.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF060608.toInt())
        )
        val app = application as CinefinApp
        setContent {
            CinefinTheme {
                CinefinMobileRoot(
                    repository = app.repository,
                    preferences = app.preferences
                )
            }
        }
    }
}
