package com.wattwise.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.wattwise.app.ui.navigation.WattWiseAppNavHost
import com.wattwise.app.ui.theme.WattWiseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WattWiseTheme {
                WattWiseAppNavHost()
            }
        }
    }
}
