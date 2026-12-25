package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.core.notifications.ArenaNotificationHelper
import com.example.navigation.CyberArenaApp
import com.example.viewmodel.CyberArenaViewModel

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: CyberArenaViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        ArenaNotificationHelper.ensureChannel(this)
        viewModel = ViewModelProvider(this)[CyberArenaViewModel::class.java]
        handleIntentRoute(intent)
        setContent {
            CyberArenaApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentRoute(intent)
    }

    private fun handleIntentRoute(intent: Intent?) {
        val routeName = intent?.getStringExtra(ArenaNotificationHelper.EXTRA_TARGET_ROUTE)
        if (::viewModel.isInitialized) {
            viewModel.handleNotificationRoute(routeName)
        }
    }
}
