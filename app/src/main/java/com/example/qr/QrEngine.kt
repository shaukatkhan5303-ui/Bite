package com.example.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.data.model.CartItemEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderFulfillmentMode
import com.example.data.model.formatPriceCents
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class QrMatrixData(
    val size: Int,
    val modules: BooleanArray
) {
    fun isDark(x: Int, y: Int): Boolean = modules[y * size + x]

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrMatrixData) return false
        return size == other.size && modules.contentEquals(other.modules)
    }

    override fun hashCode(): Int = 31 * size + modules.contentHashCode()
}

data class CartBundleEntry(
    val sku: String,
    val quantity: Int,
    val modifier: String
)

sealed interface ParsedQrResult {
    data class MenuItemOrder(
        val sku: String,
        val tableTag: String,
        val modifier: String,
        val quantity: Int,
        val rawUri: String
    ) : ParsedQrResult

    data class CartBundle(
        val items: List<CartBundleEntry>,
        val tableTag: String,
        val mode: String,
        val rawUri: String
    ) : ParsedQrResult

    data class PickupTicket(
        val ticketNumber: String,
        val mode: String,
        val tableTag: String,
        val rawUri: String
    ) : ParsedQrResult

    data class ExternalText(val rawText: String) : ParsedQrResult
}

object QrEngine {

    private val qrWriter = QRCodeWriter()

    private fun encodeParam(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun decodeParam(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())

    fun buildOrderUri(
        item: MenuItemEntity,
        tableTag: String,
        modifier: String = item.defaultModifier,
        quantity: Int = 1
    ): String {
        val cleanMod = modifier.ifBlank { item.defaultModifier }
        val cleanQty = quantity.coerceIn(1, 20)
        return buildString {
            append("biteqr://order?v=1")
            append("&sku=").append(encodeParam(item.sku))
            append("&name=").append(encodeParam(item.name))
            append("&p=").append(item.priceCents)
            append("&tbl=").append(encodeParam(tableTag))
            append("&mod=").append(encodeParam(cleanMod))
            append("&qty=").append(cleanQty)
        }
    }

    fun buildCartUri(
        cartItems: List<CartItemEntity>,
        tableTag: String,
        fulfillmentMode: OrderFulfillmentMode,
        totalCents: Int
    ): String {
        val serializedItems = cartItems.joinToString("|") { item ->
            val safeSku = item.sku.replace("~", "").replace("|", "")
            val safeMod = item.modifier.replace("~", " ").replace("|", " ")
            "$safeSku~${item.quantity}~$safeMod"
        }
        return buildString {
            append("biteqr://cart?v=1")
            append("&tbl=").append(encodeParam(tableTag))
            append("&mode=").append(encodeParam(fulfillmentMode.shortCode))
            append("&total=").append(totalCents)
            append("&items=").append(encodeParam(serializedItems))
        }
    }

    fun parseOrderQr(rawText: String): ParsedQrResult {
        val trimmed = rawText.trim()
        return try {
            val uri = URI(trimmed)
            if (uri.scheme.equals("biteqr", ignoreCase = true)) {
                val params = parseQueryParams(uri.rawQuery.orEmpty())
                when {
                    uri.host.equals("order", ignoreCase = true) -> {
                        val sku = params["sku"].orEmpty().trim()
                        if (sku.isNotEmpty()) {
                            ParsedQrResult.MenuItemOrder(
                                sku = sku,
                                tableTag = params["tbl"]?.takeIf { it.isNotBlank() } ?: "Counter",
                                modifier = params["mod"].orEmpty(),
                                quantity = params["qty"]?.toIntOrNull()?.coerceIn(1, 20) ?: 1,
                                rawUri = trimmed
                            )
                        } else {
                            ParsedQrResult.ExternalText(trimmed)
                        }
                    }
                    uri.host.equals("cart", ignoreCase = true) -> {
                        val rawItems = params["items"].orEmpty()
                        val entries = rawItems.split("|")
                            .mapNotNull { token ->
                                val parts = token.split("~")
                                val sku = parts.getOrNull(0)?.trim().orEmpty()
                                if (sku.isEmpty()) null
                                else CartBundleEntry(
                                    sku = sku,
                                    quantity = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 99) ?: 1,
                                    modifier = parts.getOrNull(2)?.trim().orEmpty()
                                )
                            }
                        if (entries.isNotEmpty()) {
                            ParsedQrResult.CartBundle(
                                items = entries,
                                tableTag = params["tbl"]?.takeIf { it.isNotBlank() } ?: "Counter",
                                mode = params["mode"] ?: "DINE",
                                rawUri = trimmed
                            )
                        } else {
                            ParsedQrResult.ExternalText(trimmed)
                        }
                    }
                    uri.host.equals("pickup", ignoreCase = true) -> {
                        val ticket = params["ticket"].orEmpty()
                        ParsedQrResult.PickupTicket(
                            ticketNumber = if (ticket.startsWith("#")) ticket else "#$ticket",
                            mode = params["mode"] ?: "PICK",
                            tableTag = params["tbl"] ?: "Counter",
                            rawUri = trimmed
                        )
                    }
                    else -> ParsedQrResult.ExternalText(trimmed)
                }
            } else {
                ParsedQrResult.ExternalText(trimmed)
            }
        } catch (_: Exception) {
            ParsedQrResult.ExternalText(trimmed)
        }
    }

