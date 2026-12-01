package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.ProfilePhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ShopkeeperAvatar(
    photoPath: String,
    fallbackName: String,
    size: Dp = 48.dp,
    pendingPhotoUri: Uri? = null,
    updatedAtMillis: Long = 0L,
    borderColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val imageBitmapState = produceState<ImageBitmap?>(
        initialValue = null,
        key1 = photoPath,
        key2 = pendingPhotoUri,
        key3 = updatedAtMillis
    ) {
        value = withContext(Dispatchers.IO) {
            when {
                pendingPhotoUri != null -> {
                    runCatching {
                        val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val src = ImageDecoder.createSource(context.contentResolver, pendingPhotoUri)
                            ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                                decoder.isMutableRequired = false
                            }.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                        } else {
                            @Suppress("DEPRECATION")
                            MediaStore.Images.Media.getBitmap(context.contentResolver, pendingPhotoUri)
                        }
                        bmp?.asImageBitmap()
                    }.getOrNull()
                }
                photoPath.isNotBlank() -> {
                    ProfilePhotoStorage.loadBitmap(photoPath)?.asImageBitmap()
                        ?: BitmapFactory.decodeFile(photoPath)?.asImageBitmap()
                }
                else -> null
            }
        }
    }

    val initials = fallbackName
        .trim()
        .split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(width = 2.dp, color = borderColor, shape = CircleShape)
    ) {
        val loaded = imageBitmapState.value
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = "Shopkeeper profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (initials.isNotEmpty()) {
            Text(
                text = initials,
                style = if (size >= 72.dp) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.labelLarge
                },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            Icon(
                imageVector = Icons.Default.Storefront,
                contentDescription = "Shopkeeper profile avatar",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}
