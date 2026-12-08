package ru.kaed.ozonfresh.data.platform

import ru.kaed.ozonfresh.domain.model.Day
import java.time.LocalDate
import java.util.prefs.Preferences

private const val DEFAULT_API_BASE_URL = "https://example.com/"

/** Задаётся при запуске: `-Dapp.apiBaseUrl=...` (см. desktopApp/build.gradle.kts). */
internal actual val apiBaseUrl: String =
    System.getProperty("app.apiBaseUrl")?.takeIf { it.isNotBlank() } ?: DEFAULT_API_BASE_URL

// Узел по пути пакета: у каждого приложения из шаблона свои настройки (реестр Windows, ~/.java на Linux, plist на macOS).
private val preferences: Preferences = Preferences.userRoot().node("ru/kaed/ozonfresh")

internal actual fun platformStorageGet(key: String): String? = preferences.get(key, null)

internal actual fun platformStorageSet(key: String, value: String) {
    preferences.put(key, value)
    preferences.flush()
}

actual fun currentSystemDay(): Day {
    val now = LocalDate.now()
    return Day.of(now.year, now.monthValue, now.dayOfMonth)
}

actual fun showPlatformPushNotification(title: String, body: String) = Unit
