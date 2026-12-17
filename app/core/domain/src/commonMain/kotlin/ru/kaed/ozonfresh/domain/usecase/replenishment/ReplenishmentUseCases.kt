package ru.kaed.ozonfresh.domain.usecase.replenishment

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import ru.kaed.ozonfresh.domain.model.CartSource
import ru.kaed.ozonfresh.domain.model.Day
import ru.kaed.ozonfresh.domain.model.ExperimentGroup
import ru.kaed.ozonfresh.domain.model.PilotEventType
import ru.kaed.ozonfresh.domain.model.Product
import ru.kaed.ozonfresh.domain.model.formatLong
import ru.kaed.ozonfresh.domain.replenishment.DemoPushNotification
import ru.kaed.ozonfresh.domain.replenishment.ReplenishmentEngine
import ru.kaed.ozonfresh.domain.replenishment.ReplenishmentEpisodes
import ru.kaed.ozonfresh.domain.replenishment.ReplenishmentFeedback
import ru.kaed.ozonfresh.domain.replenishment.ReplenishmentItem
import ru.kaed.ozonfresh.domain.replenishment.ShortHistory
import ru.kaed.ozonfresh.domain.repository.CartRepository
import ru.kaed.ozonfresh.domain.repository.CatalogRepository
import ru.kaed.ozonfresh.domain.repository.DemoSettingsRepository
import ru.kaed.ozonfresh.domain.repository.PilotEventRepository
import ru.kaed.ozonfresh.domain.repository.PlatformPushNotifier
import ru.kaed.ozonfresh.domain.repository.PurchaseRepository
import ru.kaed.ozonfresh.domain.repository.PushSubscriptionRepository
import ru.kaed.ozonfresh.domain.repository.ReplenishmentFeedbackRepository
import ru.kaed.ozonfresh.domain.repository.StockRepository

/**
 * Лента на «сегодня». [eligible] — что движок отобрал для клиента; [visible] — что видит клиент:
 * в контрольной группе A/B-теста лента не показывается, но кандидаты считаются для сравнения групп.
 */
data class ReplenishmentFeed(
    val today: Day,
    val group: ExperimentGroup,
    val eligible: List<ReplenishmentItem>,
) {
    val visible: List<ReplenishmentItem>
        get() = if (group == ExperimentGroup.TEST) eligible else emptyList()
}

/** Все кандидаты с причинами показа или скрытия: для демо-панели. */
data class ReplenishmentDiagnostics(
    val today: Day,
    val candidates: List<ReplenishmentItem>,
    val shortHistory: List<ShortHistory>,
)

class ObserveReplenishmentFeedUseCase(
    private val engine: ReplenishmentEngine,
    private val catalog: CatalogRepository,
    private val purchases: PurchaseRepository,
    private val stock: StockRepository,
    private val feedback: ReplenishmentFeedbackRepository,
    private val settings: DemoSettingsRepository,
) {
    operator fun invoke(): Flow<ReplenishmentFeed> = combine(
        combine(settings.today, settings.group, catalog.productsFlow) { today, group, products ->
            Triple(today, group, products)
        },
        purchases.purchases,
        stock.stock,
        feedback.feedback,
    ) { (today, group, products), history, stockNow, answers ->
        ReplenishmentFeed(today, group, engine.feed(today, products, history, stockNow, answers))
    }
}

class ObserveReplenishmentDiagnosticsUseCase(
    private val engine: ReplenishmentEngine,
    private val catalog: CatalogRepository,
    private val purchases: PurchaseRepository,
    private val stock: StockRepository,
    private val feedback: ReplenishmentFeedbackRepository,
    private val settings: DemoSettingsRepository,
) {
    operator fun invoke(): Flow<ReplenishmentDiagnostics> = combine(
        settings.today,
        catalog.productsFlow,
        purchases.purchases,
        stock.stock,
        feedback.feedback,
    ) { today, products, history, stockNow, answers ->
        ReplenishmentDiagnostics(
            today = today,
            candidates = engine.evaluate(today, products, history, stockNow, answers),
            shortHistory = engine.shortHistory(products, history),
        )
    }
}

