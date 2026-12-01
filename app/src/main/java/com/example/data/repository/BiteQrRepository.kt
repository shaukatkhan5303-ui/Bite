package com.example.data.repository

import com.example.data.local.BiteQrDao
import com.example.data.model.CartItemEntity
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderFulfillmentMode
import com.example.data.model.OrderTicketEntity
import com.example.data.model.ShopkeeperAccountEntity
import com.example.data.model.formatPriceCents
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

class BiteQrRepository(private val dao: BiteQrDao) {

    val menuItems: Flow<List<MenuItemEntity>> = dao.observeMenuItems()
    val cartItems: Flow<List<CartItemEntity>> = dao.observeCartItems()
    val orderTickets: Flow<List<OrderTicketEntity>> = dao.observeOrderTickets()
    val shopkeeperAccount: Flow<ShopkeeperAccountEntity?> = dao.observeShopkeeperAccount()

    suspend fun ensureSeeded() {
        if (dao.getMenuItemCount() == 0) {
            dao.insertMenuItems(defaultFastFoodMenu())
        }
    }

    suspend fun addCustomMenuItem(
        name: String,
        description: String,
        category: MenuCategory,
        priceCents: Int,
        calories: Int,
        prepMinutes: Int,
        defaultModifier: String,
        imagePath: String = "",
        skuOverride: String? = null
    ): MenuItemEntity {
        val cleanPrefix = category.skuPrefix
        val randomSuffix = (100..999).random()
        var candidateSku = skuOverride?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
            ?: "$cleanPrefix-$randomSuffix"
        while (dao.getMenuItemBySku(candidateSku) != null) {
            candidateSku = "$cleanPrefix-${(100..999).random()}"
        }

        val entity = MenuItemEntity(
            sku = candidateSku,
            name = name.trim(),
            description = description.trim(),
            category = category.name,
            priceCents = priceCents.coerceAtLeast(100),
            calories = calories.coerceAtLeast(10),
            prepMinutes = prepMinutes.coerceIn(1, 45),
            defaultModifier = defaultModifier.trim().ifEmpty { "Standard" },
            availableModifiers = buildString {
                append(defaultModifier.trim().ifEmpty { "Standard" })
                append("|Large|Extra Sauce|Make It Combo")
            },
            isFeatured = false,
            qrAccentHex = category.accentColor.value.toLong(),
            imagePath = imagePath
        )
        val id = dao.insertMenuItem(entity)
        return entity.copy(id = id)
    }

    suspend fun updateMenuItem(item: MenuItemEntity) {
        dao.updateMenuItem(item)
    }

    suspend fun setMenuItemAvailability(id: Long, isAvailable: Boolean) {
        dao.setMenuItemAvailability(id, isAvailable)
    }

    suspend fun restoreDefaultMenu() {
        val defaults = defaultFastFoodMenu()
        val missing = defaults.filter { dao.getMenuItemBySku(it.sku) == null }
        if (missing.isNotEmpty()) {
            dao.insertMenuItems(missing)
        }
    }

    suspend fun deleteCustomItem(id: Long) {
        dao.deleteMenuItem(id)
    }

    suspend fun addItemToCart(
        item: MenuItemEntity,
        modifier: String = item.defaultModifier,
        quantity: Int = 1,
        tableTag: String = "Counter",
        scannedViaQr: Boolean = false
    ) {
        val cleanMod = modifier.ifBlank { item.defaultModifier }
        val existing = dao.findMatchingCartItem(item.sku, cleanMod, tableTag)
        if (existing != null) {
            dao.updateCartItem(
                existing.copy(
                    quantity = (existing.quantity + quantity).coerceAtMost(99),
                    scannedViaQr = existing.scannedViaQr || scannedViaQr
                )
            )
        } else {
            dao.insertCartItem(
                CartItemEntity(
                    menuItemId = item.id,
                    sku = item.sku,
                    name = item.name,
                    category = item.category,
                    unitPriceCents = item.priceCents,
                    modifier = cleanMod,
                    quantity = quantity.coerceIn(1, 99),
                    tableTag = tableTag,
                    scannedViaQr = scannedViaQr
                )
            )
        }
    }

    suspend fun findMenuItemBySku(sku: String): MenuItemEntity? = dao.getMenuItemBySku(sku)

    suspend fun updateCartQuantity(cartItem: CartItemEntity, delta: Int) {
        val nextQty = cartItem.quantity + delta
        if (nextQty <= 0) {
            dao.deleteCartItem(cartItem.id)
        } else {
            dao.updateCartItem(cartItem.copy(quantity = nextQty.coerceAtMost(99)))
        }
    }

