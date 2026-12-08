@file:OptIn(ExperimentalWasmJsInterop::class)

package ru.kaed.ozonfresh.data.platform

import ru.kaed.ozonfresh.domain.model.Day

internal actual val apiBaseUrl: String = js("window.location.origin + '/'")

// localStorage может быть недоступен (приватный режим, запрет cookies), поэтому все обращения в try/catch.

internal actual fun platformStorageGet(key: String): String? =
    js("(function () { try { return window.localStorage.getItem(key); } catch (e) { return null; } })()")

internal actual fun platformStorageSet(key: String, value: String): Unit =
    js("(function () { try { window.localStorage.setItem(key, value); } catch (e) {} })()")

private fun jsCurrentYear(): Int = js("new Date().getFullYear()")
private fun jsCurrentMonth(): Int = js("new Date().getMonth() + 1")
private fun jsCurrentDay(): Int = js("new Date().getDate()")

actual fun currentSystemDay(): Day = Day.of(jsCurrentYear(), jsCurrentMonth(), jsCurrentDay())

actual fun showPlatformPushNotification(title: String, body: String) = Unit
