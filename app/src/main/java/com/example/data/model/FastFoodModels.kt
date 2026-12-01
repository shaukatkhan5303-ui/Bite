package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Locale

enum class MenuCategory(
    val displayName: String,
    val skuPrefix: String,
    val accentColor: Color
) {
    ALL("All", "ALL", Color(0xFFD9381E)),
    BURGERS("Burgers", "BRG", Color(0xFFD9381E)),
    CHICKEN("Chicken", "CHK", Color(0xFFE07A00)),
    SIDES("Sides & Fries", "SID", Color(0xFFC98A00)),
    SHAKES("Shakes & Drinks", "SHK", Color(0xFF007B83)),
    COMBOS("Combos", "CMB", Color(0xFF2B7A3D));

    companion object {
        fun fromKey(value: String): MenuCategory {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BURGERS
        }
    }
}

enum class QrStyleTint(
    val label: String,
    val inkColor: Color,
    val androidColorInt: Int
) {
    OBSIDIAN("Classic Ink", Color(0xFF181412), 0xFF181412.toInt()),
    FLAME_RED("Flame Red", Color(0xFFB32610), 0xFFB32610.toInt()),
    ESPRESSO("Espresso", Color(0xFF422817), 0xFF422817.toInt()),
    FOREST("Fresh Green", Color(0xFF1B5E2A), 0xFF1B5E2A.toInt())
}

enum class OrderFulfillmentMode(val label: String, val shortCode: String) {
    DINE_IN("Dine-In Table", "DINE"),
    COUNTER_PICKUP("Counter Pickup", "PICK"),
    DRIVE_THRU("Drive-Thru", "DRIV");

    companion object {
        fun fromName(name: String): OrderFulfillmentMode {
            return entries.firstOrNull { it.name == name } ?: COUNTER_PICKUP
        }
    }
}

@Entity(
    tableName = "menu_items",
    indices = [Index(value = ["sku"], unique = true)]
)
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sku: String,
    val name: String,
    val description: String,
    val category: String,
    val priceCents: Int,
    val calories: Int,
    val prepMinutes: Int,
    val defaultModifier: String,
    val availableModifiers: String,
    val isFeatured: Boolean = false,
    val isAvailable: Boolean = true,
    val qrAccentHex: Long = 0xFFD9381E,
    val imagePath: String = ""
) {
    val categoryEnum: MenuCategory
        get() = MenuCategory.fromKey(category)

    fun modifierList(): List<String> {
        return availableModifiers
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(defaultModifier) }
    }
}

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val menuItemId: Long,
    val sku: String,
    val name: String,
    val category: String,
    val unitPriceCents: Int,
    val modifier: String,
    val quantity: Int,
    val tableTag: String,
    val scannedViaQr: Boolean = false
)

@Entity(tableName = "order_tickets")
data class OrderTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketNumber: String,
    val itemsSummary: String,
    val itemCount: Int,
    val totalCents: Int,
    val fulfillmentMode: String,
    val tableTag: String,
    val status: String,
    val pickupQrPayload: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val displayLabel: String
) {
    INR("INR", "₹", "INR (₹)"),
    USD("USD", "$", "USD ($)");

    companion object {
        const val INR_PER_USD = 85.0

        fun fromCode(code: String?): CurrencyOption {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INR
        }
    }
}

@Entity(tableName = "shopkeeper_account")
data class ShopkeeperAccountEntity(
    @PrimaryKey val id: Int = 1,
    val shopName: String = "",
    val ownerName: String = "",
    val phoneNumber: String = "",
    val identityNumber: String = "",
    val email: String = "",
    val address: String = "",
    val profilePhotoPath: String = "",
    val foodCartPhotoPath: String = "",
    val currencyCode: String = CurrencyOption.INR.code,
    val foodCartTagline: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val hasIdentityDetails: Boolean
        get() = shopName.isNotBlank() ||
            ownerName.isNotBlank() ||
            phoneNumber.isNotBlank() ||
            identityNumber.isNotBlank() ||
            profilePhotoPath.isNotBlank()

    val currencyOption: CurrencyOption
        get() = CurrencyOption.fromCode(currencyCode)
}

fun formatPriceCents(
    cents: Int,
    currency: CurrencyOption = CurrencyOption.INR
): String {
    return when (currency) {
        CurrencyOption.INR -> {
            if (cents % 100 == 0) {
                "₹${cents / 100}"
            } else {
                String.format(Locale.US, "₹%.2f", cents / 100.0)
            }
        }
        CurrencyOption.USD -> {
            val usd = (cents / 100.0) / CurrencyOption.INR_PER_USD
            String.format(Locale.US, "$%.2f", usd)
        }
    }
}

fun parsePriceInputToMinorUnits(
    input: String,
    currency: CurrencyOption
): Int? {
    val numeric = input.trim().toDoubleOrNull() ?: return null
    if (numeric <= 0.0) return null
    val inrRupees = when (currency) {
        CurrencyOption.INR -> numeric
        CurrencyOption.USD -> numeric * CurrencyOption.INR_PER_USD
    }
    return kotlin.math.round(inrRupees * 100.0).toInt().coerceAtLeast(100)
}

fun formatMinorUnitsForInput(
    cents: Int,
    currency: CurrencyOption
): String {
    return when (currency) {
        CurrencyOption.INR -> {
            if (cents % 100 == 0) {
                "${cents / 100}"
            } else {
                String.format(Locale.US, "%.2f", cents / 100.0)
            }
        }
        CurrencyOption.USD -> {
            String.format(Locale.US, "%.2f", (cents / 100.0) / CurrencyOption.INR_PER_USD)
        }
    }
}
