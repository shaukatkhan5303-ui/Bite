package com.example.qr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.example.data.model.CartItemEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderFulfillmentMode
import com.example.data.model.formatPriceCents
import java.io.File
import java.io.FileOutputStream

object ShareUtils {
    fun shareQrPoster(
        context: Context,
        item: MenuItemEntity,
        payload: String,
        tableTag: String,
        modifier: String,
        quantity: Int,
        qrInkColorInt: Int,
        currency: CurrencyOption = CurrencyOption.INR
    ) {
        val posterBitmap = QrEngine.renderShareableQrPosterBitmap(
            item = item,
            payload = payload,
            tableTag = tableTag,
            modifier = modifier,
            quantity = quantity,
            qrInkColorInt = qrInkColorInt,
            currency = currency
        )
        val cacheFolder = File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val file = File(cacheFolder, "biteqr_${item.sku.lowercase()}.png")
        FileOutputStream(file).use { out ->
            posterBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "Order ${item.name} (${formatPriceCents(item.priceCents, currency)}) via Bite [${item.sku}]: $payload"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share ${item.name} QR Code"))
    }

    fun shareCartQrPoster(
        context: Context,
        cartItems: List<CartItemEntity>,
        payload: String,
        tableTag: String,
        fulfillmentMode: OrderFulfillmentMode,
        totalCents: Int,
        qrInkColorInt: Int,
        currency: CurrencyOption = CurrencyOption.INR
    ) {
        val posterBitmap = QrEngine.renderShareableCartQrPosterBitmap(
            cartItems = cartItems,
            payload = payload,
            tableTag = tableTag,
            fulfillmentMode = fulfillmentMode,
            totalCents = totalCents,
            qrInkColorInt = qrInkColorInt,
            currency = currency
        )
        val cacheFolder = File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val file = File(cacheFolder, "biteqr_cart_sheet.png")
        FileOutputStream(file).use { out ->
            posterBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val summary = cartItems.joinToString(", ") { "${it.quantity}x ${it.name}" }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "Bite Cart Order ($tableTag • ${formatPriceCents(totalCents, currency)}): $summary\n$payload"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Cart QR Sheet"))
    }
}
