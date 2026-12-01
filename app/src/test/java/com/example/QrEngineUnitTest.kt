package com.example

import com.example.data.model.CartItemEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.OrderFulfillmentMode
import com.example.data.model.formatMinorUnitsForInput
import com.example.data.model.formatPriceCents
import com.example.data.model.parsePriceInputToMinorUnits
import com.example.data.repository.BiteQrRepository
import com.example.qr.ParsedQrResult
import com.example.qr.QrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrEngineUnitTest {

    @Test
    fun `every fast food menu item generates a distinct QR payload and matrix`() {
        val menu = BiteQrRepository.defaultFastFoodMenu()
        val payloads = menu.map { item ->
            QrEngine.buildOrderUri(
                item = item,
                tableTag = "Table 04",
                modifier = item.defaultModifier,
                quantity = 1
            )
        }
        assertEquals(menu.size, payloads.toSet().size)

        val matrices = payloads.mapNotNull { QrEngine.encodeQrMatrix(it) }
        assertEquals(menu.size, matrices.size)
        assertEquals(menu.size, matrices.toSet().size)
    }

    @Test
    fun `changing modifier or table changes generated QR matrix`() {
        val burger = BiteQrRepository.defaultFastFoodMenu().first()
        val payloadA = QrEngine.buildOrderUri(burger, "Counter", "Classic", 1)
        val payloadB = QrEngine.buildOrderUri(burger, "Table 05", "Extra Cheese", 2)

        assertNotEquals(payloadA, payloadB)
        assertNotEquals(
            QrEngine.encodeQrMatrix(payloadA),
            QrEngine.encodeQrMatrix(payloadB)
        )
    }

    @Test
    fun `order QR URI round-trips through parser with all parameters`() {
        val burger = BiteQrRepository.defaultFastFoodMenu().first()
        val uri = QrEngine.buildOrderUri(
            item = burger,
            tableTag = "Table 02",
            modifier = "Extra Cheese",
            quantity = 3
        )

        val parsed = QrEngine.parseOrderQr(uri)
        assertTrue(parsed is ParsedQrResult.MenuItemOrder)
        val order = parsed as ParsedQrResult.MenuItemOrder
        assertEquals(burger.sku, order.sku)
        assertEquals("Table 02", order.tableTag)
        assertEquals("Extra Cheese", order.modifier)
        assertEquals(3, order.quantity)
    }

    @Test
    fun `unified cart QR encodes all cart items into one scannable QR payload`() {
        val cart = listOf(
            CartItemEntity(
                id = 1,
                menuItemId = 1,
                sku = "BRG-101",
                name = "Double Smash Burger",
                category = "BURGERS",
                unitPriceCents = 19900,
                modifier = "Extra Cheese",
                quantity = 2,
                tableTag = "Table 03"
            ),
            CartItemEntity(
                id = 2,
                menuItemId = 7,
                sku = "SID-301",
                name = "Loaded Cheddar Waffle Fries",
                category = "SIDES",
                unitPriceCents = 11900,
                modifier = "Large Share",
                quantity = 1,
                tableTag = "Table 03"
            )
        )

        val uri = QrEngine.buildCartUri(
            cartItems = cart,
            tableTag = "Table 03",
            fulfillmentMode = OrderFulfillmentMode.DINE_IN,
            totalCents = 54285
        )
        assertNotNull(QrEngine.encodeQrMatrix(uri))

        val parsed = QrEngine.parseOrderQr(uri)
        assertTrue(parsed is ParsedQrResult.CartBundle)
        val bundle = parsed as ParsedQrResult.CartBundle
        assertEquals("Table 03", bundle.tableTag)
        assertEquals(2, bundle.items.size)
        assertEquals("BRG-101", bundle.items[0].sku)
        assertEquals(2, bundle.items[0].quantity)
        assertEquals("Extra Cheese", bundle.items[0].modifier)
        assertEquals("SID-301", bundle.items[1].sku)
        assertEquals(1, bundle.items[1].quantity)
    }

    @Test
    fun `luma plane decoder handles padded rowStride cleanly`() {
        val burger = BiteQrRepository.defaultFastFoodMenu().first()
        val payload = QrEngine.buildOrderUri(burger, "Counter", "Classic", 1)
        val matrix = QrEngine.encodeQrMatrix(payload)!!

        val scale = 4
        val quietMargin = 16
        val width = matrix.size * scale + quietMargin * 2
        val height = width
        val rowStride = width + 32 // Simulate padded camera Y-plane stride
        val luma = ByteArray((height - 1) * rowStride + width) { 0xFF.toByte() }

        for (my in 0 until matrix.size) {
            for (mx in 0 until matrix.size) {
                if (matrix.isDark(mx, my)) {
                    for (dy in 0 until scale) {
                        val y = quietMargin + my * scale + dy
                        for (dx in 0 until scale) {
                            val x = quietMargin + mx * scale + dx
                            luma[y * rowStride + x] = 0x00
                        }
                    }
                }
            }
        }

        val decoded = QrEngine.decodeQrFromLumaPlane(
            lumaBytes = luma,
            width = width,
            height = height,
            rowStride = rowStride
        )
        assertEquals(payload, decoded)
    }

    @Test
    fun `default menu prices use INR and currency formatter handles INR and USD options`() {
        val menu = BiteQrRepository.defaultFastFoodMenu()
        assertTrue(menu.all { it.priceCents >= 8900 })

        assertEquals("₹199", formatPriceCents(19900, CurrencyOption.INR))
        assertEquals("₹199.50", formatPriceCents(19950, CurrencyOption.INR))
        assertEquals("$2.00", formatPriceCents(17000, CurrencyOption.USD))

        assertEquals(24900, parsePriceInputToMinorUnits("249", CurrencyOption.INR))
        assertEquals(17000, parsePriceInputToMinorUnits("2.00", CurrencyOption.USD))
        assertNull(parsePriceInputToMinorUnits("0", CurrencyOption.INR))
        assertEquals("199", formatMinorUnitsForInput(19900, CurrencyOption.INR))
        assertEquals("2.00", formatMinorUnitsForInput(17000, CurrencyOption.USD))
    }
}

