package ru.kaed.ozonfresh.data.platform

import ru.kaed.ozonfresh.domain.model.Day

/**
 * Базовый URL API: в браузере — origin страницы, на Android — из настроек сборки (см. androidApp/build.gradle.kts),
 * на desktop — системное свойство app.apiBaseUrl, на iOS — ключ API_BASE_URL в Info.plist (из Config.xcconfig).
 */
internal expect val apiBaseUrl: String

internal expect fun platformStorageGet(key: String): String?
internal expect fun platformStorageSet(key: String, value: String)

/** Текущая системная календарная дата устройства. */
expect fun currentSystemDay(): Day

/** Показывает локальное системное push-уведомление на платформе (на Android — в шторке). */
expect fun showPlatformPushNotification(title: String, body: String)
