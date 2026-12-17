package ru.kaed.ozonfresh.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import ru.kaed.ozonfresh.data.platform.AndroidPlatform
import ru.kaed.ozonfresh.data.platform.EXTRA_OPEN_REPLENISHMENT_ALL
import ru.kaed.ozonfresh.di.initKoin
import ru.kaed.ozonfresh.presentation.app.App

private const val DARK_SURFACE = 0xFF1C2025.toInt()
private const val REQ_POST_NOTIFICATIONS = 3302

class MainActivity : ComponentActivity() {
    private var openReplenishmentTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Под статус-баром всегда тёмная шапка: светлые иконки при любой теме системы.
        // Внизу — нижняя панель приложения: белая в светлой теме, тёмная (#1C2025) в тёмной.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.WHITE, DARK_SURFACE),
        )
        super.onCreate(savedInstanceState)
        AndroidPlatform.init(this, BuildConfig.API_BASE_URL)
        initKoin()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                REQ_POST_NOTIFICATIONS
            )
        }
        handlePushIntent(intent)
        setContent {
            App(
                navController = rememberNavController(),
                openReplenishmentTrigger = openReplenishmentTrigger,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handlePushIntent(intent)
    }

    private fun handlePushIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_REPLENISHMENT_ALL, false) == true) {
            intent.removeExtra(EXTRA_OPEN_REPLENISHMENT_ALL)
            openReplenishmentTrigger++
        }
    }
}
