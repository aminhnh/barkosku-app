package com.barkosku.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowInsetsControllerCompat
import com.barkosku.app.screen.BarkoskuApp
import com.barkosku.app.ui.theme.BarkoskuTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val indonesianConfiguration = Configuration(newBase.resources.configuration).apply {
            setLocale(Locale("in", "ID"))
        }
        super.attachBaseContext(newBase.createConfigurationContext(indonesianConfiguration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        setContent {
            BarkoskuTheme {
                BarkoskuApp()
            }
        }
    }
}