    suspend fun removeCartItem(id: Long) {
        dao.deleteCartItem(id)
    }

    suspend fun clearCart() {
        dao.clearCart()
    }

    suspend fun placeOrder(
        fulfillmentMode: OrderFulfillmentMode,
        tableTag: String
    ): OrderTicketEntity? {
        val currentCart = dao.getCartItemsSnapshot()
        if (currentCart.isEmpty()) return null

        val subtotal = currentCart.sumOf { it.unitPriceCents * it.quantity }
        val tax = (subtotal * 0.05).roundToInt()
        val total = subtotal + tax
        val totalQty = currentCart.sumOf { it.quantity }
        val nextOrderNum = 401 + dao.getOrderCount()
        val ticketNo = "#QB-$nextOrderNum"
        val summary = currentCart.joinToString(" • ") {
            "${it.quantity}x ${it.name} (${it.modifier})"
        }
        val pickupPayload =
            "biteqr://pickup?ticket=${ticketNo.removePrefix("#")}&mode=${fulfillmentMode.shortCode}&tbl=${tableTag.replace(" ", "+")}&total=$total"

        val ticket = OrderTicketEntity(
            ticketNumber = ticketNo,
            itemsSummary = summary,
            itemCount = totalQty,
            totalCents = total,
            fulfillmentMode = fulfillmentMode.name,
            tableTag = tableTag,
            status = "Preparing",
            pickupQrPayload = pickupPayload
        )
        val id = dao.insertOrderTicket(ticket)
        dao.clearCart()
        return ticket.copy(id = id)
    }

    suspend fun advanceOrderStatus(ticket: OrderTicketEntity) {
        val nextStatus = when (ticket.status) {
            "Preparing" -> "Ready"
            "Ready" -> "Completed"
            else -> "Preparing"
        }
        dao.updateOrderStatus(ticket.id, nextStatus)
    }

    suspend fun setOrderStatus(ticketId: Long, status: String) {
        dao.updateOrderStatus(ticketId, status)
    }

    suspend fun deleteOrderTicket(ticketId: Long) {
        dao.deleteOrderTicket(ticketId)
    }

    suspend fun clearCompletedOrders() {
        dao.clearCompletedOrders()
    }

