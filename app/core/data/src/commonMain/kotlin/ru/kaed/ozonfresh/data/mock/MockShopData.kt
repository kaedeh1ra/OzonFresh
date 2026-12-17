package ru.kaed.ozonfresh.data.mock

import ru.kaed.ozonfresh.domain.model.Category
import ru.kaed.ozonfresh.domain.model.Day
import ru.kaed.ozonfresh.domain.model.Product
import ru.kaed.ozonfresh.domain.model.Purchase
import ru.kaed.ozonfresh.domain.model.PurchaseStatus
import ru.kaed.ozonfresh.domain.model.Stock

/**
 * Моковые данные прототипа: реалистичный базовый каталог Ozon Fresh, остатки по адресу и история
 * покупок, рассчитанная относительно [referenceDay] (системной даты устройства).
 *
 * На [referenceDay] лента «Пора пополнить» показывает 7 базовых товаров (отсортированы по срочности):
 * - кофе в зёрнах (срок −3 дн., возврат 10 дней назад не сбивает прогноз),
 * - бананы (срок −1 дн.), куриное филе (срок −1 дн.),
 * - молоко 3,2% (срок сегодня), хлеб бородинский (срок сегодня),
 * - туалетная бумага (срок +1 дн.), яйца С1 (срок +2 дн.);
 * - корм для кошек в окне (срок −2 дн.), но его нет в наличии — фильтр по остаткам;
 * - средство для посуды доставлено дважды (третий заказ отменён) — в ленту не попадает;
 * - сыр, вода, фарш, макароны и йогурт появляются при листании дней вперёд.
 */
object MockShopData {
    const val ADDRESS = "ул. Садовая, 18, кв. 7"

    val categories = listOf(
        Category("dairy", "Молочное", "🥛"),
        Category("meat", "Мясо и птица", "🍗"),
        Category("bakery", "Хлеб и выпечка", "🍞"),
        Category("fruits", "Овощи и фрукты", "🍎"),
        Category("grocery", "Бакалея", "🍝"),
        Category("drinks", "Вода и напитки", "💧"),
        Category("coffee", "Кофе и чай", "☕"),
        Category("pets", "Для животных", "🐈"),
        Category("household", "Для дома", "🧽"),
    )

