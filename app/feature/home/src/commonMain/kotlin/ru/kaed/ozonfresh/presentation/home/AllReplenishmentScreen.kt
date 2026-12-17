package ru.kaed.ozonfresh.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.kaed.ozonfresh.domain.model.Day
import ru.kaed.ozonfresh.domain.model.rub
import ru.kaed.ozonfresh.domain.replenishment.ReplenishmentItem
import ru.kaed.ozonfresh.navigation.AppNavigator
import ru.kaed.ozonfresh.navigation.Destinations
import ru.kaed.ozonfresh.presentation.designsystem.components.Badge
import ru.kaed.ozonfresh.presentation.designsystem.components.CarouselPriceStyle
import ru.kaed.ozonfresh.presentation.designsystem.components.FreshSnackbarHost
import ru.kaed.ozonfresh.presentation.designsystem.components.MessageState
import ru.kaed.ozonfresh.presentation.designsystem.components.NameWithUnit
import ru.kaed.ozonfresh.presentation.designsystem.components.NavIcon
import ru.kaed.ozonfresh.presentation.designsystem.components.NavIconView
import ru.kaed.ozonfresh.presentation.designsystem.components.ProductImage
import ru.kaed.ozonfresh.presentation.designsystem.components.QuantityStepper
import ru.kaed.ozonfresh.presentation.designsystem.components.READABLE_WIDTH
import ru.kaed.ozonfresh.presentation.designsystem.components.ScreenHeader
import ru.kaed.ozonfresh.presentation.designsystem.components.ScreenPadding
import ru.kaed.ozonfresh.presentation.designsystem.components.SheetScreen
import ru.kaed.ozonfresh.presentation.designsystem.theme.FreshColors
import ru.kaed.ozonfresh.presentation.home.HomeContract.Effect
import ru.kaed.ozonfresh.presentation.home.HomeContract.Intent
import ru.kaed.ozonfresh.presentation.home.HomeContract.State
import ru.kaed.ozonfresh.presentation.mvi.CollectEffects

@Composable
internal fun AllReplenishmentRoute(navigator: AppNavigator) {
    val viewModel = koinViewModel<HomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is Effect.ShowMessage -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(effect.text)
            }

            is Effect.ShowUndo -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(
                    message = effect.message,
                    actionLabel = "Отменить",
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.onIntent(
                        Intent.UndoStillHave(
                            productId = effect.productId,
                            productName = effect.productName,
                            previousFeedback = effect.previousFeedback,
                        ),
                    )
                }
            }

            is Effect.ShowPushUndo -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(
                    message = effect.message,
                    actionLabel = "Отменить",
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.onIntent(
                        Intent.SetPush(
                            productId = effect.productId,
                            productName = effect.productName,
                            subscribed = effect.previousSubscribed,
                        ),
                    )
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AllReplenishmentScreen(
            state = state,
            onIntent = viewModel::onIntent,
            onOpenProduct = { navigator.push(Destinations.product(it)) },
            onBack = navigator::up,
        )
        FreshSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun AllReplenishmentScreen(
    state: State,
    onIntent: (Intent) -> Unit,
    onOpenProduct: (String) -> Unit,
    onBack: () -> Unit,
) {
    val padding = ScreenPadding
    val today = state.today
    val items = state.visibleFeed

    SheetScreen {
        ScreenHeader("Пора пополнить", onBack)
        if (items.isEmpty() || today == null) {
            MessageState(
                title = "Пока всё пополнено",
                description = "Знакомые товары появятся здесь, когда снова начнут заканчиваться",
            )
            return@SheetScreen
        }
        LazyColumn(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = READABLE_WIDTH),
            contentPadding = PaddingValues(
                start = padding,
                end = padding,
                top = 4.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "subtitle") {
                Text(
                    "Знакомые товары, которые могут скоро закончиться",
                    style = MaterialTheme.typography.bodyLarge,
                    color = FreshColors.Muted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            items(items, key = { it.product.id }) { item ->
                AllReplenishmentRow(
                    item = item,
                    today = today,
                    quantity = state.inCart[item.product.id] ?: 0,
                    pushEnabled = item.product.id in state.pushSubscribedIds,
                    onOpen = { onOpenProduct(item.product.id) },
                    onAdd = { onIntent(Intent.AddFromFeed(item)) },
                    onQuantityChange = { onIntent(Intent.ChangeQuantity(item.product.id, it)) },
                    onTogglePush = {
                        onIntent(
                            Intent.TogglePush(
                                item.product.id,
                                item.product.name
                            )
                        )
                    },
                    onStillHave = { onIntent(Intent.StillHave(item)) },
                    onDismiss = { onIntent(Intent.Dismiss(item)) },
                )
            }
        }
    }
}

@Composable
private fun AllReplenishmentRow(
    item: ReplenishmentItem,
    today: Day,
    quantity: Int,
    pushEnabled: Boolean,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    onQuantityChange: (Int) -> Unit,
    onTogglePush: () -> Unit,
    onStillHave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val product = item.product
    val overdue = item.daysUntilDue(today) <= 0
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FreshColors.Surface)
            .border(BorderStroke(1.dp, FreshColors.Line), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpen),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProductImage(
                emoji = product.emoji,
                modifier = Modifier.size(84.dp),
                emojiSize = 40.sp,
                shape = RoundedCornerShape(14.dp),
                productId = product.id,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Badge(
                        text = if (overdue) "Пора пополнить" else "Скоро закончится",
                        background = if (overdue) FreshColors.Pink else FreshColors.Teal,
                    )
                    Text(
                        "Раз в ${item.forecast.intervalDays} дн.",
                        color = FreshColors.TealText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                NameWithUnit(product.name, product.unit, lines = 2, minLines = 1)
                Text(
                    product.price.rub(),
                    style = CarouselPriceStyle.copy(fontSize = 18.sp),
                    color = FreshColors.Ink,
                )
            }
        }

        if (quantity == 0) {
            Button(
                onClick = onAdd,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth().height(40.dp),
            ) {
                Text("Добавить", style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp))
            }
        } else {
            QuantityStepper(quantity, onQuantityChange, Modifier.fillMaxWidth(), height = 40.dp)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (pushEnabled) FreshColors.TealSoft else FreshColors.Card)
                .clickable(
                    role = Role.Switch,
                    onClickLabel = "Push-напоминание",
                    onClick = onTogglePush,
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NavIconView(
                icon = if (pushEnabled) NavIcon.BellFilled else NavIcon.Bell,
                color = if (pushEnabled) FreshColors.TealText else FreshColors.Muted,
                size = 18.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "Push-напоминание",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = if (pushEnabled) FreshColors.TealText else FreshColors.Ink,
                )
                Text(
                    if (pushEnabled) "Напомним, когда начнёт заканчиваться" else "Нажмите, чтобы получать уведомления",
                    style = MaterialTheme.typography.bodySmall,
                    color = FreshColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = pushEnabled,
                onCheckedChange = { onTogglePush() },
                colors = SwitchDefaults.colors(checkedTrackColor = FreshColors.Teal),
            )
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(FreshColors.Card)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Ещё есть",
                        onClick = onStillHave
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Ещё есть",
                    color = FreshColors.Ink,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            Box(
                Modifier
                    .weight(1.35f)
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(FreshColors.PinkSoft)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Больше не предлагать",
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Больше не предлагать",
                    color = FreshColors.PinkDark,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