    private fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        return rawQuery.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else {
                    val key = decodeParam(pair.substring(0, idx))
                    val value = decodeParam(pair.substring(idx + 1))
                    key to value
                }
            }
            .toMap()
    }

    fun encodeQrMatrix(
        content: String,
        errorCorrection: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): QrMatrixData? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to errorCorrection,
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val bitMatrix = qrWriter.encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val size = maxOf(width, height)
            val modules = BooleanArray(size * size)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    modules[y * size + x] = bitMatrix.get(x, y)
                }
            }
            QrMatrixData(size = size, modules = modules)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        return try {
            // Downscale large gallery photos for fast, reliable decoding
            val maxDim = 1024
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val ratio = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            val width = scaled.width
            val height = scaled.height
            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val reader = MultiFormatReader().apply {
                setHints(
                    mapOf(
                        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                        DecodeHintType.TRY_HARDER to true
                    )
                )
            }
            reader.decode(binaryBitmap).text
        } catch (_: Exception) {
            null
        }
    }

    fun decodeQrFromLumaPlane(
        lumaBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int = width,
        tryHarder: Boolean = true
    ): String? {
        if (width <= 0 || height <= 0 || rowStride < width) return null
        if (lumaBytes.size < (height - 1) * rowStride + width) return null
        return try {
            val source = PlanarYUVLuminanceSource(
                lumaBytes,
                rowStride,
                height,
                0,
                0,
                width,
                height,
                false
            )
            val hints = buildMap<DecodeHintType, Any> {
                put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
                if (tryHarder) {
                    put(DecodeHintType.TRY_HARDER, true)
                }
            }
            val reader = MultiFormatReader().apply {
                setHints(hints)
            }
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            reader.decode(binaryBitmap).text
        } catch (_: Exception) {
            null
        }
    }

    fun renderShareableQrPosterBitmap(
        item: MenuItemEntity,
        payload: String,
        tableTag: String,
        modifier: String,
        quantity: Int,
        qrInkColorInt: Int,
        currency: CurrencyOption = CurrencyOption.INR
    ): Bitmap {
        val width = 960
        val height = 1280
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm Sesame Cream card background
        canvas.drawColor(Color.parseColor("#FFF9F2"))

        // Top Flame Red Header Banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9381E")
        }
        canvas.drawRoundRect(RectF(40f, 40f, width - 40f, 220f), 36f, 36f, headerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("BITE • EXPRESS MENU", 84f, 122f, brandPaint)

        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE5DD")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText("Scan to order • ${tableTag.uppercase()} • ${item.categoryEnum.displayName.uppercase()}", 84f, 178f, subHeaderPaint)

        // White QR Card Frame
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DFCEC0")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val qrCardRect = RectF(110f, 265f, width - 110f, 945f)
        canvas.drawRoundRect(qrCardRect, 40f, 40f, cardPaint)
        canvas.drawRoundRect(qrCardRect, 40f, 40f, borderPaint)

        val matrix = encodeQrMatrix(payload, ErrorCorrectionLevel.H)
        if (matrix != null) {
            val qrSizePx = 600f
            val left = (width - qrSizePx) / 2f
            val top = 305f
            val cellSize = qrSizePx / matrix.size
            val qrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = qrInkColorInt
                style = Paint.Style.FILL
            }
            for (y in 0 until matrix.size) {
                for (x in 0 until matrix.size) {
                    if (matrix.isDark(x, y)) {
                        val cx = left + x * cellSize
                        val cy = top + y * cellSize
                        canvas.drawRect(
                            cx,
                            cy,
                            cx + cellSize + 0.4f,
                            cy + cellSize + 0.4f,
                            qrPaint
                        )
                    }
                }
            }
        }

        // Item Title & Price
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1713")
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(item.name, width / 2f, 1030f, titlePaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5D4D42")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val qtyLabel = if (quantity > 1) "${quantity}x • " else ""
        canvas.drawText(
            "${qtyLabel}${modifier.ifBlank { item.defaultModifier }} • ${item.calories} kcal • ~${item.prepMinutes}m",
            width / 2f,
            1090f,
            metaPaint
        )

        // Price & SKU Pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1713")
        }
        canvas.drawRoundRect(RectF(230f, 1135f, width - 230f, 1225f), 45f, 45f, pillPaint)

        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFBA42")
            textSize = 40f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${formatPriceCents(item.priceCents, currency)}  •  SKU ${item.sku}",
            width / 2f,
            1195f,
            pricePaint
        )

        return bitmap
    }

    fun renderShareableCartQrPosterBitmap(
        cartItems: List<CartItemEntity>,
        payload: String,
        tableTag: String,
        fulfillmentMode: OrderFulfillmentMode,
        totalCents: Int,
        qrInkColorInt: Int,
        currency: CurrencyOption = CurrencyOption.INR
    ): Bitmap {
        val width = 960
        val listedCount = cartItems.take(6).size
        val height = 1040 + listedCount * 54 + 140
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.parseColor("#FFF9F2"))

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9381E")
        }
        canvas.drawRoundRect(RectF(40f, 40f, width - 40f, 210f), 36f, 36f, headerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("BITE • CART QR SHEET", 84f, 118f, brandPaint)

        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE5DD")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val totalQty = cartItems.sumOf { it.quantity }
        canvas.drawText(
            "${tableTag.uppercase()} • ${fulfillmentMode.label.uppercase()} • $totalQty ITEM(S)",
            84f,
            172f,
            subHeaderPaint
        )

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DFCEC0")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val qrCardRect = RectF(130f, 245f, width - 130f, 895f)
        canvas.drawRoundRect(qrCardRect, 40f, 40f, cardPaint)
        canvas.drawRoundRect(qrCardRect, 40f, 40f, borderPaint)

        val matrix = encodeQrMatrix(payload, ErrorCorrectionLevel.M)
        if (matrix != null) {
            val qrSizePx = 560f
            val left = (width - qrSizePx) / 2f
            val top = 290f
            val cellSize = qrSizePx / matrix.size
            val qrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = qrInkColorInt
                style = Paint.Style.FILL
            }
            for (y in 0 until matrix.size) {
                for (x in 0 until matrix.size) {
                    if (matrix.isDark(x, y)) {
                        val cx = left + x * cellSize
                        val cy = top + y * cellSize
                        canvas.drawRect(
                            cx,
                            cy,
                            cx + cellSize + 0.4f,
                            cy + cellSize + 0.4f,
                            qrPaint
                        )
                    }
                }
            }
        }

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1713")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("ITEMS IN THIS QR", 84f, 965f, sectionPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3E322B")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val linePricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B32610")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        var currentY = 1025f
        cartItems.take(6).forEach { cartItem ->
            val label = "${cartItem.quantity}x ${cartItem.name} (${cartItem.modifier})"
            val clipped = if (label.length > 36) label.take(35) + "…" else label
            canvas.drawText(clipped, 84f, currentY, linePaint)
            canvas.drawText(
                formatPriceCents(cartItem.unitPriceCents * cartItem.quantity, currency),
                width - 84f,
                currentY,
                linePricePaint
            )
            currentY += 54f
        }
        if (cartItems.size > 6) {
            canvas.drawText("+ ${cartItems.size - 6} more item(s) encoded in QR", 84f, currentY, linePaint)
        }

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1713")
        }
        val pillTop = height - 130f
        canvas.drawRoundRect(RectF(190f, pillTop, width - 190f, pillTop + 88f), 44f, 44f, pillPaint)

        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFBA42")
            textSize = 38f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "TOTAL ${formatPriceCents(totalCents, currency)} • $totalQty ITEM(S)",
            width / 2f,
            pillTop + 56f,
            pricePaint
        )

        return bitmap
    }
}
