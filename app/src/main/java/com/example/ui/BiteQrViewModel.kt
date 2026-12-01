package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BiteQrDatabase
import com.example.data.local.ProfilePhotoStorage
import com.example.data.model.CartItemEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderFulfillmentMode
import com.example.data.model.OrderTicketEntity
import com.example.data.model.QrStyleTint
import com.example.data.model.ShopkeeperAccountEntity
import com.example.data.repository.BiteQrRepository
import com.example.qr.ParsedQrResult
import com.example.qr.QrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScanFeedback(
    val title: String,
    val subtitle: String,
    val isSuccess: Boolean,
    val rawPayload: String
)

data class BiteQrUiState(
    val allMenuItems: List<MenuItemEntity> = emptyList(),
    val filteredMenuItems: List<MenuItemEntity> = emptyList(),
    val selectedCategory: MenuCategory = MenuCategory.ALL,
    val searchQuery: String = "",
    val activeTableTag: String = "Counter",
    val qrStyleTint: QrStyleTint = QrStyleTint.OBSIDIAN,
    val cartItems: List<CartItemEntity> = emptyList(),
    val orderTickets: List<OrderTicketEntity> = emptyList(),
    val fulfillmentMode: OrderFulfillmentMode = OrderFulfillmentMode.DINE_IN,
    val selectedQrItem: MenuItemEntity? = null,
    val editingMenuItem: MenuItemEntity? = null,
    val showAddMenuItemSheet: Boolean = false,
    val latestScanFeedback: ScanFeedback? = null,
    val latestPlacedTicket: OrderTicketEntity? = null,
    val shopkeeperAccount: ShopkeeperAccountEntity? = null
) {
    val totalCartItems: Int
        get() = cartItems.sumOf { it.quantity }

    val cartSubtotalCents: Int
        get() = cartItems.sumOf { it.unitPriceCents * it.quantity }

    val cartTaxCents: Int
        get() = kotlin.math.round(cartSubtotalCents * 0.05).toInt()

    val cartTotalCents: Int
        get() = cartSubtotalCents + cartTaxCents

    val currencyOption: CurrencyOption
        get() = shopkeeperAccount?.currencyOption ?: CurrencyOption.INR

    val activeKitchenOrdersCount: Int
        get() = orderTickets.count { it.status == "Preparing" || it.status == "Ready" }

    val preparingOrdersCount: Int
        get() = orderTickets.count { it.status == "Preparing" }

    val readyOrdersCount: Int
        get() = orderTickets.count { it.status == "Ready" }

    val totalRevenueCents: Int
        get() = orderTickets.sumOf { it.totalCents }

    val inStockMenuCount: Int
        get() = allMenuItems.count { it.isAvailable }
}

class BiteQrViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BiteQrRepository = BiteQrRepository(
        BiteQrDatabase.getInstance(application).biteQrDao()
    )

    private val selectedCategory = MutableStateFlow(MenuCategory.ALL)
    private val searchQuery = MutableStateFlow("")
    private val activeTableTag = MutableStateFlow("Counter")
    private val qrStyleTint = MutableStateFlow(QrStyleTint.OBSIDIAN)
    private val fulfillmentMode = MutableStateFlow(OrderFulfillmentMode.DINE_IN)
    private val selectedQrItem = MutableStateFlow<MenuItemEntity?>(null)
    private val editingMenuItem = MutableStateFlow<MenuItemEntity?>(null)
    private val showAddMenuItemSheet = MutableStateFlow(false)
    private val latestScanFeedback = MutableStateFlow<ScanFeedback?>(null)
    private val latestPlacedTicket = MutableStateFlow<OrderTicketEntity?>(null)

    private data class FilterState(
        val category: MenuCategory,
        val query: String,
        val tableTag: String,
        val qrTint: QrStyleTint,
        val fulfillment: OrderFulfillmentMode
    )

    private val filterFlow = combine(
        selectedCategory,
        searchQuery,
        activeTableTag,
        qrStyleTint,
        fulfillmentMode
    ) { category, query, table, tint, fulfillment ->
        FilterState(category, query, table, tint, fulfillment)
    }

    private val modalFlow = combine(
        selectedQrItem,
        editingMenuItem,
        showAddMenuItemSheet,
        latestScanFeedback,
        latestPlacedTicket
    ) { qrItem, editItem, showAdd, scanFeedback, placedTicket ->
        ModalState(qrItem, editItem, showAdd, scanFeedback, placedTicket)
    }

    private data class StoreSnapshot(
        val menu: List<MenuItemEntity>,
        val cart: List<CartItemEntity>,
        val tickets: List<OrderTicketEntity>,
        val account: ShopkeeperAccountEntity?
    )

    private val storeFlow = combine(
        repository.menuItems,
        repository.cartItems,
        repository.orderTickets,
        repository.shopkeeperAccount
    ) { menu, cart, tickets, account ->
        StoreSnapshot(menu, cart, tickets, account)
    }

    val uiState: StateFlow<BiteQrUiState> = combine(
        storeFlow,
        filterFlow,
        modalFlow
    ) { store, filters, modals ->
        val trimmedQuery = filters.query.trim().lowercase()
        val filtered = store.menu.filter { item ->
            val categoryMatch = filters.category == MenuCategory.ALL ||
                item.categoryEnum == filters.category
            val queryMatch = trimmedQuery.isEmpty() ||
                item.name.lowercase().contains(trimmedQuery) ||
                item.sku.lowercase().contains(trimmedQuery) ||
                item.description.lowercase().contains(trimmedQuery)
            categoryMatch && queryMatch
        }

        BiteQrUiState(
            allMenuItems = store.menu,
            filteredMenuItems = filtered,
            selectedCategory = filters.category,
            searchQuery = filters.query,
            activeTableTag = filters.tableTag,
            qrStyleTint = filters.qrTint,
            cartItems = store.cart,
            orderTickets = store.tickets,
            fulfillmentMode = filters.fulfillment,
            selectedQrItem = modals.selectedQrItem,
            editingMenuItem = modals.editingMenuItem,
            showAddMenuItemSheet = modals.showAddMenuItemSheet,
            latestScanFeedback = modals.latestScanFeedback,
            latestPlacedTicket = modals.latestPlacedTicket,
            shopkeeperAccount = store.account
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BiteQrUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectCategory(category: MenuCategory) {
        selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectTableTag(tag: String) {
        activeTableTag.value = tag
    }

    fun selectQrTint(tint: QrStyleTint) {
        qrStyleTint.value = tint
    }

    fun selectFulfillmentMode(mode: OrderFulfillmentMode) {
        fulfillmentMode.value = mode
    }

    fun openQrPass(item: MenuItemEntity) {
        selectedQrItem.value = item
    }

    fun closeQrPass() {
        selectedQrItem.value = null
    }

    fun openEditMenuItem(item: MenuItemEntity) {
        editingMenuItem.value = item
    }

    fun closeEditMenuItem() {
        editingMenuItem.value = null
    }

    fun setAddMenuItemSheetVisible(visible: Boolean) {
        showAddMenuItemSheet.value = visible
    }

    fun dismissScanFeedback() {
        latestScanFeedback.value = null
    }

    fun dismissPlacedTicketBanner() {
        latestPlacedTicket.value = null
    }

    fun quickAddToCart(
        item: MenuItemEntity,
        modifier: String = item.defaultModifier,
        quantity: Int = 1,
        scannedViaQr: Boolean = false
    ) {
        if (!item.isAvailable) return
        viewModelScope.launch {
            repository.addItemToCart(
                item = item,
                modifier = modifier,
                quantity = quantity,
                tableTag = activeTableTag.value,
                scannedViaQr = scannedViaQr
            )
        }
    }

    fun addCustomMenuItem(
        name: String,
        description: String,
        category: MenuCategory,
        priceCents: Int,
        calories: Int,
        prepMinutes: Int,
        defaultModifier: String,
        imageUri: Uri? = null
    ) {
        viewModelScope.launch {
            val savedPhotoPath = withContext(Dispatchers.IO) {
                if (imageUri != null) {
                    ProfilePhotoStorage.saveMenuItemPhoto(getApplication(), imageUri).orEmpty()
                } else {
                    ""
                }
            }
            val created = repository.addCustomMenuItem(
                name = name,
                description = description,
                category = category,
                priceCents = priceCents,
                calories = calories,
                prepMinutes = prepMinutes,
                defaultModifier = defaultModifier,
                imagePath = savedPhotoPath
            )
            showAddMenuItemSheet.value = false
            selectedQrItem.value = created
        }
    }

    fun deleteCustomMenuItem(item: MenuItemEntity) {
        viewModelScope.launch {
            if (selectedQrItem.value?.id == item.id) {
                selectedQrItem.value = null
            }
            if (editingMenuItem.value?.id == item.id) {
                editingMenuItem.value = null
            }
            if (item.imagePath.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    ProfilePhotoStorage.deleteProfilePhoto(item.imagePath)
                }
            }
            repository.deleteCustomItem(item.id)
        }
    }

    fun saveEditedMenuItem(
        original: MenuItemEntity,
        name: String,
        description: String,
        category: MenuCategory,
        priceCents: Int,
        calories: Int,
        prepMinutes: Int,
        defaultModifier: String,
        isAvailable: Boolean,
        newImageUri: Uri? = null,
        removeExistingImage: Boolean = false
    ) {
        viewModelScope.launch {
            val cleanMod = defaultModifier.trim().ifEmpty { "Standard" }
            val currentMods = original.modifierList().toMutableList()
            if (currentMods.none { it.equals(cleanMod, ignoreCase = true) }) {
                currentMods.add(0, cleanMod)
            }
            val resolvedImagePath = withContext(Dispatchers.IO) {
                when {
                    newImageUri != null -> {
                        val saved = ProfilePhotoStorage.saveMenuItemPhoto(getApplication(), newImageUri)
                        if (saved != null && original.imagePath.isNotBlank() && original.imagePath != saved) {
                            ProfilePhotoStorage.deleteProfilePhoto(original.imagePath)
                        }
                        saved ?: original.imagePath
                    }
                    removeExistingImage -> {
                        ProfilePhotoStorage.deleteProfilePhoto(original.imagePath)
                        ""
                    }
                    else -> original.imagePath
                }
            }
            repository.updateMenuItem(
                original.copy(
                    name = name.trim(),
                    description = description.trim(),
                    category = category.name,
                    priceCents = priceCents.coerceAtLeast(100),
                    calories = calories.coerceAtLeast(10),
                    prepMinutes = prepMinutes.coerceIn(1, 45),
                    defaultModifier = cleanMod,
                    availableModifiers = currentMods.joinToString("|"),
                    isAvailable = isAvailable,
                    qrAccentHex = category.accentColor.value.toLong(),
                    imagePath = resolvedImagePath
                )
            )
            editingMenuItem.value = null
        }
    }

    fun toggleItemAvailability(item: MenuItemEntity) {
        viewModelScope.launch {
            repository.setMenuItemAvailability(item.id, !item.isAvailable)
        }
    }

    fun restoreDefaultMenu() {
        viewModelScope.launch {
            repository.restoreDefaultMenu()
        }
    }

    fun updateCartQuantity(item: CartItemEntity, delta: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(item, delta)
        }
    }

    fun removeCartItem(item: CartItemEntity) {
        viewModelScope.launch {
            repository.removeCartItem(item.id)
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart()
        }
    }

    fun placeExpressOrder() {
        viewModelScope.launch {
            val ticket = repository.placeOrder(
                fulfillmentMode = fulfillmentMode.value,
                tableTag = activeTableTag.value
            )
            if (ticket != null) {
                latestPlacedTicket.value = ticket
            }
        }
    }

    fun advanceOrderStatus(ticket: OrderTicketEntity) {
        viewModelScope.launch {
            repository.advanceOrderStatus(ticket)
        }
    }

    fun setOrderStatus(ticket: OrderTicketEntity, status: String) {
        viewModelScope.launch {
            repository.setOrderStatus(ticket.id, status)
        }
    }

    fun deleteOrderTicket(ticket: OrderTicketEntity) {
        viewModelScope.launch {
            repository.deleteOrderTicket(ticket.id)
        }
    }

    fun clearCompletedOrders() {
        viewModelScope.launch {
            repository.clearCompletedOrders()
        }
    }

    fun saveShopkeeperAccount(
        shopName: String,
        ownerName: String,
        phoneNumber: String,
        identityNumber: String,
        email: String,
        address: String,
        newPhotoUri: Uri?,
        removeExistingPhoto: Boolean,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val existing = uiState.value.shopkeeperAccount
            val currentPath = existing?.profilePhotoPath.orEmpty()
            val resolvedPhotoPath = withContext(Dispatchers.IO) {
                when {
                    newPhotoUri != null -> {
                        ProfilePhotoStorage.saveProfilePhoto(getApplication(), newPhotoUri) ?: currentPath
                    }
                    removeExistingPhoto -> {
                        ProfilePhotoStorage.deleteProfilePhoto(currentPath)
                        ""
                    }
                    else -> currentPath
                }
            }
            val base = existing ?: ShopkeeperAccountEntity(id = 1)
            repository.saveShopkeeperAccount(
                base.copy(
                    id = 1,
                    shopName = shopName.trim(),
                    ownerName = ownerName.trim(),
                    phoneNumber = phoneNumber.trim(),
                    identityNumber = identityNumber.trim(),
                    email = email.trim(),
                    address = address.trim(),
                    profilePhotoPath = resolvedPhotoPath
                )
            )
            onSaved()
        }
    }

    fun selectCurrencyOption(currency: CurrencyOption) {
        viewModelScope.launch {
            val existing = uiState.value.shopkeeperAccount ?: ShopkeeperAccountEntity(id = 1)
            repository.saveShopkeeperAccount(
                existing.copy(
                    id = 1,
                    currencyCode = currency.code
                )
            )
        }
    }

    fun saveFoodCartCustomization(
        cartName: String,
        tagline: String,
        newPhotoUri: Uri?,
        removeExistingPhoto: Boolean,
        currency: CurrencyOption,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val existing = uiState.value.shopkeeperAccount ?: ShopkeeperAccountEntity(id = 1)
            val currentCartPhoto = existing.foodCartPhotoPath
            val resolvedCartPhoto = withContext(Dispatchers.IO) {
                when {
                    newPhotoUri != null -> {
                        ProfilePhotoStorage.saveFoodCartPhoto(getApplication(), newPhotoUri) ?: currentCartPhoto
                    }
                    removeExistingPhoto -> {
                        ProfilePhotoStorage.deleteProfilePhoto(currentCartPhoto)
                        ""
                    }
                    else -> currentCartPhoto
                }
            }
            repository.saveShopkeeperAccount(
                existing.copy(
                    id = 1,
                    shopName = cartName.trim(),
                    foodCartTagline = tagline.trim(),
                    foodCartPhotoPath = resolvedCartPhoto,
                    currencyCode = currency.code
                )
            )
            onSaved()
        }
    }

    fun processScannedQrPayload(rawText: String) {
        viewModelScope.launch {
            when (val parsed = QrEngine.parseOrderQr(rawText)) {
                is ParsedQrResult.MenuItemOrder -> {
                    val matchedItem = repository.findMenuItemBySku(parsed.sku)
                    if (matchedItem != null && !matchedItem.isAvailable) {
                        latestScanFeedback.value = ScanFeedback(
                            title = "${matchedItem.name} is Sold Out",
                            subtitle = "Marked unavailable by the shopkeeper. Check the menu for other items.",
                            isSuccess = false,
                            rawPayload = parsed.rawUri
                        )
                    } else if (matchedItem != null) {
                        val effectiveMod = parsed.modifier.ifBlank { matchedItem.defaultModifier }
                        repository.addItemToCart(
                            item = matchedItem,
                            modifier = effectiveMod,
                            quantity = parsed.quantity,
                            tableTag = parsed.tableTag,
                            scannedViaQr = true
                        )
                        activeTableTag.value = parsed.tableTag
                        latestScanFeedback.value = ScanFeedback(
                            title = "Added ${parsed.quantity}x ${matchedItem.name}",
                            subtitle = "$effectiveMod • ${parsed.tableTag} • SKU ${matchedItem.sku}",
                            isSuccess = true,
                            rawPayload = parsed.rawUri
                        )
                    } else {
                        latestScanFeedback.value = ScanFeedback(
                            title = "Menu SKU Not Found",
                            subtitle = "Code referenced SKU ${parsed.sku}, which is not in the active menu.",
                            isSuccess = false,
                            rawPayload = parsed.rawUri
                        )
                    }
                }
                is ParsedQrResult.CartBundle -> {
                    var addedCount = 0
                    var skippedSoldOut = 0
                    for (entry in parsed.items) {
                        val matchedItem = repository.findMenuItemBySku(entry.sku)
                        if (matchedItem != null && matchedItem.isAvailable) {
                            repository.addItemToCart(
                                item = matchedItem,
                                modifier = entry.modifier.ifBlank { matchedItem.defaultModifier },
                                quantity = entry.quantity,
                                tableTag = parsed.tableTag,
                                scannedViaQr = true
                            )
                            addedCount += entry.quantity
                        } else if (matchedItem != null && !matchedItem.isAvailable) {
                            skippedSoldOut++
                        }
                    }
                    activeTableTag.value = parsed.tableTag
                    latestScanFeedback.value = if (addedCount > 0) {
                        val soldOutNote = if (skippedSoldOut > 0) " ($skippedSoldOut sold out skipped)" else ""
                        ScanFeedback(
                            title = "Loaded $addedCount Item(s) from Cart QR",
                            subtitle = "${parsed.tableTag} • ${parsed.items.size} menu line(s)$soldOutNote",
                            isSuccess = true,
                            rawPayload = parsed.rawUri
                        )
                    } else {
                        ScanFeedback(
                            title = "Cart QR Items Unavailable",
                            subtitle = "None of the SKUs in this Cart QR could be added.",
                            isSuccess = false,
                            rawPayload = parsed.rawUri
                        )
                    }
                }
                is ParsedQrResult.PickupTicket -> {
                    latestScanFeedback.value = ScanFeedback(
                        title = "Pickup Ticket ${parsed.ticketNumber}",
                        subtitle = "Verified ${parsed.mode} order for ${parsed.tableTag}.",
                        isSuccess = true,
                        rawPayload = parsed.rawUri
                    )
                }
                is ParsedQrResult.ExternalText -> {
                    latestScanFeedback.value = ScanFeedback(
                        title = "Non-Bite QR Code Detected",
                        subtitle = parsed.rawText.take(80),
                        isSuccess = false,
                        rawPayload = parsed.rawText
                    )
                }
            }
        }
    }

    fun decodePhotoQrBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.Default) {
                QrEngine.decodeQrFromBitmap(bitmap)
            }
            if (decoded != null) {
                processScannedQrPayload(decoded)
            } else {
                latestScanFeedback.value = ScanFeedback(
                    title = "No QR Code Found",
                    subtitle = "Try a clearer, well-lit image containing a Bite menu code.",
                    isSuccess = false,
                    rawPayload = ""
                )
            }
        }
    }

    private data class ModalState(
        val selectedQrItem: MenuItemEntity?,
        val editingMenuItem: MenuItemEntity?,
        val showAddMenuItemSheet: Boolean,
        val latestScanFeedback: ScanFeedback?,
        val latestPlacedTicket: OrderTicketEntity?
    )

    companion object {
        val TABLE_OPTIONS = listOf(
            "Counter",
            "Table 01",
            "Table 02",
            "Table 03",
            "Table 04",
            "Table 05",
            "Table 06",
            "Drive-Thru"
        )
    }
}
