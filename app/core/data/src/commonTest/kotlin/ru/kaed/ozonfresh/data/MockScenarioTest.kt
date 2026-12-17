package ru.kaed.ozonfresh.data

import ru.kaed.ozonfresh.data.mock.MockShopData
import ru.kaed.ozonfresh.data.repository.InMemoryCartRepository
import ru.kaed.ozonfresh.data.repository.InMemoryDemoSettingsRepository
import ru.kaed.ozonfresh.data.repository.InMemoryPilotEventRepository
import ru.kaed.ozonfresh.data.repository.InMemoryPurchaseRepository
import ru.kaed.ozonfresh.data.repository.InMemoryPushSubscriptionRepository
import ru.kaed.ozonfresh.data.repository.InMemoryReplenishmentFeedbackRepository
import ru.kaed.ozonfresh.data.repository.InMemoryStockRepository
import ru.kaed.ozonfresh.data.repository.MockCatalogRepository
import ru.kaed.ozonfresh.domain.model.CartSource
import ru.kaed.ozonfresh.domain.model.Day
import ru.kaed.ozonfresh.domain.model.PilotEventType
import ru.kaed.ozonfresh.domain.replenishment.ReplenishmentEngine
import ru.kaed.ozonfresh.domain.replenishment.ReplenishmentStatus
import ru.kaed.ozonfresh.domain.repository.PlatformPushNotifier
import ru.kaed.ozonfresh.domain.usecase.demo.CustomProductInput
import ru.kaed.ozonfresh.domain.usecase.demo.DemoControlsUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.StillHaveUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.TogglePushSubscriptionUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.TriggerTestPushUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.UndoStillHaveUseCase
import ru.kaed.ozonfresh.domain.usecase.shop.OrderResult
import ru.kaed.ozonfresh.domain.usecase.shop.PlaceOrderUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Демо-сценарий для защиты и интервью держится на моках с относительными датами. */
class MockScenarioTest {
    private val engine = ReplenishmentEngine()
    private val referenceDay = Day.of(2026, 12, 2)

    private fun evaluate(day: Day = referenceDay) = engine.evaluate(
        day,
        MockShopData.products,
        MockShopData.purchases(day),
        MockShopData.stock,
    )

    @Test
    fun relativeDatesShowSevenProductsSortedByUrgencyForAnyDate() {
        listOf(referenceDay, Day.of(2027, 4, 15)).forEach { today ->
            val shown = evaluate(today).filter { it.isShown }
            assertEquals(
                setOf("coffee", "bananas", "chicken", "milk", "bread", "tissue", "eggs"),
                shown.map { it.product.id }.toSet(),
            )
            // Ближайшие к окончанию (и просроченные) идут первыми
            val daysUntilDue = shown.map { it.daysUntilDue(today) }
            assertEquals(daysUntilDue.sorted(), daysUntilDue)
        }
    }

    @Test
    fun catFoodIsInWindowButOutOfStock() {
        val catFood = evaluate().single { it.product.id == "catfood" }
        assertEquals(ReplenishmentStatus.OUT_OF_STOCK, catFood.status)
    }

    @Test
    fun dishSoapBoughtTwiceIsNotCandidate() {
        assertTrue(evaluate().none { it.product.id == "dishsoap" })
        val short = engine.shortHistory(MockShopData.products, MockShopData.purchases(referenceDay))
        assertEquals(2, short.single { it.product.id == "dishsoap" }.deliveredPurchases)
    }

    @Test
    fun stillHaveAndUndoRestoresProductAndLogsBothEvents() {
        val feedback = InMemoryReplenishmentFeedbackRepository()
        val events = InMemoryPilotEventRepository()
        val settings = InMemoryDemoSettingsRepository { referenceDay }
        val stillHave = StillHaveUseCase(engine, feedback, events, settings)
        val undo = UndoStillHaveUseCase(feedback, events, settings)

        val milk = evaluate().single { it.product.id == "milk" }
        val result = stillHave(milk)
        assertTrue(
            engine.feed(
                referenceDay,
                MockShopData.products,
                MockShopData.purchases(referenceDay),
                MockShopData.stock,
                feedback.feedback.value
            )
                .none { it.product.id == "milk" },
        )

        undo(milk.product.id, milk.product.name, result.previousFeedback)
        assertTrue(
            engine.feed(
                referenceDay,
                MockShopData.products,
                MockShopData.purchases(referenceDay),
                MockShopData.stock,
                feedback.feedback.value
            )
                .any { it.product.id == "milk" },
        )
        assertEquals(
            listOf(PilotEventType.STILL_HAVE, PilotEventType.UNDO_STILL_HAVE),
            events.events.value.map { it.type },
        )
    }

