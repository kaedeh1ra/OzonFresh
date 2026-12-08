package ru.kaed.ozonfresh.data.platform

import platform.Foundation.NSBundle
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSUserDefaults
import ru.kaed.ozonfresh.domain.model.Day

private const val DEFAULT_API_BASE_URL = "https://example.com/"

/** Ключ API_BASE_URL в iosApp/iosApp/Info.plist, значение задаётся в iosApp/Configuration/Config.xcconfig. */
internal actual val apiBaseUrl: String =
    (NSBundle.mainBundle.objectForInfoDictionaryKey("API_BASE_URL") as? String)
        ?.takeIf { it.isNotBlank() } ?: DEFAULT_API_BASE_URL

internal actual fun platformStorageGet(key: String): String? =
    NSUserDefaults.standardUserDefaults.stringForKey(key)

internal actual fun platformStorageSet(key: String, value: String) {
    NSUserDefaults.standardUserDefaults.setObject(value, forKey = key)
}

actual fun currentSystemDay(): Day {
    val units = NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay
    val components = NSCalendar.currentCalendar.components(units, fromDate = NSDate())
    return Day.of(components.year.toInt(), components.month.toInt(), components.day.toInt())
}

actual fun showPlatformPushNotification(title: String, body: String) = Unit
