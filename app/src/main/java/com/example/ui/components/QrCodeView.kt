package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProfilePhotoStorage
import com.example.data.model.MenuCategory
import com.example.qr.QrEngine
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun QrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    inkColor: Color = Color(0xFF181412),
    paperColor: Color = Color.White,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
    cornerRadius: Dp = 14.dp,
    quietZonePadding: Dp = 8.dp,
    errorCorrection: ErrorCorrectionLevel = ErrorCorrectionLevel.M
) {
    val matrix = remember(payload, errorCorrection) {
        QrEngine.encodeQrMatrix(payload, errorCorrection)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(paperColor)
            .border(1.dp, borderColor, RoundedCornerShape(cornerRadius))
            .padding(quietZonePadding)
    ) {
        if (matrix != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = matrix.size
                val cellSize = minOf(size.width, size.height) / count
                val offsetX = (size.width - cellSize * count) / 2f
                val offsetY = (size.height - cellSize * count) / 2f
                val moduleSize = Size(cellSize * 1.02f, cellSize * 1.02f)
                val radius = CornerRadius(cellSize * 0.14f, cellSize * 0.14f)

                for (y in 0 until count) {
                    for (x in 0 until count) {
                        if (matrix.isDark(x, y)) {
                            drawRoundRect(
                                color = inkColor,
                                topLeft = Offset(
                                    x = offsetX + x * cellSize,
                                    y = offsetY + y * cellSize
                                ),
                                size = moduleSize,
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
        }
    }
}

@DrawableRes
fun categoryDrawableRes(category: MenuCategory): Int {
    return when (category) {
        MenuCategory.BURGERS, MenuCategory.COMBOS, MenuCategory.ALL -> R.drawable.img_cat_burger
        MenuCategory.CHICKEN -> R.drawable.img_cat_chicken
        MenuCategory.SIDES, MenuCategory.SHAKES -> R.drawable.img_cat_sides_shakes
    }
}

@Composable
fun FoodPhotoImage(
    imagePath: String,
    @DrawableRes fallbackResId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    pendingUri: Uri? = null,
    alpha: Float = 1f,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val customBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = imagePath,
        key2 = pendingUri
    ) {
        value = withContext(Dispatchers.IO) {
            when {
                pendingUri != null -> {
                    runCatching {
                        val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val src = ImageDecoder.createSource(context.contentResolver, pendingUri)
                            ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                                decoder.isMutableRequired = false
                            }.copy(Bitmap.Config.ARGB_8888, false)
                        } else {
                            @Suppress("DEPRECATION")
                            MediaStore.Images.Media.getBitmap(context.contentResolver, pendingUri)
                        }
                        bmp?.asImageBitmap()
                    }.getOrNull()
                }
                imagePath.isNotBlank() -> {
                    ProfilePhotoStorage.loadBitmap(imagePath)?.asImageBitmap()
                }
                else -> null
            }
        }
    }

    val loaded = customBitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallbackResId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = modifier
        )
    }
}