    suspend fun saveShopkeeperAccount(account: ShopkeeperAccountEntity) {
        dao.upsertShopkeeperAccount(
            account.copy(
                id = 1,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    companion object {
        fun defaultFastFoodMenu(): List<MenuItemEntity> = listOf(
            MenuItemEntity(
                sku = "BRG-101",
                name = "Double Smash Burger",
                description = "Two seared patties, melted cheddar, house burger sauce, crisp pickles on toasted brioche.",
                category = MenuCategory.BURGERS.name,
                priceCents = 19900,
                calories = 780,
                prepMinutes = 5,
                defaultModifier = "Classic",
                availableModifiers = "Classic|Extra Cheese|No Pickles|Triple Patty",
                isFeatured = true,
                qrAccentHex = 0xFFD9381E
            ),
            MenuItemEntity(
                sku = "BRG-102",
                name = "Smoky Bacon BBQ Melt",
                description = "Smoked strips, crispy onion rings, aged cheddar, smoky bourbon BBQ glaze.",
                category = MenuCategory.BURGERS.name,
                priceCents = 24900,
                calories = 860,
                prepMinutes = 6,
                defaultModifier = "Standard",
                availableModifiers = "Standard|Extra Crispy|Jalapeño Kick|Double Cheese",
                isFeatured = true,
                qrAccentHex = 0xFFD9381E
            ),
            MenuItemEntity(
                sku = "BRG-103",
                name = "Truffle Mushroom Swiss",
                description = "Roasted cremini mushrooms, double Swiss cheese, black pepper garlic aioli.",
                category = MenuCategory.BURGERS.name,
                priceCents = 22900,
                calories = 710,
                prepMinutes = 6,
                defaultModifier = "Standard",
                availableModifiers = "Standard|Extra Swiss|Caramelized Onions|Double Patty",
                isFeatured = false,
                qrAccentHex = 0xFFD9381E
            ),
            MenuItemEntity(
                sku = "BRG-104",
                name = "Plant-Powered Crunch",
                description = "Char-grilled veggie patty, smashed avocado, pickled red onions, herb mayo.",
                category = MenuCategory.BURGERS.name,
                priceCents = 17900,
                calories = 590,
                prepMinutes = 5,
                defaultModifier = "Standard",
                availableModifiers = "Standard|Vegan Cheese|Extra Avocado|Spicy Mayo",
                isFeatured = false,
                qrAccentHex = 0xFFD9381E
            ),
            MenuItemEntity(
                sku = "CHK-201",
                name = "Nashville Hot Crispy",
                description = "Buttermilk fried chicken fillet, spicy chili glaze, crunchy slaw, butter bun.",
                category = MenuCategory.CHICKEN.name,
                priceCents = 18900,
                calories = 690,
                prepMinutes = 5,
                defaultModifier = "Medium Heat",
                availableModifiers = "Mild|Medium Heat|Extra Hot|Extra Pickles",
                isFeatured = true,
                qrAccentHex = 0xFFE07A00
            ),
            MenuItemEntity(
                sku = "CHK-202",
                name = "Honey Butter Tenders (5pc)",
                description = "Crispy hand-breaded chicken tenders drizzled with warm whipped honey butter.",
                category = MenuCategory.CHICKEN.name,
                priceCents = 16900,
                calories = 620,
                prepMinutes = 4,
                defaultModifier = "Honey Mustard",
                availableModifiers = "Honey Mustard|Ranch Dip|Spicy Buffalo|BBQ Dip",
                isFeatured = false,
                qrAccentHex = 0xFFE07A00
            ),
            MenuItemEntity(
                sku = "SID-301",
                name = "Loaded Cheddar Waffle Fries",
                description = "Crisp lattice-cut fries topped with warm cheddar queso, scallions, and herbs.",
                category = MenuCategory.SIDES.name,
                priceCents = 11900,
                calories = 540,
                prepMinutes = 3,
                defaultModifier = "Regular",
                availableModifiers = "Regular|Large Share|Extra Queso|Peri-Peri Spice",
                isFeatured = true,
                qrAccentHex = 0xFFC98A00
            ),
            MenuItemEntity(
                sku = "SID-302",
                name = "Garlic Parmesan Tots",
                description = "Golden potato tots tossed hot in roasted garlic butter and aged parmesan.",
                category = MenuCategory.SIDES.name,
                priceCents = 9900,
                calories = 430,
                prepMinutes = 3,
                defaultModifier = "Regular",
                availableModifiers = "Regular|Large|Peri-Peri Dust|Side Queso",
                isFeatured = false,
                qrAccentHex = 0xFFC98A00
            ),
            MenuItemEntity(
                sku = "SHK-401",
                name = "Salted Caramel Pretzel Shake",
                description = "Hand-spun vanilla custard blended with salted caramel swirl and pretzel crunch.",
                category = MenuCategory.SHAKES.name,
                priceCents = 14900,
                calories = 580,
                prepMinutes = 2,
                defaultModifier = "16oz Regular",
                availableModifiers = "16oz Regular|22oz Large|Extra Whip|No Pretzels",
                isFeatured = false,
                qrAccentHex = 0xFF007B83
            ),
            MenuItemEntity(
                sku = "SHK-402",
                name = "Berry Lemonade Fizz",
                description = "Fresh-pressed lemonade muddled with crushed blackberries and sparkling ice.",
                category = MenuCategory.SHAKES.name,
                priceCents = 8900,
                calories = 190,
                prepMinutes = 1,
                defaultModifier = "Regular Ice",
                availableModifiers = "Regular Ice|Light Ice|22oz Large|Extra Mint",
                isFeatured = false,
                qrAccentHex = 0xFF007B83
            ),
            MenuItemEntity(
                sku = "CMB-501",
                name = "Smash & Shake Box",
                description = "Double Smash Burger + Seasoned Waffle Fries + Hand-Spun Craft Shake.",
                category = MenuCategory.COMBOS.name,
                priceCents = 34900,
                calories = 1290,
                prepMinutes = 6,
                defaultModifier = "Caramel Shake",
                availableModifiers = "Caramel Shake|Berry Fizz|Large Fries|Extra Cheese",
                isFeatured = true,
                qrAccentHex = 0xFF2B7A3D
            ),
            MenuItemEntity(
                sku = "CMB-502",
                name = "Crispy Chicken Feast",
                description = "Nashville Hot Crispy Sandwich + Loaded Waffle Fries + Berry Lemonade Fizz.",
                category = MenuCategory.COMBOS.name,
                priceCents = 32900,
                calories = 1180,
                prepMinutes = 6,
                defaultModifier = "Medium Heat",
                availableModifiers = "Mild Combo|Medium Heat|Extra Hot|Upgrade Shake",
                isFeatured = false,
                qrAccentHex = 0xFF2B7A3D
            )
        )
    }
}
