package com.example.monitortemblores

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.monitortemblores.ui.MainScreen
import com.example.monitortemblores.ui.theme.MonitortembloresTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MonitortembloresTheme {
                MainScreen()
            }
        }
    }
}
