package com.example.efficiency

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.efficiency.ui.navigation.EfficiencyApp
import com.example.efficiency.ui.theme.EfficiencyTheme

class MainActivity : ComponentActivity() {

    private val localNetworkPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestLocalNetworkAccessIfNeeded()
        setContent {
            EfficiencyTheme {
                EfficiencyApp(sessionManager = (application as EfficiencyApplication).container.sessionManager)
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
