package com.jbrglobal.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.util.Consumer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.jbrglobal.app.core.JbrTheme
import com.jbrglobal.app.core.Notifications
import com.jbrglobal.app.ui.AppViewModel
import com.jbrglobal.app.ui.JbrNavHost
import com.jbrglobal.app.ui.Routes
import com.jbrglobal.app.ui.setup.SetupScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JbrTheme {
                AppRoot(activity = this)
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun AppRoot(activity: ComponentActivity) {
    if (BuildConfig.FIREBASE_PLACEHOLDER) {
        SetupScreen()
        return
    }

    val appViewModel: AppViewModel = viewModel()
    val orders by appViewModel.myOrders.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Deep links received while the app is already running (App Links + jbrglobal:// scheme).
    DisposableEffect(activity, navController) {
        val listener = Consumer<Intent> { intent ->
            runCatching { navController.handleDeepLink(intent) }
        }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }

    LaunchedEffect(orders) {
        if (orders.isNotEmpty()) Notifications.notifyIfChanged(activity, orders)
    }

    JbrNavHost(
        navController = navController,
        appViewModel = appViewModel,
        startDestination = Routes.HOME,
        onSignedOut = {
            navController.navigate(Routes.HOME) {
                popUpTo(0) { inclusive = true }
            }
        },
    )
}
