package ru.kaed.ozonfresh.domain.usecase.demo

import kotlinx.coroutines.flow.StateFlow
import ru.kaed.ozonfresh.domain.model.Day
import ru.kaed.ozonfresh.domain.model.ExperimentGroup
import ru.kaed.ozonfresh.domain.model.PilotEvent
import ru.kaed.ozonfresh.domain.model.Product
import ru.kaed.ozonfresh.domain.model.Purchase
import ru.kaed.ozonfresh.domain.model.PurchaseStatus
import ru.kaed.ozonfresh.domain.model.Stock
import ru.kaed.ozonfresh.domain.repository.CartRepository
import ru.kaed.ozonfresh.domain.repository.CatalogRepository
import ru.kaed.ozonfresh.domain.repository.DemoSettingsRepository
import ru.kaed.ozonfresh.domain.repository.PilotEventRepository
import ru.kaed.ozonfresh.domain.repository.PurchaseRepository
import ru.kaed.ozonfresh.domain.repository.PushSubscriptionRepository
import ru.kaed.ozonfresh.domain.repository.ReplenishmentFeedbackRepository
import ru.kaed.ozonfresh.domain.repository.StockRepository

/** Параметры своего товара, который интервьюер добавляет прямо на телефоне под участника. */
data class CustomProductInput(
    val name: String,
    val unit: String,
    val price: Int,
    val intervalDays: Int,
    val lastQuantity: Int,
    val showInFeedToday: Boolean,
    val lastPurchaseDaysAgo: Int,
    val inStock: Boolean,
)

/** Управление демо для защиты и интервью: дата, группа теста, остатки, свои товары и сброс. */
class DemoControlsUseCase(
    private val catalog: CatalogRepository,
    private val settings: DemoSettingsRepository,
    private val stockRepository: StockRepository,
    private val eventLog: PilotEventRepository,
    private val purchases: PurchaseRepository,
    private val feedback: ReplenishmentFeedbackRepository,
    private val cart: CartRepository,
    private val pushSubscriptions: PushSubscriptionRepository,
) {
    private var customCounter = 1

    val today: StateFlow<Day> get() = settings.today
    val group: StateFlow<ExperimentGroup> get() = settings.group
    val stock: StateFlow<List<Stock>> get() = stockRepository.stock
    val events: StateFlow<List<PilotEvent>> get() = eventLog.events
    val pushSubscribedIds: StateFlow<Set<String>> get() = pushSubscriptions.subscribedProductIds

    fun shiftDay(days: Int) = settings.setToday(settings.today.value + days)
    fun setGroup(group: ExperimentGroup) = settings.setGroup(group)
    fun setStock(productId: String, quantity: Int) = stockRepository.set(productId, quantity)

    /**
     * Добавляет свой товар в каталог и генерирует 3 доставленные покупки с нужной частотой,
     * чтобы движок «Пора пополнить» сразу рассчитал заданный интервал.
     */
    fun addCustomProduct(input: CustomProductInput): Product {
        val cleanName = input.name.trim()
        val cleanUnit = input.unit.trim().ifBlank { "1 шт" }
        val price = input.price.coerceAtLeast(1)
        val interval = input.intervalDays.coerceIn(1, 180)
        val qty = input.lastQuantity.coerceIn(1, 20)
        val todayDay = settings.today.value
        val lastPurchase = if (input.showInFeedToday) {
            todayDay - interval
        } else {
            todayDay - input.lastPurchaseDaysAgo.coerceIn(0, 365)
        }

        val id = "custom_${customCounter++}"
        val product = Product(
            id = id,
            name = cleanName,
            categoryId = "grocery",
            unit = cleanUnit,
            price = price,
            emoji = emojiFor(cleanName),
            description = "Товар, добавленный для сценария интервью.",
        )
        catalog.addProduct(product)
        stockRepository.set(id, if (input.inStock) 20 else 0)

        val history = listOf(
            Purchase(
                purchases.nextOrderId(),
                id,
                lastPurchase - interval * 2,
                qty,
                PurchaseStatus.DELIVERED
            ),
            Purchase(
                purchases.nextOrderId(),
                id,
                lastPurchase - interval,
                qty,
                PurchaseStatus.DELIVERED
            ),
            Purchase(purchases.nextOrderId(), id, lastPurchase, qty, PurchaseStatus.DELIVERED),
        )
        purchases.add(history)
        return product
    }

    /** Очистить историю покупок, чтобы собрать ленту только из товаров, добавленных вручную. */
    fun clearFeedForCustomOnly() {
        catalog.reset()
        settings.reset()
        purchases.clear()
        stockRepository.reset()
        feedback.reset()
        cart.clear()
        pushSubscriptions.clearSubscriptions()
        eventLog.reset()
    }

    /** Сбросить всё под нового участника: исходный каталог и история, сегодняшняя дата, пустые корзина, ответы и лог. */
    fun reset() {
        catalog.reset()
        settings.reset()
        purchases.reset()
        stockRepository.reset()
        feedback.reset()
        cart.clear()
        pushSubscriptions.reset()
        eventLog.reset()
    }

    private fun emojiFor(name: String): String {
        val lower = name.lowercase()
        return when {
            "молок" in lower || "кефир" in lower || "сливк" in lower -> "🥛"
            "яйц" in lower -> "🥚"
            "сыр" in lower -> "🧀"
            "масл" in lower -> "🧈"
            "творог" in lower || "йогурт" in lower || "сметан" in lower -> "🥣"
            "хлеб" in lower || "батон" in lower || "булк" in lower -> "🍞"
            "банан" in lower -> "🍌"
            "яблок" in lower -> "🍎"
            "томат" in lower || "помидор" in lower -> "🍅"
            "огур" in lower -> "🥒"
            "кур" in lower || "индейк" in lower || "филе" in lower -> "🍗"
            "фарш" in lower || "мяс" in lower || "говяд" in lower || "свин" in lower -> "🥩"
            "рыб" in lower || "лосос" in lower || "форел" in lower -> "🐟"
            "вод" in lower -> "💧"
            "сок" in lower -> "🧃"
            "кофе" in lower -> "☕"
            "ча" in lower -> "🍵"
            "макарон" in lower || "спагет" in lower || "паст" in lower -> "🍝"
            "греч" in lower || "рис" in lower || "круп" in lower -> "🌾"
            "бумаг" in lower || "салфет" in lower -> "🧻"
            "корм" in lower || "кот" in lower || "собак" in lower -> "🐈"
            "посуд" in lower || "мыл" in lower || "стир" in lower || "шампун" in lower -> "🧴"
            else -> "🛒"
        }
    }
}