/**
 * Экран показал блок ленты (или, в контроле, мог бы показать). Эпизод создаётся, только если
 * в ленте есть товар в окне, которого клиент ещё не видел; повторный показ того же набора — не эпизод.
 */
class RegisterFeedImpressionUseCase(private val events: PilotEventRepository) {
    operator fun invoke(feed: ReplenishmentFeed) {
        if (feed.eligible.isEmpty()) return
        val newWindows = ReplenishmentEpisodes.newWindows(feed.eligible, events.seenWindows)
        if (newWindows.isEmpty()) return
        val episode = events.startEpisode(newWindows)
        val type = if (feed.group == ExperimentGroup.TEST) {
            PilotEventType.FEED_SHOWN
        } else {
            PilotEventType.FEED_HIDDEN_CONTROL
        }
        val names = feed.eligible.joinToString { it.product.name }
        events.log(type, feed.today, feed.group, "${feed.eligible.size} шт.: $names", episode)
    }
}

/** «Добавить»: обычная корзина, без автопокупки и скидок. */
class AddFromFeedUseCase(
    private val cart: CartRepository,
    private val events: PilotEventRepository,
    private val settings: DemoSettingsRepository,
) {
    operator fun invoke(item: ReplenishmentItem) {
        cart.add(item.product.id, CartSource.REPLENISHMENT)
        events.log(
            PilotEventType.ADD,
            settings.today.value,
            settings.group.value,
            item.product.name
        )
    }
}

/** Результат нажатия «Ещё есть»: новый срок и предыдущий ответ для кнопки «Отменить». */
data class StillHaveResult(
    val newDue: Day,
    val previousFeedback: ReplenishmentFeedback?,
)

/** «Ещё есть»: скрыть товар и удлинить срок на половину интервала. */
class StillHaveUseCase(
    private val engine: ReplenishmentEngine,
    private val feedback: ReplenishmentFeedbackRepository,
    private val events: PilotEventRepository,
    private val settings: DemoSettingsRepository,
) {
    operator fun invoke(item: ReplenishmentItem): StillHaveResult {
        val today = settings.today.value
        val previous = feedback.feedback.value[item.product.id]
        val answer = engine.stillHave(today, item, previous)
        feedback.put(answer)
        val newDue = item.forecast.baseDueDate + answer.extraDays
        events.log(
            PilotEventType.STILL_HAVE,
            today,
            settings.group.value,
            "${item.product.name}: срок ${item.dueDate.formatLong()} → ${newDue.formatLong()}",
        )
        return StillHaveResult(newDue = newDue, previousFeedback = previous)
    }
}

/** «Отменить»: откатывает случайное скрытие по кнопке «Ещё есть» и возвращает товар в ленту. */
class UndoStillHaveUseCase(
    private val feedback: ReplenishmentFeedbackRepository,
    private val events: PilotEventRepository,
    private val settings: DemoSettingsRepository,
) {
    operator fun invoke(
        productId: String,
        productName: String,
        previousFeedback: ReplenishmentFeedback?
    ) {
        if (previousFeedback == null) {
            feedback.remove(productId)
        } else {
            feedback.put(previousFeedback)
        }
        events.log(
            PilotEventType.UNDO_STILL_HAVE,
            settings.today.value,
            settings.group.value,
            "$productName: возвращён в ленту",
        )
    }
}

/** «Больше не предлагать»: исключает товар из ленты до сброса. Возвращает предыдущий ответ для отмены. */
class DismissReplenishmentUseCase(
    private val engine: ReplenishmentEngine,
    private val feedback: ReplenishmentFeedbackRepository,
    private val events: PilotEventRepository,
    private val settings: DemoSettingsRepository,
) {
    operator fun invoke(item: ReplenishmentItem): ReplenishmentFeedback? {
        val today = settings.today.value
        val previous = feedback.feedback.value[item.product.id]
        val answer = engine.dismiss(item, previous)
        feedback.put(answer)
        events.log(
            PilotEventType.DISMISS,
            today,
            settings.group.value,
            item.product.name,
        )
        return previous
    }
}

/** Наблюдает за множеством id товаров, на которые клиент включил push-напоминания. */
class ObservePushSubscriptionsUseCase(
    private val push: PushSubscriptionRepository,
) {
    operator fun invoke(): StateFlow<Set<String>> = push.subscribedProductIds
}

