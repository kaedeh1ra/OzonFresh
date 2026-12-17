package ru.kaed.ozonfresh.data.platform

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import ru.kaed.ozonfresh.domain.model.Day
import java.util.Calendar

private const val PUSH_CHANNEL_ID = "ozon_fresh_replenishment"
private const val PUSH_NOTIFICATION_ID = 3301
const val EXTRA_OPEN_REPLENISHMENT_ALL = "open_replenishment_all"

internal actual val apiBaseUrl: String
    get() = AndroidPlatform.requireInit().apiBaseUrl

/**
 * Платформенные настройки Android: адрес API из настроек сборки и SharedPreferences вместо localStorage.
 * [init] вызывается из Activity до запуска Koin; без него приложение падает с понятной ошибкой.
 */
object AndroidPlatform {
    private var state: State? = null

    internal class State(
        val appContext: Context,
        val prefs: SharedPreferences,
        val apiBaseUrl: String,
    )

    fun init(context: Context, apiBaseUrl: String) {
        val appContext = context.applicationContext
        state = State(
            appContext = appContext,
            prefs = appContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE),
            apiBaseUrl = apiBaseUrl,
        )
    }

    internal fun requireInit(): State =
        checkNotNull(state) { "AndroidPlatform.init() не вызван: вызовите его в Activity.onCreate" }

    internal fun appContextOrNull(): Context? = state?.appContext
}

internal actual fun platformStorageGet(key: String): String? =
    AndroidPlatform.requireInit().prefs.getString(key, null)

internal actual fun platformStorageSet(key: String, value: String) {
    AndroidPlatform.requireInit().prefs.edit().putString(key, value).apply()
}

actual fun currentSystemDay(): Day {
    val cal = Calendar.getInstance()
    return Day.of(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
    )
}

actual fun showPlatformPushNotification(title: String, body: String) {
    val context = AndroidPlatform.appContextOrNull() ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    runCatching {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                PUSH_CHANNEL_ID,
                "Напоминания «Пора пополнить»",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Опциональные уведомления по товарам, которые скоро закончатся"
            }
            manager.createNotificationChannel(channel)
        }
        val launchIntent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_REPLENISHMENT_ALL, true)
            }
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                PUSH_NOTIFICATION_ID,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, PUSH_CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .apply { if (contentIntent != null) setContentIntent(contentIntent) }
            .build()
        manager.notify(PUSH_NOTIFICATION_ID, notification)
    }
}
