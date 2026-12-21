package com.poojamic.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.poojamic.app.data.AudioRouteMode
import com.poojamic.app.ui.MainViewModel
import com.poojamic.app.ui.PoojaMicApp
import com.poojamic.app.ui.theme.PoojaMicTheme
import com.poojamic.app.ui.theme.appColorScheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private var afterPermission: (() -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshDevices()
        val action = afterPermission
        afterPermission = null
        val bluetoothGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            viewModel.settings.value.routeMode != AudioRouteMode.LOW_LATENCY ||
            hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
        if (hasPermission(Manifest.permission.RECORD_AUDIO) && bluetoothGranted) {
            action?.invoke()
        } else {
            Toast.makeText(
                this,
                "Microphone and requested nearby-device access are needed for this audio route",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Set up edge-to-edge with proper insets handling
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setStatusBarColor(android.graphics.Color.TRANSPARENT)
        window.setNavigationBarColor(android.graphics.Color.TRANSPARENT)
        
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            PoojaMicTheme(this, settings.theme) {
                val micState by viewModel.micState.collectAsStateWithLifecycle()
                val keepScreenOn = settings.keepScreenOn && micState.isLive
                LaunchedEffect(keepScreenOn) {
                    if (keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
                PoojaMicApp(
                    viewModel = viewModel,
                    onRequestMicrophone = ::requestMicrophonePermission
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDevices()
    }

    private fun requestMicrophonePermission(action: () -> Unit) {
        val needsBluetooth = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            viewModel.settings.value.routeMode == AudioRouteMode.LOW_LATENCY &&
            !hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
        if (hasPermission(Manifest.permission.RECORD_AUDIO) && !needsBluetooth) {
            action()
            return
        }
        afterPermission = action
        val permissions = buildList {
            if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (needsBluetooth) add(Manifest.permission.BLUETOOTH_CONNECT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !hasPermission(Manifest.permission.POST_NOTIFICATIONS)
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }
}