    @Test
    fun clearForParticipantAndAddCustomProductWorksForInterviewSetup() {
        val catalog = MockCatalogRepository()
        val settings = InMemoryDemoSettingsRepository { referenceDay }
        val stock = InMemoryStockRepository()
        val events = InMemoryPilotEventRepository()
        val purchases = InMemoryPurchaseRepository { referenceDay }
        val feedback = InMemoryReplenishmentFeedbackRepository()
        val cart = InMemoryCartRepository()
        val push = InMemoryPushSubscriptionRepository()
        val controls =
            DemoControlsUseCase(catalog, settings, stock, events, purchases, feedback, cart, push)

        controls.clearFeedForCustomOnly()
        assertTrue(
            engine.feed(
                referenceDay,
                catalog.products,
                purchases.purchases.value,
                stock.stock.value
            ).isEmpty()
        )

        val added = controls.addCustomProduct(
            CustomProductInput(
                name = "Творожный сыр",
                unit = "140 г",
                price = 169,
                intervalDays = 7,
                lastQuantity = 2,
                showInFeedToday = true,
                lastPurchaseDaysAgo = 7,
                inStock = true,
            ),
        )
        val feed = engine.feed(
            referenceDay,
            catalog.products,
            purchases.purchases.value,
            stock.stock.value
        )
        assertEquals(listOf(added.id), feed.map { it.product.id })
        assertEquals(7, feed.single().forecast.intervalDays)
        assertEquals(referenceDay, feed.single().dueDate)
    }

    @Test
    fun checkoutRemovesItemThatRanOutAndThenPlacesOrder() {
        val cart = InMemoryCartRepository()
        val stock = InMemoryStockRepository()
        val purchases = InMemoryPurchaseRepository { referenceDay }
        val events = InMemoryPilotEventRepository()
        val settings = InMemoryDemoSettingsRepository { referenceDay }
        val initialCount = purchases.purchases.value.size
        val placeOrder = PlaceOrderUseCase(
            cart, MockCatalogRepository(), stock, purchases, events, settings,
        )
        cart.add("milk", CartSource.REPLENISHMENT)
        cart.add("bread", CartSource.CATALOG)
        stock.set("milk", 0)

        val first = placeOrder()
        assertIs<OrderResult.ItemsUnavailable>(first)
        assertEquals(listOf("milk"), first.products.map { it.id })
        assertEquals(listOf("bread"), cart.lines.value.map { it.productId })

        assertIs<OrderResult.Placed>(placeOrder())
        assertTrue(cart.lines.value.isEmpty())
        assertEquals(initialCount + 1, purchases.purchases.value.size)
        assertEquals(
            listOf(PilotEventType.OUT_OF_STOCK_AT_CHECKOUT, PilotEventType.ORDER),
            events.events.value.map { it.type },
        )
    }

    @Test
    fun pushSubscriptionDefaultsAndTestPushLogEvents() {
        val catalog = MockCatalogRepository()
        val push = InMemoryPushSubscriptionRepository()
        val events = InMemoryPilotEventRepository()
        val settings = InMemoryDemoSettingsRepository { referenceDay }
        val togglePush = TogglePushSubscriptionUseCase(push, events, settings)
        val received = mutableListOf<Pair<String, String>>()
        val triggerPush = TriggerTestPushUseCase(
            push = push,
            catalog = catalog,
            events = events,
            settings = settings,
            platformNotifier = PlatformPushNotifier { title, body -> received += title to body },
        )

        assertEquals(setOf("milk", "coffee"), push.subscribedProductIds.value)
        val firstPush = triggerPush()
        assertEquals("Ozon Fresh · Пора пополнить", firstPush.title)
        assertEquals(
            "Молоко и кофе, похоже, скоро закончатся — успеем привезти к утру",
            firstPush.body
        )
        assertEquals(1, received.size)

        val enabled = togglePush("bananas", "Бананы спелые")
        assertTrue(enabled)
        assertTrue("bananas" in push.subscribedProductIds.value)
        val disabled = togglePush("coffee", "Кофе в зёрнах арабика")
        assertTrue(!disabled)
        assertEquals(
            listOf(
                PilotEventType.PUSH_SENT,
                PilotEventType.PUSH_SUBSCRIBED,
                PilotEventType.PUSH_UNSUBSCRIBED
            ),
            events.events.value.map { it.type },
        )
    }
}
