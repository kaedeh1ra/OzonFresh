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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.kaed.ozonfresh.domain.model.Day
import ru.kaed.ozonfresh.domain.model.rub
import ru.kaed.ozonfresh.domain.replenishment.ReplenishmentItem
import ru.kaed.ozonfresh.presentation.designsystem.components.Badge
import ru.kaed.ozonfresh.presentation.designsystem.components.CarouselPriceStyle
import ru.kaed.ozonfresh.presentation.designsystem.components.NameWithUnit
import ru.kaed.ozonfresh.presentation.designsystem.components.NavIcon
import ru.kaed.ozonfresh.presentation.designsystem.components.NavIconView
import ru.kaed.ozonfresh.presentation.designsystem.components.ProductImage
import ru.kaed.ozonfresh.presentation.designsystem.components.QuantityStepper
import ru.kaed.ozonfresh.presentation.designsystem.components.ShopSection
import ru.kaed.ozonfresh.presentation.designsystem.theme.FreshColors

private val CARD_WIDTH = 156.dp

/**
 * Блок «Пора пополнить»: чистая секция в стиле Ozon Fresh без цветного свечения.
 * На карточке только 2 действия: «Добавить» и «Ещё есть дома».
 */
@Composable
internal fun ReplenishmentBlock(
    items: List<ReplenishmentItem>,
    today: Day,
    inCart: Map<String, Int>,
    pushSubscribedIds: Set<String>,
    horizontalPadding: Dp,
    onOpen: (String) -> Unit,
    onOpenAll: () -> Unit,
    onAdd: (ReplenishmentItem) -> Unit,
    onQuantityChange: (String, Int) -> Unit,
    onStillHave: (ReplenishmentItem) -> Unit,
    onTogglePush: (ReplenishmentItem) -> Unit,
) {
    ShopSection(contentPadding = 18.dp, bottomPadding = 16.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Пора пополнить",
                style = MaterialTheme.typography.headlineSmall,
                color = FreshColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(FreshColors.Card)
                    .clickable(role = Role.Button, onClickLabel = "Все товары", onClick = onOpenAll)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Все товары →",
                    color = FreshColors.TealText,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            "Знакомые товары, которые могут скоро закончиться",
            style = MaterialTheme.typography.bodyLarge,
            color = FreshColors.Muted,
            modifier = Modifier.padding(horizontal = horizontalPadding).padding(top = 3.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 14.dp),
        ) {
            items(items, key = { it.product.id }) { item ->
                ReplenishmentCard(
                    item = item,
                    today = today,
                    quantity = inCart[item.product.id] ?: 0,
                    pushEnabled = item.product.id in pushSubscribedIds,
                    onOpen = { onOpen(item.product.id) },
                    onAdd = { onAdd(item) },
                    onQuantityChange = { onQuantityChange(item.product.id, it) },
                    onStillHave = { onStillHave(item) },
                    onTogglePush = { onTogglePush(item) },
                )
            }
        }
    }
}

@Composable
private fun ReplenishmentCard(
    item: ReplenishmentItem,
    today: Day,
    quantity: Int,
    pushEnabled: Boolean,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    onQuantityChange: (Int) -> Unit,
    onStillHave: () -> Unit,
    onTogglePush: () -> Unit,
) {
    val product = item.product
    val overdue = item.daysUntilDue(today) <= 0
    val cardShape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .width(CARD_WIDTH)
            .clip(cardShape)
            .background(FreshColors.Surface)
            .border(BorderStroke(1.dp, FreshColors.Line), cardShape)
            .padding(8.dp),
    ) {
        Column(Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpen)) {
            ProductImage(
                emoji = product.emoji,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                shape = RoundedCornerShape(14.dp),
                productId = product.id,
            ) {
                Badge(
                    text = if (overdue) "Пора пополнить" else "Скоро закончится",
                    background = if (overdue) FreshColors.Pink else FreshColors.Teal,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                )
                PushBellChip(
                    enabled = pushEnabled,
                    onClick = onTogglePush,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                )
            }
            Text(
                product.price.rub(),
                style = CarouselPriceStyle.copy(fontSize = 18.sp),
                color = FreshColors.Ink,
                modifier = Modifier.padding(start = 2.dp, top = 8.dp),
            )
            NameWithUnit(
                name = product.name,
                unit = product.unit,
                modifier = Modifier.padding(horizontal = 2.dp).padding(top = 2.dp),
                lines = 2,
                minLines = 2,
            )
            Text(
                "Раз в ${item.forecast.intervalDays} дн.",
                color = FreshColors.TealText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp, top = 3.dp),
            )
        }

        if (quantity == 0) {
            Button(
                onClick = onAdd,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth().height(36.dp),
            ) {
                Text(
                    "Добавить",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp)
                )
            }
        } else {
            QuantityStepper(
                quantity,
                onQuantityChange,
                Modifier.padding(top = 8.dp).fillMaxWidth(),
                height = 36.dp
            )
        }

        Box(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(32.dp)
                .clip(CircleShape)
                .background(FreshColors.Card)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Ещё есть дома",
                    onClick = onStillHave
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Ещё есть дома",
                color = FreshColors.Muted,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PushBellChip(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (enabled) FreshColors.Teal else FreshColors.Surface.copy(alpha = 0.94f)
    val contentColor = if (enabled) FreshColors.White else FreshColors.Muted
    Row(
        modifier = modifier
            .shadow(if (enabled) 4.dp else 2.dp, CircleShape)
            .clip(CircleShape)
            .background(bg)
            .then(
                if (enabled) Modifier else Modifier.border(
                    BorderStroke(1.dp, FreshColors.Line),
                    CircleShape
                ),
            )
            .clickable(
                role = Role.Switch,
                onClickLabel = if (enabled) "Выключить push-напоминание" else "Включить push-напоминание",
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        NavIconView(
            icon = if (enabled) NavIcon.BellFilled else NavIcon.Bell,
            color = contentColor,
            size = 14.dp,
        )
        Text(
            text = "Push",
            color = contentColor,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            fontWeight = if (enabled) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
