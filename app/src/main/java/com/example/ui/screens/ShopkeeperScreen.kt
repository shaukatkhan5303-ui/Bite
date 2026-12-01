package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurrencyOption
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderFulfillmentMode
import com.example.data.model.OrderTicketEntity
import com.example.data.model.QrStyleTint
import com.example.data.model.formatPriceCents
import com.example.qr.QrEngine
import com.example.ui.BiteQrUiState
import com.example.ui.BiteQrViewModel
import com.example.ui.components.FoodPhotoImage
import com.example.ui.components.QrCodeCanvas
import com.example.ui.components.ShopkeeperAvatar
import com.example.ui.components.categoryDrawableRes

private enum class ShopkeeperTab(val label: String) {
    KITCHEN("Kitchen"),
    CATALOG("Food Menu"),
    STATION("Customize")
}

@Composable
fun ShopkeeperScreen(
    uiState: BiteQrUiState,
    onSetOrderStatus: (OrderTicketEntity, String) -> Unit,
    onDeleteOrderTicket: (OrderTicketEntity) -> Unit,
    onClearCompletedOrders: () -> Unit,
    onToggleItemAvailability: (MenuItemEntity) -> Unit,
    onEditMenuItem: (MenuItemEntity) -> Unit,
    onDeleteMenuItem: (MenuItemEntity) -> Unit,
    onOpenQrPass: (MenuItemEntity) -> Unit,
    onAddNewItem: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onSelectTableTag: (String) -> Unit,
    onSelectQrTint: (QrStyleTint) -> Unit,
    onSelectCurrency: (CurrencyOption) -> Unit,
    onSaveFoodCartCustomization: (
        cartName: String,
        tagline: String,
        newPhotoUri: Uri?,
        removePhoto: Boolean,
        currency: CurrencyOption
    ) -> Unit,
    onOpenQrSheet: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(ShopkeeperTab.KITCHEN) }
    var orderStatusFilter by rememberSaveable { mutableStateOf("All") }
    var catalogQuery by rememberSaveable { mutableStateOf("") }

    val filteredTickets = remember(uiState.orderTickets, orderStatusFilter) {
        if (orderStatusFilter == "All") {
            uiState.orderTickets
        } else {
            uiState.orderTickets.filter { it.status == orderStatusFilter }
        }
    }

    val filteredCatalog = remember(uiState.allMenuItems, catalogQuery) {
        val q = catalogQuery.trim().lowercase()
        if (q.isEmpty()) {
            uiState.allMenuItems
        } else {
            uiState.allMenuItems.filter {
                it.name.lowercase().contains(q) ||
                    it.sku.lowercase().contains(q) ||
                    it.categoryEnum.displayName.lowercase().contains(q)
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("shopkeeper_screen_list")
    ) {
        // Shopkeeper Header Banner & KPI Strip
        item {
            ShopkeeperHeaderCard(
                uiState = uiState,
                onOpenAccount = onOpenAccount
            )
        }

        // Sub-section Switcher (Kitchen Queue / Menu & Stock / Counter & QR)
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shopkeeper_tab_row")
            ) {
                ShopkeeperTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ShopkeeperTab.entries.size
                        ),
                        modifier = Modifier.testTag("shopkeeper_subtab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            ShopkeeperTab.KITCHEN -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live Kitchen Tickets",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (uiState.orderTickets.any { it.status == "Completed" }) {
                            TextButton(
                                onClick = onClearCompletedOrders,
                                modifier = Modifier.testTag("clear_completed_orders_button")
                            ) {
                                Text("Clear Completed")
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All", "Preparing", "Ready", "Completed").forEach { filter ->
                            val count = if (filter == "All") {
                                uiState.orderTickets.size
                            } else {
                                uiState.orderTickets.count { it.status == filter }
                            }
                            FilterChip(
                                selected = orderStatusFilter == filter,
                                onClick = { orderStatusFilter = filter },
                                label = { Text("$filter ($count)") },
                                modifier = Modifier.testTag("kds_filter_${filter.lowercase()}")
                            )
                        }
                    }
                }

                if (filteredTickets.isEmpty()) {
                    item {
                        ShopkeeperEmptyStateCard(
                            icon = Icons.Default.Kitchen,
                            title = if (orderStatusFilter == "All") "No Orders in Kitchen Yet" else "No $orderStatusFilter Orders",
                            subtitle = "Orders placed from customer QR scans or the Express Order tray appear here immediately for preparation and pickup."
                        )
                    }
                } else {
                    items(
                        items = filteredTickets,
                        key = { "kds_${it.id}" }
                    ) { ticket ->
                        ShopkeeperKitchenTicketCard(
                            ticket = ticket,
                            currencyOption = uiState.currencyOption,
                            onMarkPreparing = { onSetOrderStatus(ticket, "Preparing") },
                            onMarkReady = { onSetOrderStatus(ticket, "Ready") },
                            onMarkCompleted = { onSetOrderStatus(ticket, "Completed") },
                            onDeleteTicket = { onDeleteOrderTicket(ticket) }
                        )
                    }
                }
            }

            ShopkeeperTab.CATALOG -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onAddNewItem,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("shopkeeper_add_item_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Menu Item + QR")
                        }
                        OutlinedButton(
                            onClick = onRestoreDefaults,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("shopkeeper_restore_defaults_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = catalogQuery,
                        onValueChange = { catalogQuery = it },
                        placeholder = { Text("Filter SKUs, burgers, drinks…") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Filter catalog")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shopkeeper_catalog_search")
                    )
                }

                items(
                    items = filteredCatalog,
                    key = { "shop_item_${it.id}" }
                ) { item ->
                    ShopkeeperCatalogItemCard(
                        item = item,
                        activeTableTag = uiState.activeTableTag,
                        qrStyleTint = uiState.qrStyleTint,
                        currencyOption = uiState.currencyOption,
                        canDelete = uiState.allMenuItems.size > 1,
                        onToggleAvailability = { onToggleItemAvailability(item) },
                        onEdit = { onEditMenuItem(item) },
                        onOpenQr = { onOpenQrPass(item) },
                        onDelete = { onDeleteMenuItem(item) }
                    )
                }
            }

            ShopkeeperTab.STATION -> {
                item {
                    CustomizeFoodCartAndCurrencyCard(
                        uiState = uiState,
                        onSelectCurrency = onSelectCurrency,
                        onSaveFoodCartCustomization = onSaveFoodCartCustomization,
                        onOpenCatalogTab = { selectedTab = ShopkeeperTab.CATALOG }
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Counter & QR Sticker Setup",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Choose the active table/station and ink style applied to all generated QR stickers and posters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = "Default Station / Table Tag",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BiteQrViewModel.TABLE_OPTIONS.forEach { table ->
                                    FilterChip(
                                        selected = uiState.activeTableTag == table,
                                        onClick = { onSelectTableTag(table) },
                                        label = { Text(table) },
                                        modifier = Modifier.testTag("shop_station_${table.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }

                            Text(
                                text = "QR Sticker Ink Theme",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QrStyleTint.entries.forEach { tint ->
                                    FilterChip(
                                        selected = uiState.qrStyleTint == tint,
                                        onClick = { onSelectQrTint(tint) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(tint.inkColor)
                                            )
                                        },
                                        label = { Text(tint.label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onOpenQrSheet,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("shopkeeper_open_qr_sheet_button")
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Print QR Sheet")
                                }
                                OutlinedButton(
                                    onClick = onOpenScanner,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("shopkeeper_verify_pickup_qr_button")
                                ) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Verify Pickup")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopkeeperHeaderCard(
    uiState: BiteQrUiState,
    onOpenAccount: () -> Unit
) {
    val account = uiState.shopkeeperAccount
    val titleText = account?.shopName?.takeIf { it.isNotBlank() } ?: "Shopkeeper Console"
    val subtitleText = buildString {
        if (account != null && account.hasIdentityDetails) {
            val parts = listOfNotNull(
                account.ownerName.takeIf { it.isNotBlank() },
                account.phoneNumber.takeIf { it.isNotBlank() },
                account.identityNumber.takeIf { it.isNotBlank() }?.let { "ID: $it" }
            )
            if (parts.isNotEmpty()) {
                append(parts.joinToString(" • "))
            } else {
                append("Kitchen queue, stock toggles & live QR pricing")
            }
        } else {
            append("Kitchen queue, stock toggles & live QR pricing")
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (account != null && account.hasIdentityDetails) {
                        ShopkeeperAvatar(
                            photoPath = account.profilePhotoPath,
                            fallbackName = account.ownerName.ifBlank { account.shopName },
                            size = 48.dp,
                            updatedAtMillis = account.updatedAtMillis,
                            borderColor = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                    Column {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = onOpenAccount,
                    modifier = Modifier.testTag("shopkeeper_edit_account_button")
                ) {
                    Text(if (account?.hasIdentityDetails == true) "Account" else "Set ID")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShopKpiTile(
                    icon = if (uiState.currencyOption == CurrencyOption.INR) {
                        Icons.Default.CurrencyRupee
                    } else {
                        Icons.Default.AttachMoney
                    },
                    label = "Sales",
                    value = formatPriceCents(uiState.totalRevenueCents, uiState.currencyOption),
                    modifier = Modifier.weight(1f)
                )
                ShopKpiTile(
                    icon = Icons.Default.Kitchen,
                    label = "Active Queue",
                    value = "${uiState.activeKitchenOrdersCount}",
                    modifier = Modifier.weight(1f)
                )
                ShopKpiTile(
                    icon = Icons.Default.Inventory2,
                    label = "In Stock",
                    value = "${uiState.inStockMenuCount}/${uiState.allMenuItems.size}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ShopKpiTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ShopkeeperKitchenTicketCard(
    ticket: OrderTicketEntity,
    currencyOption: CurrencyOption,
    onMarkPreparing: () -> Unit,
    onMarkReady: () -> Unit,
    onMarkCompleted: () -> Unit,
    onDeleteTicket: () -> Unit
) {
    val mode = OrderFulfillmentMode.fromName(ticket.fulfillmentMode)
    val badgeColor = when (ticket.status) {
        "Ready" -> MaterialTheme.colorScheme.tertiaryContainer
        "Completed" -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeTextColor = when (ticket.status) {
        "Ready" -> MaterialTheme.colorScheme.onTertiaryContainer
        "Completed" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shopkeeper_ticket_${ticket.ticketNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${ticket.ticketNumber} • ${mode.label}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${ticket.tableTag} • ${ticket.itemCount} item(s) • ${formatPriceCents(ticket.totalCents, currencyOption)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = ticket.status,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeTextColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                IconButton(
                    onClick = onDeleteTicket,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete ticket",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QrCodeCanvas(
                    payload = ticket.pickupQrPayload,
                    inkColor = Color(0xFF181412),
                    paperColor = Color.White,
                    cornerRadius = 10.dp,
                    quietZonePadding = 4.dp,
                    modifier = Modifier.size(60.dp)
                )
                Text(
                    text = ticket.itemsSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (ticket.status) {
                    "Preparing" -> {
                        Button(
                            onClick = onMarkReady,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("mark_ready_${ticket.ticketNumber}")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Ready for Pickup")
                        }
                    }
                    "Ready" -> {
                        OutlinedButton(
                            onClick = onMarkPreparing,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Back to Prep")
                        }
                        Button(
                            onClick = onMarkCompleted,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mark_completed_${ticket.ticketNumber}")
                        ) {
                            Icon(Icons.Default.DoneAll, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Handed Off")
                        }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = onMarkPreparing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Restaurant, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reopen Ticket")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizeFoodCartAndCurrencyCard(
    uiState: BiteQrUiState,
    onSelectCurrency: (CurrencyOption) -> Unit,
    onSaveFoodCartCustomization: (
        cartName: String,
        tagline: String,
        newPhotoUri: Uri?,
        removePhoto: Boolean,
        currency: CurrencyOption
    ) -> Unit,
    onOpenCatalogTab: () -> Unit
) {
    val account = uiState.shopkeeperAccount
    var cartName by remember(account?.shopName) {
        mutableStateOf(account?.shopName.orEmpty())
    }
    var cartTagline by remember(account?.foodCartTagline) {
        mutableStateOf(account?.foodCartTagline.orEmpty())
    }
    var pendingPhotoUri by remember(account?.foodCartPhotoPath) { mutableStateOf<Uri?>(null) }
    var removePhoto by remember(account?.foodCartPhotoPath) { mutableStateOf(false) }

    val cartPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPhotoUri = uri
            removePhoto = false
        }
    }

    val existingPhotoPath = if (removePhoto) "" else account?.foodCartPhotoPath.orEmpty()
    val hasCartPhoto = pendingPhotoUri != null || existingPhotoPath.isNotBlank()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customize_food_cart_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Customize Food Cart & Currency",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Set Indian Rupees (₹) pricing and upload your food cart photo, stall name, and custom dish photos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Currency Selector (INR default / USD optional)
            Text(
                text = "Menu Price Currency",
                style = MaterialTheme.typography.labelMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CurrencyOption.entries.forEach { option ->
                    FilterChip(
                        selected = uiState.currencyOption == option,
                        onClick = { onSelectCurrency(option) },
                        label = {
                            Text(
                                if (option == CurrencyOption.INR) {
                                    "Indian Rupees (₹ INR)"
                                } else {
                                    "US Dollars ($ USD)"
                                }
                            )
                        },
                        modifier = Modifier.testTag("currency_chip_${option.code.lowercase()}")
                    )
                }
            }

            // Food Cart Photo Banner Preview
            Text(
                text = "Your Food Cart Photo",
                style = MaterialTheme.typography.labelMedium
            )
            FoodPhotoImage(
                imagePath = existingPhotoPath,
                pendingUri = pendingPhotoUri,
                fallbackResId = R.drawable.img_hero_fastfood,
                contentDescription = "Food cart showcase photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        cartPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("shop_pick_cart_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasCartPhoto) "Change Cart Photo" else "Upload Food Cart Photo")
                }

                if (hasCartPhoto) {
                    TextButton(
                        onClick = {
                            pendingPhotoUri = null
                            removePhoto = true
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("shop_remove_cart_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            OutlinedTextField(
                value = cartName,
                onValueChange = { cartName = it },
                label = { Text("Food Cart / Stall Name") },
                placeholder = { Text("e.g., Spice Grill Street Cart") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_cart_name_input")
            )

            OutlinedTextField(
                value = cartTagline,
                onValueChange = { cartTagline = it },
                label = { Text("Food Cart Tagline") },
                placeholder = { Text("e.g., Fresh burgers, chaat & fries — scan to order") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_cart_tagline_input")
            )

            Button(
                onClick = {
                    onSaveFoodCartCustomization(
                        cartName,
                        cartTagline,
                        pendingPhotoUri,
                        removePhoto,
                        uiState.currencyOption
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_food_cart_custom_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Food Cart Branding")
            }

            OutlinedButton(
                onClick = onOpenCatalogTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("customize_food_items_shortcut_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Customize Food Photos & Names")
            }
        }
    }
}

@Composable
private fun ShopkeeperCatalogItemCard(
    item: MenuItemEntity,
    activeTableTag: String,
    qrStyleTint: QrStyleTint,
    currencyOption: CurrencyOption,
    canDelete: Boolean,
    onToggleAvailability: () -> Unit,
    onEdit: () -> Unit,
    onOpenQr: () -> Unit,
    onDelete: () -> Unit
) {
    val payload = remember(item.sku, activeTableTag, item.defaultModifier, item.priceCents, item.name) {
        QrEngine.buildOrderUri(
            item = item,
            tableTag = activeTableTag,
            modifier = item.defaultModifier,
            quantity = 1
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shopkeeper_item_card_${item.sku.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FoodPhotoImage(
                    imagePath = item.imagePath,
                    fallbackResId = categoryDrawableRes(item.categoryEnum),
                    contentDescription = item.name,
                    alpha = if (item.isAvailable) 1f else 0.45f,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                )

                QrCodeCanvas(
                    payload = payload,
                    inkColor = qrStyleTint.inkColor,
                    paperColor = Color.White,
                    cornerRadius = 10.dp,
                    quietZonePadding = 4.dp,
                    modifier = Modifier.size(58.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = item.categoryEnum.accentColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = item.sku,
                                style = MaterialTheme.typography.labelSmall,
                                color = item.categoryEnum.accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = formatPriceCents(item.priceCents, currencyOption),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (item.isAvailable) {
                            "In stock • ${item.defaultModifier}"
                        } else {
                            "Paused / Sold Out"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.isAvailable) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }

                Switch(
                    checked = item.isAvailable,
                    onCheckedChange = { onToggleAvailability() },
                    modifier = Modifier.testTag("stock_switch_${item.sku.lowercase()}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_item_button_${item.sku.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Customize")
                }

                OutlinedButton(
                    onClick = onOpenQr,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("shop_view_qr_button_${item.sku.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Item QR")
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("shop_delete_item_${item.sku.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete ${item.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopkeeperEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