    val products = listOf(
        product(
            "milk",
            "Молоко 3,2%",
            "dairy",
            "1 л",
            89,
            "🥛",
            "Пастеризованное цельное молоко от проверенных ферм."
        ),
        product(
            "eggs",
            "Яйца куриные С1",
            "dairy",
            "10 шт",
            119,
            "🥚",
            "Свежие куриные яйца первой категории."
        ),
        product(
            "cheese",
            "Сыр Тильзитер полутвёрдый",
            "dairy",
            "200 г",
            219,
            "🧀",
            "Нежный сливочный сыр с лёгкой пикантностью."
        ),
        product(
            "yogurt",
            "Йогурт греческий 2%",
            "dairy",
            "150 г",
            65,
            "🥣",
            "Натуральный густой йогурт без сахара."
        ),
        product(
            "kefir",
            "Кефир 2,5%",
            "dairy",
            "1 л",
            85,
            "🥛",
            "Кисломолочный напиток на живых заквасках."
        ),
        product(
            "butter",
            "Масло сливочное 82,5%",
            "dairy",
            "200 г",
            199,
            "🧈",
            "Традиционное сладкосливочное масло."
        ),
        product(
            "cottage",
            "Творог рассыпчатый 5%",
            "dairy",
            "300 г",
            139,
            "🫙",
            "Нежный зернёный творог без заменителей молочного жира."
        ),
        product(
            "chicken",
            "Филе грудки цыплёнка охлаждённое",
            "meat",
            "700 г",
            299,
            "🍗",
            "Охлаждённое куриное филе без кожи и костей."
        ),
        product(
            "mince",
            "Фарш домашний охлаждённый",
            "meat",
            "500 г",
            229,
            "🥩",
            "Говядина и свинина, подходит для котлет и пасты."
        ),
        product(
            "bread",
            "Хлеб Бородинский нарезка",
            "bakery",
            "350 г",
            59,
            "🍞",
            "Ржано-пшеничный заварной хлеб с кориандром."
        ),
        product(
            "baguette",
            "Багет французский из пекарни",
            "bakery",
            "250 г",
            69,
            "🥖",
            "Хрустящая корочка и мягкий мякиш."
        ),
        product(
            "croissant",
            "Круассаны сливочные",
            "bakery",
            "4 шт",
            169,
            "🥐",
            "Свежая слоёная выпечка на сливочном масле."
        ),
        product(
            "bananas",
            "Бананы спелые",
            "fruits",
            "1 кг",
            139,
            "🍌",
            "Сладкие отборные бананы, Эквадор."
        ),
        product("apples", "Яблоки Гала", "fruits", "1 кг", 149, "🍎", "Сочные хрустящие яблоки."),
        product(
            "tomatoes",
            "Томаты черри сладкие",
            "fruits",
            "250 г",
            149,
            "🍅",
            "Спелые ароматные черри на ветке."
        ),
        product(
            "cucumbers",
            "Огурцы короткоплодные",
            "fruits",
            "500 г",
            119,
            "🥒",
            "Свежие хрустящие пупырчатые огурцы."
        ),
        product(
            "avocado",
            "Авокадо Хасс спелое",
            "fruits",
            "2 шт",
            229,
            "🥑",
            "Мягкое спелое авокадо, готово к подаче."
        ),
        product(
            "pasta",
            "Спагетти из твёрдых сортов",
            "grocery",
            "500 г",
            99,
            "🍝",
            "Не развариваются, время варки 8 минут."
        ),
        product(
            "buckwheat",
            "Гречка ядрица экстра",
            "grocery",
            "1 кг",
            109,
            "🌾",
            "Чистая отборная гречневая крупа."
        ),
        product(
            "oats",
            "Овсяные хлопья Геркулес",
            "grocery",
            "500 г",
            79,
            "🥣",
            "Крупные хлопья долгой варки для завтрака."
        ),
        product(
            "water",
            "Вода питьевая негазированная",
            "drinks",
            "5 л",
            99,
            "💧",
            "Мягкая артезианская вода для питья и готовки."
        ),
        product(
            "juice",
            "Сок апельсиновый 100%",
            "drinks",
            "1 л",
            169,
            "🧃",
            "Прямой отжим, без добавления сахара."
        ),
        product(
            "coffee",
            "Кофе в зёрнах арабика",
            "coffee",
            "1 кг",
            1290,
            "☕",
            "100% арабика, средняя обжарка, мягкий вкус."
        ),
        product(
            "tea",
            "Чай чёрный крупнолистовой",
            "coffee",
            "100 г",
            219,
            "🍵",
            "Цейлонский байховый чай."
        ),
        product(
            "catfood",
            "Влажный корм для кошек с курицей",
            "pets",
            "12 шт",
            399,
            "🐈",
            "Кусочки в соусе, упаковка 12 паучей."
        ),
        product(
            "litter",
            "Наполнитель древесный для кошек",
            "pets",
            "5 л",
            249,
            "🪵",
            "Натуральные хвойные гранулы, удерживают запах."
        ),
        product(
            "tissue",
            "Туалетная бумага 3 слоя",
            "household",
            "8 рулонов",
            299,
            "🧻",
            "Мягкая трёхслойная бумага из 100% целлюлозы."
        ),
        product(
            "dishsoap",
            "Средство для мытья посуды",
            "household",
            "500 мл",
            149,
            "🧴",
            "Густой гель, легко смывается водой."
        ),
        product(
            "sponges",
            "Губки для посуды",
            "household",
            "5 шт",
            89,
            "🧽",
            "Плотный поролон с мягким абразивным слоем."
        ),
        product(
            "capsules",
            "Капсулы для стирки Color",
            "household",
            "30 шт",
            649,
            "🫧",
            "Эффективная стирка цветного белья при 30 °C."
        ),
    )

    val weeklyHitIds =
        listOf("chicken", "croissant", "avocado", "tomatoes", "juice", "cheese", "apples", "mince")

    /** Товары с включённым push-напоминанием в начальном демо-состоянии (видно оба состояния: вкл/выкл). */
    val defaultPushSubscribedIds: Set<String> = linkedSetOf("milk", "coffee")

    /** Остатки на складе адреса. Корм для кошек закончился. */
    val stock: List<Stock> = products.map { product ->
        Stock(product.id, if (product.id == "catfood") 0 else 12 + product.id.length * 3)
    }

