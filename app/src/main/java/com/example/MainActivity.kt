package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.notifications.ArenaNotificationHelper
import com.example.navigation.CyberArenaApp
import com.example.viewmodel.CyberArenaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        ArenaNotificationHelper.ensureChannel(this)
        setContent {
            val viewModel: CyberArenaViewModel = viewModel()
            CyberArenaApp(viewModel = viewModel)
        }
    }
}
