package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.BiteQrViewModel
import com.example.ui.components.AddMenuItemBottomSheet
import com.example.ui.components.EditMenuItemBottomSheet
import com.example.ui.components.QrPassBottomSheet
import com.example.ui.components.ShopkeeperAvatar
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.OrderScreen
import com.example.ui.screens.QrStudioScreen
import com.example.ui.screens.ScanQrScreen
import com.example.ui.screens.ShopkeeperAccountScreen
import com.example.ui.screens.ShopkeeperScreen
import com.example.ui.theme.BiteQrTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object MenuRoute

@Serializable
data object QrStudioRoute

@Serializable
data object ScanRoute

@Serializable
data object OrderRoute

@Serializable
data object ShopkeeperRoute

@Serializable
data object ShopkeeperAccountRoute

private data class TopLevelNavItem(
    val labelRes: Int,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BiteQrTheme {
                BiteQrApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BiteQrApp(
    viewModel: BiteQrViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val navItems = remember {
        listOf(
            TopLevelNavItem(
                labelRes = R.string.nav_menu,
                route = MenuRoute,
                selectedIcon = Icons.Filled.Fastfood,
                unselectedIcon = Icons.Outlined.Fastfood,
                testTag = "nav_menu_tab"
            ),
            TopLevelNavItem(
                labelRes = R.string.nav_qr_studio,
                route = QrStudioRoute,
                selectedIcon = Icons.Filled.QrCode2,
                unselectedIcon = Icons.Outlined.QrCode2,
                testTag = "nav_qr_studio_tab"
            ),
            TopLevelNavItem(
                labelRes = R.string.nav_scan,
                route = ScanRoute,
                selectedIcon = Icons.Filled.QrCodeScanner,
                unselectedIcon = Icons.Outlined.QrCodeScanner,
                testTag = "nav_scan_tab"
            ),
            TopLevelNavItem(
                labelRes = R.string.nav_order,
                route = OrderRoute,
                selectedIcon = Icons.Filled.ShoppingBag,
                unselectedIcon = Icons.Outlined.ShoppingBag,
                testTag = "nav_order_tab"
            ),
            TopLevelNavItem(
                labelRes = R.string.nav_shopkeeper,
                route = ShopkeeperRoute,
                selectedIcon = Icons.Filled.Storefront,
                unselectedIcon = Icons.Outlined.Storefront,
                testTag = "nav_shopkeeper_tab"
            )
        )
    }

    fun navigateToTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isMenuOrStudio = currentDestination?.hasRoute(MenuRoute::class) == true ||
        currentDestination?.hasRoute(QrStudioRoute::class) == true
    val isAccountScreen = currentDestination?.hasRoute(ShopkeeperAccountRoute::class) == true
    var topMenuExpanded by remember { mutableStateOf(false) }

    fun openAccountScreen() {
        topMenuExpanded = false
        if (!isAccountScreen) {
            navController.navigate(ShopkeeperAccountRoute) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    navigationIcon = {
                        if (isAccountScreen) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("account_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                    },
                    title = {
                        if (isAccountScreen) {
                            Text(
                                text = stringResource(R.string.shopkeeper_account_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.bite_app_dp),
                                    contentDescription = "Bite logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    },
                    actions = {
                        if (!isAccountScreen) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Text(
                                    text = uiState.activeTableTag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            val account = uiState.shopkeeperAccount
                            if (account != null && account.hasIdentityDetails) {
                                IconButton(
                                    onClick = { openAccountScreen() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("top_corner_account_avatar_button")
                                ) {
                                    ShopkeeperAvatar(
                                        photoPath = account.profilePhotoPath,
                                        fallbackName = account.ownerName.ifBlank { account.shopName },
                                        size = 32.dp,
                                        updatedAtMillis = account.updatedAtMillis,
                                        borderColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { topMenuExpanded = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("top_corner_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.menu_options_desc)
                                    )
                                }

                                DropdownMenu(
                                    expanded = topMenuExpanded,
                                    onDismissRequest = { topMenuExpanded = false },
                                    modifier = Modifier.testTag("top_corner_dropdown_menu")
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            val subtitle = account?.let {
                                                listOfNotNull(
                                                    it.ownerName.takeIf { n -> n.isNotBlank() }
                                                        ?: it.shopName.takeIf { s -> s.isNotBlank() },
                                                    it.phoneNumber.takeIf { p -> p.isNotBlank() }
                                                ).joinToString(" • ")
                                            }.orEmpty()
                                            androidx.compose.foundation.layout.Column {
                                                Text(stringResource(R.string.menu_option_account))
                                                if (subtitle.isNotBlank()) {
                                                    Text(
                                                        text = subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        },
                                        leadingIcon = {
                                            if (account != null && account.hasIdentityDetails) {
                                                ShopkeeperAvatar(
                                                    photoPath = account.profilePhotoPath,
                                                    fallbackName = account.ownerName.ifBlank { account.shopName },
                                                    size = 24.dp,
                                                    updatedAtMillis = account.updatedAtMillis
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.AccountCircle,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        onClick = { openAccountScreen() },
                                        modifier = Modifier.testTag("menu_option_account")
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_option_shop_console)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Storefront, contentDescription = null)
                                        },
                                        onClick = {
                                            topMenuExpanded = false
                                            navigateToTopLevel(ShopkeeperRoute)
                                        },
                                        modifier = Modifier.testTag("menu_option_shop_console")
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_option_qr_sheet)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.QrCode2, contentDescription = null)
                                        },
                                        onClick = {
                                            topMenuExpanded = false
                                            navigateToTopLevel(QrStudioRoute)
                                        },
                                        modifier = Modifier.testTag("menu_option_qr_sheet")
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_option_scan_qr)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                                        },
                                        onClick = {
                                            topMenuExpanded = false
                                            navigateToTopLevel(ScanRoute)
                                        },
                                        modifier = Modifier.testTag("menu_option_scan_qr")
                                    )
                                }
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail && !isAccountScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        cartCount = uiState.totalCartItems,
                                        kitchenCount = uiState.activeKitchenOrdersCount
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (isMenuOrStudio) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.setAddMenuItemSheetVisible(true) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.add_custom_item)) },
                        modifier = Modifier.testTag("add_menu_item_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && !isAccountScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.width(4.dp))
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(item.route) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        selected = selected,
                                        cartCount = uiState.totalCartItems,
                                        kitchenCount = uiState.activeKitchenOrdersCount
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = MenuRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<MenuRoute> {
                        MenuScreen(
                            uiState = uiState,
                            onSelectCategory = viewModel::selectCategory,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSelectTableTag = viewModel::selectTableTag,
                            onOpenQrPass = viewModel::openQrPass,
                            onQuickAdd = { item ->
                                viewModel.quickAddToCart(item)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Added ${item.name} to tray")
                                }
                            },
                            onOpenQrStudio = { navigateToTopLevel(QrStudioRoute) }
                        )
                    }

                    composable<QrStudioRoute> {
                        QrStudioScreen(
                            uiState = uiState,
                            onSelectTableTag = viewModel::selectTableTag,
                            onSelectQrTint = viewModel::selectQrTint,
                            onTestScanPayload = { payload ->
                                viewModel.processScannedQrPayload(payload)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Cart QR scanned & verified!")
                                }
                            },
                            onCopyPayload = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Copied unified Cart QR link")
                                }
                            },
                            onOpenMenu = { navigateToTopLevel(MenuRoute) },
                            onOpenScanner = { navigateToTopLevel(ScanRoute) }
                        )
                    }

                    composable<ScanRoute> {
                        ScanQrScreen(
                            uiState = uiState,
                            onQrDetected = viewModel::processScannedQrPayload,
                            onPhotoSelected = viewModel::decodePhotoQrBitmap,
                            onDismissFeedback = viewModel::dismissScanFeedback,
                            onGoToOrder = { navigateToTopLevel(OrderRoute) }
                        )
                    }

                    composable<OrderRoute> {
                        OrderScreen(
                            uiState = uiState,
                            onUpdateQuantity = viewModel::updateCartQuantity,
                            onRemoveCartItem = viewModel::removeCartItem,
                            onClearCart = viewModel::clearCart,
                            onSelectFulfillment = viewModel::selectFulfillmentMode,
                            onPlaceOrder = viewModel::placeExpressOrder,
                            onAdvanceOrderStatus = viewModel::advanceOrderStatus,
                            onDismissTicketBanner = viewModel::dismissPlacedTicketBanner,
                            onOpenMenu = { navigateToTopLevel(MenuRoute) },
                            onOpenScanner = { navigateToTopLevel(ScanRoute) }
                        )
                    }

                    composable<ShopkeeperRoute> {
                        ShopkeeperScreen(
                            uiState = uiState,
                            onSetOrderStatus = viewModel::setOrderStatus,
                            onDeleteOrderTicket = viewModel::deleteOrderTicket,
                            onClearCompletedOrders = {
                                viewModel.clearCompletedOrders()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Cleared completed kitchen tickets")
                                }
                            },
                            onToggleItemAvailability = { item ->
                                viewModel.toggleItemAvailability(item)
                                val statusLabel = if (item.isAvailable) "marked Sold Out" else "back In Stock"
                                scope.launch {
                                    snackbarHostState.showSnackbar("${item.name} $statusLabel")
                                }
                            },
                            onEditMenuItem = viewModel::openEditMenuItem,
                            onDeleteMenuItem = { item ->
                                viewModel.deleteCustomMenuItem(item)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Removed ${item.name}")
                                }
                            },
                            onOpenQrPass = viewModel::openQrPass,
                            onAddNewItem = { viewModel.setAddMenuItemSheetVisible(true) },
                            onRestoreDefaults = {
                                viewModel.restoreDefaultMenu()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Default fast-food menu items restored")
                                }
                            },
                            onSelectTableTag = viewModel::selectTableTag,
                            onSelectQrTint = viewModel::selectQrTint,
                            onSelectCurrency = { currency ->
                                viewModel.selectCurrencyOption(currency)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Prices updated to ${currency.displayLabel}")
                                }
                            },
                            onSaveFoodCartCustomization = { cartName, tagline, photoUri, removePhoto, currency ->
                                viewModel.saveFoodCartCustomization(
                                    cartName = cartName,
                                    tagline = tagline,
                                    newPhotoUri = photoUri,
                                    removeExistingPhoto = removePhoto,
                                    currency = currency,
                                    onSaved = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Food cart photo & name saved")
                                        }
                                    }
                                )
                            },
                            onOpenQrSheet = { navigateToTopLevel(QrStudioRoute) },
                            onOpenScanner = { navigateToTopLevel(ScanRoute) },
                            onOpenAccount = { openAccountScreen() }
                        )
                    }

                    composable<ShopkeeperAccountRoute> {
                        ShopkeeperAccountScreen(
                            existingAccount = uiState.shopkeeperAccount,
                            onSaveAccount = { shopName, ownerName, phone, idNumber, email, address, photoUri, removePhoto ->
                                viewModel.saveShopkeeperAccount(
                                    shopName = shopName,
                                    ownerName = ownerName,
                                    phoneNumber = phone,
                                    identityNumber = idNumber,
                                    email = email,
                                    address = address,
                                    newPhotoUri = photoUri,
                                    removeExistingPhoto = removePhoto,
                                    onSaved = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Shopkeeper account saved")
                                        }
                                        navController.popBackStack()
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Item QR Pass & Modifier Customizer Modal Sheet
    uiState.selectedQrItem?.let { item ->
        QrPassBottomSheet(
            item = item,
            initialTableTag = uiState.activeTableTag,
            qrStyleTint = uiState.qrStyleTint,
            currencyOption = uiState.currencyOption,
            onDismiss = viewModel::closeQrPass,
            onTestScanOrder = { rawUri ->
                viewModel.processScannedQrPayload(rawUri)
                scope.launch {
                    snackbarHostState.showSnackbar("Scanned ${item.name} QR into your order!")
                }
            },
            onCopyPayload = {
                scope.launch {
                    snackbarHostState.showSnackbar("Copied ${item.sku} QR order link")
                }
            },
            onDeleteItem = { itemToDelete ->
                viewModel.deleteCustomMenuItem(itemToDelete)
                scope.launch {
                    snackbarHostState.showSnackbar("Removed ${itemToDelete.name}")
                }
            }
        )
    }

    // Add Custom Fast Food Item Sheet
    if (uiState.showAddMenuItemSheet) {
        AddMenuItemBottomSheet(
            currencyOption = uiState.currencyOption,
            onDismiss = { viewModel.setAddMenuItemSheetVisible(false) },
            onCreateItem = { name, desc, cat, priceCents, cals, prep, mod, imageUri ->
                viewModel.addCustomMenuItem(
                    name = name,
                    description = desc,
                    category = cat,
                    priceCents = priceCents,
                    calories = cals,
                    prepMinutes = prep,
                    defaultModifier = mod,
                    imageUri = imageUri
                )
            }
        )
    }

    // Edit Menu Item & QR Metadata Sheet (Shopkeeper)
    uiState.editingMenuItem?.let { item ->
        EditMenuItemBottomSheet(
            item = item,
            currencyOption = uiState.currencyOption,
            onDismiss = viewModel::closeEditMenuItem,
            onSave = { original, name, desc, cat, priceCents, cals, prep, mod, available, newImageUri, removeExistingImage ->
                viewModel.saveEditedMenuItem(
                    original = original,
                    name = name,
                    description = desc,
                    category = cat,
                    priceCents = priceCents,
                    calories = cals,
                    prepMinutes = prep,
                    defaultModifier = mod,
                    isAvailable = available,
                    newImageUri = newImageUri,
                    removeExistingImage = removeExistingImage
                )
                scope.launch {
                    snackbarHostState.showSnackbar("Updated $name & synced QR")
                }
            }
        )
    }
}

@Composable
private fun NavTabIcon(
    item: TopLevelNavItem,
    selected: Boolean,
    cartCount: Int,
    kitchenCount: Int
) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    val badgeCount = when (item.route) {
        OrderRoute -> cartCount
        ShopkeeperRoute -> kitchenCount
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (item.route == ShopkeeperRoute) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (item.route == ShopkeeperRoute) {
                        MaterialTheme.colorScheme.onTertiary
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                ) {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(item.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(item.labelRes))
    }
}
