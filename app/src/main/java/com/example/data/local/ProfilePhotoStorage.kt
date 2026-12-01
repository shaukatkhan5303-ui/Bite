package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream

object ProfilePhotoStorage {

    private const val PFP_DIR_NAME = "profile"
    private const val FOOD_CART_DIR_NAME = "food_cart"
    private const val MENU_FOOD_DIR_NAME = "menu_food"

    fun saveProfilePhoto(context: Context, sourceUri: Uri): String? {
        return saveResizedPhoto(
            context = context,
            sourceUri = sourceUri,
            folderName = PFP_DIR_NAME,
            filePrefix = "shopkeeper_pfp",
            maxDimension = 512,
            replaceExistingInFolder = true
        )
    }

    fun saveFoodCartPhoto(context: Context, sourceUri: Uri): String? {
        return saveResizedPhoto(
            context = context,
            sourceUri = sourceUri,
            folderName = FOOD_CART_DIR_NAME,
            filePrefix = "food_cart",
            maxDimension = 1024,
            replaceExistingInFolder = true
        )
    }

    fun saveMenuItemPhoto(context: Context, sourceUri: Uri): String? {
        return saveResizedPhoto(
            context = context,
            sourceUri = sourceUri,
            folderName = MENU_FOOD_DIR_NAME,
            filePrefix = "food_item",
            maxDimension = 720,
            replaceExistingInFolder = false
        )
    }

    private fun saveResizedPhoto(
        context: Context,
        sourceUri: Uri,
        folderName: String,
        filePrefix: String,
        maxDimension: Int,
        replaceExistingInFolder: Boolean
    ): String? {
        return try {
            val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.isMutableRequired = false
                }.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, sourceUri)
            } ?: return null

            val scaled = if (rawBitmap.width > maxDimension || rawBitmap.height > maxDimension) {
                val ratio = maxDimension.toFloat() / maxOf(rawBitmap.width, rawBitmap.height)
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * ratio).toInt().coerceAtLeast(1),
                    (rawBitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                rawBitmap
            }

            val dir = File(context.filesDir, folderName).apply { mkdirs() }
            if (replaceExistingInFolder) {
                dir.listFiles()?.forEach { it.delete() }
            }
            val destFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (scaled !== rawBitmap) {
                rawBitmap.recycle()
            }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deleteProfilePhoto(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    fun loadBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        return runCatching {
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }.getOrNull()
    }
}