/** Включает или выключает push-напоминание по конкретному товару и фиксирует событие в логе. */
class TogglePushSubscriptionUseCase(
    private val push: PushSubscriptionRepository,
    private val events: PilotEventRepository,
    private val settings: DemoSettingsRepository,
) {
    operator fun invoke(productId: String, productName: String): Boolean {
        val next = productId !in push.subscribedProductIds.value
        set(productId, productName, next)
        return next
    }

    fun set(productId: String, productName: String, subscribed: Boolean) {
        push.setSubscribed(productId, subscribed)
        events.log(
            type = if (subscribed) PilotEventType.PUSH_SUBSCRIBED else PilotEventType.PUSH_UNSUBSCRIBED,
            day = settings.today.value,
            group = settings.group.value,
            details = productName,
        )
    }
}

/** Наблюдает за активным in-app push-баннером и позволяет его закрыть. */
class ObserveDemoPushUseCase(
    private val push: PushSubscriptionRepository,
) {
    operator fun invoke(): StateFlow<DemoPushNotification?> = push.activeBanner
    fun dismiss() = push.dismissBanner()
}

/** Показывает тестовый push (in-app баннер + системное уведомление на Android) с подписанными товарами. */
class TriggerTestPushUseCase(
    private val push: PushSubscriptionRepository,
    private val catalog: CatalogRepository,
    private val events: PilotEventRepository,
    private val settings: DemoSettingsRepository,
    private val platformNotifier: PlatformPushNotifier,
) {
    private var nextId = 1

    operator fun invoke(): DemoPushNotification {
        val subscribedIds = push.subscribedProductIds.value
        val productsById = catalog.products.associateBy { it.id }
        val subscribedProducts = subscribedIds.mapNotNull { productsById[it] }
        val title = "Ozon Fresh · Пора пополнить"
        val body = buildPushBody(subscribedProducts)
        val notification = DemoPushNotification(
            id = nextId++,
            title = title,
            body = body,
            productIds = subscribedProducts.map { it.id },
        )
        push.showBanner(notification)
        platformNotifier.show(title, body)
        events.log(
            type = PilotEventType.PUSH_SENT,
            day = settings.today.value,
            group = settings.group.value,
            details = body,
        )
        return notification
    }

    private fun buildPushBody(products: List<Product>): String {
        if (products.isEmpty()) {
            return "Привычные продукты, похоже, скоро закончатся — успеем привезти к утру"
        }
        val names = products.mapIndexed { index, product ->
            val short = shortPushName(product)
            if (index == 0) short.replaceFirstChar { it.uppercaseChar() } else short
        }
        return when (names.size) {
            1 -> "${names[0]}, похоже, скоро закончится — успеем привезти к утру"
            2 -> "${names[0]} и ${names[1]}, похоже, скоро закончатся — успеем привезти к утру"
            else -> {
                val rest = names.size - 2
                "${names[0]}, ${names[1]} и ещё $rest ${pluralProducts(rest)}, похоже, скоро закончатся — успеем привезти к утру"
            }
        }
    }

    private fun shortPushName(product: Product): String = when (product.id) {
        "milk" -> "молоко"
        "coffee" -> "кофе"
        "bananas" -> "бананы"
        "chicken" -> "куриное филе"
        "bread" -> "хлеб"
        "tissue" -> "туалетная бумага"
        "eggs" -> "яйца"
        "cheese" -> "сыр"
        "water" -> "вода"
        "mince" -> "фарш"
        "yogurt" -> "йогурт"
        "pasta" -> "спагетти"
        "butter" -> "сливочное масло"
        "apples" -> "яблоки"
        "catfood" -> "корм для кошек"
        "litter" -> "наполнитель"
        "juice" -> "апельсиновый сок"
        else -> product.name.lowercase()
    }

    private fun pluralProducts(count: Int): String {
        val mod100 = count % 100
        val mod10 = count % 10
        return when {
            mod100 in 11..14 -> "товаров"
            mod10 == 1 -> "товар"
            mod10 in 2..4 -> "товара"
            else -> "товаров"
        }
    }
}
