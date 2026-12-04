package com.example.efficiency

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.efficiency.ui.navigation.EfficiencyApp
import com.example.efficiency.ui.theme.EfficiencyTheme
import com.example.efficiency.ui.theme.LocalThemeController
import com.example.efficiency.ui.theme.ThemeController
import com.example.efficiency.ui.theme.isDark

class MainActivity : ComponentActivity() {

    private val localNetworkPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestLocalNetworkAccessIfNeeded()
        val container = (application as EfficiencyApplication).container
        setContent {
            val themeMode by container.themePreferences.mode.collectAsStateWithLifecycle()
            val darkTheme = themeMode.isDark()

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                )
                onDispose {}
            }

            CompositionLocalProvider(
                LocalThemeController provides ThemeController(themeMode, container.themePreferences::setMode),
            ) {
                EfficiencyTheme(darkTheme = darkTheme) {
                    EfficiencyApp(sessionManager = container.sessionManager)
                }
            }
        }
    }

    // Android 17+ blocks connections to the backend on the local network (10.0.2.2) without this runtime permission.
    private fun requestLocalNetworkAccessIfNeeded() {
        if (Build.VERSION.SDK_INT < 37) return
        val permission = Manifest.permission.ACCESS_LOCAL_NETWORK
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            localNetworkPermissionRequest.launch(permission)
        }
    }
}
