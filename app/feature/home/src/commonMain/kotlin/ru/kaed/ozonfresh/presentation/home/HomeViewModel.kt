package ru.kaed.ozonfresh.presentation.home

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import ru.kaed.ozonfresh.domain.model.formatLong
import ru.kaed.ozonfresh.domain.usecase.replenishment.AddFromFeedUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.DismissReplenishmentUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.ObservePushSubscriptionsUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.ObserveReplenishmentFeedUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.RegisterFeedImpressionUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.StillHaveUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.TogglePushSubscriptionUseCase
import ru.kaed.ozonfresh.domain.usecase.replenishment.UndoStillHaveUseCase
import ru.kaed.ozonfresh.domain.usecase.shop.AddToCartUseCase
import ru.kaed.ozonfresh.domain.usecase.shop.ChangeCartQuantityUseCase
import ru.kaed.ozonfresh.domain.usecase.shop.GetCatalogUseCase
import ru.kaed.ozonfresh.domain.usecase.shop.ObserveCartUseCase
import ru.kaed.ozonfresh.domain.usecase.shop.ObserveTodayUseCase
import ru.kaed.ozonfresh.presentation.home.HomeContract.Effect
import ru.kaed.ozonfresh.presentation.home.HomeContract.Intent
import ru.kaed.ozonfresh.presentation.home.HomeContract.State
import ru.kaed.ozonfresh.presentation.mvi.MviViewModel

class HomeViewModel(
    catalog: GetCatalogUseCase,
    today: ObserveTodayUseCase,
    observeFeed: ObserveReplenishmentFeedUseCase,
    observeCart: ObserveCartUseCase,
    observePushSubscriptions: ObservePushSubscriptionsUseCase,
    private val registerImpression: RegisterFeedImpressionUseCase,
    private val addFromFeed: AddFromFeedUseCase,
    private val stillHave: StillHaveUseCase,
    private val undoStillHave: UndoStillHaveUseCase,
    private val dismissReplenishment: DismissReplenishmentUseCase,
    private val togglePushSubscription: TogglePushSubscriptionUseCase,
    private val addToCart: AddToCartUseCase,
    private val changeQuantity: ChangeCartQuantityUseCase,
) : MviViewModel<State, Intent, Effect>(
    State(
        address = today.address,
        today = today().value,
        categories = catalog.categories,
        products = (catalog.weeklyHits + catalog.products).distinctBy { it.id },
        weeklySale = catalog.products.filter { it.oldPrice != null },
        novelties = catalog.products.filter { it.isNew },
        pushSubscribedIds = observePushSubscriptions().value,
    ),
) {

    init {
        catalog.productsFlow.onEach { allProducts ->
            setState {
                copy(
                    products = (catalog.weeklyHits + allProducts).distinctBy { it.id },
                    weeklySale = allProducts.filter { it.oldPrice != null },
                    novelties = allProducts.filter { it.isNew },
                )
            }
        }.launchIn(viewModelScope)
        today().onEach { setState { copy(today = it) } }.launchIn(viewModelScope)
        observeFeed().onEach { setState { copy(feed = it) } }.launchIn(viewModelScope)
        observeCart().onEach { cart ->
            setState {
                copy(
                    inCart = cart.items.associate { it.product.id to it.quantity },
                    cartTotal = cart.itemsTotal
                )
            }
        }.launchIn(viewModelScope)
        observePushSubscriptions().onEach { ids ->
            setState { copy(pushSubscribedIds = ids) }
        }.launchIn(viewModelScope)
    }

    override fun onIntent(intent: Intent) {
        when (intent) {
            Intent.FeedShown -> currentState.feed?.let(registerImpression::invoke)
            is Intent.AddFromFeed -> addFromFeed(intent.item)
            is Intent.StillHave -> {
                val result = stillHave(intent.item)
                sendEffect(
                    Effect.ShowUndo(
                        message = "Скрыли «${intent.item.product.name}» до ${result.newDue.formatLong()}",
                        productId = intent.item.product.id,
                        productName = intent.item.product.name,
                        previousFeedback = result.previousFeedback,
                    ),
                )
            }

            is Intent.UndoStillHave -> {
                undoStillHave(intent.productId, intent.productName, intent.previousFeedback)
                sendEffect(Effect.ShowMessage("Вернули «${intent.productName}» в ленту"))
            }

            is Intent.Dismiss -> {
                val previous = dismissReplenishment(intent.item)
                sendEffect(
                    Effect.ShowUndo(
                        message = "Больше не будем предлагать «${intent.item.product.name}»",
                        productId = intent.item.product.id,
                        productName = intent.item.product.name,
                        previousFeedback = previous,
                    ),
                )
            }

            is Intent.TogglePush -> {
                val enabled = togglePushSubscription(intent.productId, intent.productName)
                val message = if (enabled) {
                    "Напомним push-уведомлением, когда «${intent.productName}» будет заканчиваться"
                } else {
                    "Уведомления по «${intent.productName}» выключены"
                }
                sendEffect(
                    Effect.ShowPushUndo(
                        message = message,
                        productId = intent.productId,
                        productName = intent.productName,
                        previousSubscribed = !enabled,
                    ),
                )
            }

            is Intent.SetPush -> {
                togglePushSubscription.set(intent.productId, intent.productName, intent.subscribed)
                val message = if (intent.subscribed) {
                    "Вернули push-напоминание для «${intent.productName}»"
                } else {
                    "Уведомления по «${intent.productName}» выключены"
                }
                sendEffect(Effect.ShowMessage(message))
            }

            is Intent.Add -> addToCart(intent.productId)
            is Intent.ChangeQuantity -> changeQuantity(intent.productId, intent.quantity)
            is Intent.NotInPrototype -> sendEffect(Effect.ShowMessage("«${intent.title}» в прототипе не работает"))
        }
    }
}