    /** История покупок, рассчитанная относительно [referenceDay], чтобы кандидаты всегда попадали в окно −2…+5 дней. */
    fun purchases(referenceDay: Day): List<Purchase> = buildHistory(referenceDay) {
        // Показаны сегодня (7 товаров, отсортированы по срочности):
        // Кофе: интервал 30 дн., последняя 33 дн. назад → срок −3 дн. (возврат 10 дн. назад игнорируется)
        everyEndingAgo("coffee", lastDaysAgo = 33, stepDays = 30, count = 3)
        atDaysAgo("coffee", 10, status = PurchaseStatus.RETURNED)
        // Бананы: интервал 7 дн., последняя 8 дн. назад → срок −1 дн.
        everyEndingAgo("bananas", lastDaysAgo = 8, stepDays = 7, count = 10)
        // Куриное филе: интервал 5 дн., последняя 6 дн. назад → срок −1 дн.
        everyEndingAgo("chicken", lastDaysAgo = 6, stepDays = 5, count = 8)
        // Молоко: 7 дн./шт. × 2 шт. = 14 дн., последняя 14 дн. назад → срок сегодня
        everyEndingAgo("milk", lastDaysAgo = 14, stepDays = 14, count = 6, quantity = 2)
        // Хлеб: интервал 4 дн., последняя 4 дн. назад → срок сегодня
        everyEndingAgo("bread", lastDaysAgo = 4, stepDays = 4, count = 12)
        // Туалетная бумага: интервал 21 дн., последняя 20 дн. назад → срок +1 дн.
        everyEndingAgo("tissue", lastDaysAgo = 20, stepDays = 21, count = 5)
        // Яйца: интервал 10 дн., последняя 8 дн. назад → срок +2 дн.
        everyEndingAgo("eggs", lastDaysAgo = 8, stepDays = 10, count = 8)

        // В окне, но нет в наличии (фильтр по остаткам):
        everyEndingAgo("catfood", lastDaysAgo = 23, stepDays = 21, count = 4)

        // Появятся при листании дней вперёд:
        everyEndingAgo("cheese", lastDaysAgo = 11, stepDays = 14, count = 4)
        everyEndingAgo("water", lastDaysAgo = 4, stepDays = 8, count = 7, quantity = 2)
        everyEndingAgo("mince", lastDaysAgo = 3, stepDays = 7, count = 5)
        everyEndingAgo("yogurt", lastDaysAgo = 4, stepDays = 8, count = 6, quantity = 4)
        everyEndingAgo("pasta", lastDaysAgo = 13, stepDays = 18, count = 4)
        everyEndingAgo("butter", lastDaysAgo = 15, stepDays = 28, count = 3)
        everyEndingAgo("apples", lastDaysAgo = 11, stepDays = 19, count = 4)
        everyEndingAgo("litter", lastDaysAgo = 16, stepDays = 35, count = 3)
        everyEndingAgo("juice", lastDaysAgo = 6, stepDays = 14, count = 4)

        // Мало доставок (< 3): не попадают в кандидаты
        atDaysAgo("dishsoap", 61, 33)
        atDaysAgo("dishsoap", 19, status = PurchaseStatus.CANCELLED)
        atDaysAgo("kefir", 46, 18)
        atDaysAgo("tomatoes", 21)
        atDaysAgo("capsules", 97, 50)
        atDaysAgo("sponges", 61)
    }

    /** Новинки витрины: подборка «Новинки» на главной. */
    private val NEW_IDS
        get() = setOf(
            "chicken",
            "avocado",
            "cottage",
            "kefir",
            "capsules",
            "oats",
            "butter"
        )

    /** Зачёркнутые цены на витрине: у части хитов, как скидки в приложении. */
    private fun oldPriceOf(id: String): Int? = when (id) {
        "chicken" -> 349
        "croissant" -> 199
        "cheese" -> 259
        "tea" -> 259
        "apples" -> 179
        "yogurt" -> 79
        else -> null
    }

    private fun product(
        id: String,
        name: String,
        category: String,
        unit: String,
        price: Int,
        emoji: String,
        description: String = "",
    ): Product {
        // Оценка и отзывы стабильны для товара: выводятся из id, а не случайны.
        val seed = id.fold(7) { acc, c -> acc * 31 + c.code }.let { if (it < 0) -it else it }
        return Product(
            id, name, category, unit, price, emoji, description,
            rating = 4.6 + (seed % 4) / 10.0,
            reviews = 400 + seed % 25_000,
            oldPrice = oldPriceOf(id),
            isNew = id in NEW_IDS,
        )
    }
}

/** Строки истории по товарам относительно [referenceDay]; покупки в один день получают один номер заказа. */
private class RelativeHistoryBuilder(private val referenceDay: Day) {
    private val lines = mutableListOf<Triple<String, Day, Pair<Int, PurchaseStatus>>>()

    fun atDaysAgo(
        productId: String,
        vararg daysAgo: Int,
        quantity: Int = 1,
        status: PurchaseStatus = PurchaseStatus.DELIVERED,
    ) {
        daysAgo.forEach { ago ->
            lines += Triple(productId, referenceDay - ago, quantity to status)
        }
    }

    fun everyEndingAgo(
        productId: String,
        lastDaysAgo: Int,
        stepDays: Int,
        count: Int,
        quantity: Int = 1,
    ) {
        val lastDay = referenceDay - lastDaysAgo
        for (i in (count - 1) downTo 0) {
            lines += Triple(productId, lastDay - i * stepDays, quantity to PurchaseStatus.DELIVERED)
        }
    }

    fun build(): List<Purchase> {
        val orderIds = lines.map { it.second }.distinct().sorted()
            .withIndex().associate { (index, day) -> day to "FR-${1001 + index}" }
        return lines.map { (productId, day, rest) ->
            Purchase(orderIds.getValue(day), productId, day, rest.first, rest.second)
        }.sortedBy { it.date }
    }
}

private fun buildHistory(
    referenceDay: Day,
    block: RelativeHistoryBuilder.() -> Unit
): List<Purchase> =
    RelativeHistoryBuilder(referenceDay).apply(block).build()
