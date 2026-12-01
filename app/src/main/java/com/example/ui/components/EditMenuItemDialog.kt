package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.MenuCategory
import com.example.data.model.MenuItemEntity
import com.example.data.model.formatMinorUnitsForInput
import com.example.data.model.parsePriceInputToMinorUnits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMenuItemBottomSheet(
    item: MenuItemEntity,
    currencyOption: CurrencyOption = CurrencyOption.INR,
    onDismiss: () -> Unit,
    onSave: (
        original: MenuItemEntity,
        name: String,
        description: String,
        category: MenuCategory,
        priceCents: Int,
        calories: Int,
        prepMinutes: Int,
        defaultModifier: String,
        isAvailable: Boolean,
        newImageUri: Uri?,
        removeExistingImage: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(item) { mutableStateOf(item.name) }
    var description by remember(item) { mutableStateOf(item.description) }
    var priceText by remember(item, currencyOption) {
        mutableStateOf(formatMinorUnitsForInput(item.priceCents, currencyOption))
    }
    var caloriesText by remember(item) { mutableStateOf(item.calories.toString()) }
    var prepText by remember(item) { mutableStateOf(item.prepMinutes.toString()) }
    var modifierText by remember(item) { mutableStateOf(item.defaultModifier) }
    var selectedCategory by remember(item) { mutableStateOf(item.categoryEnum) }
    var isAvailable by remember(item) { mutableStateOf(item.isAvailable) }
    var pendingImageUri by remember(item) { mutableStateOf<Uri?>(null) }
    var removeExistingImage by remember(item) { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val foodPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingImageUri = uri
            removeExistingImage = false
        }
    }

    val effectivePath = if (removeExistingImage) "" else item.imagePath
    val hasCustomPhoto = pendingImageUri != null || effectivePath.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.testTag("edit_menu_item_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize ${item.sku}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Update food photo, name, and ${currencyOption.displayLabel} price",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_edit_item_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            // Custom Food Photo Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FoodPhotoImage(
                        imagePath = effectivePath,
                        pendingUri = pendingImageUri,
                        fallbackResId = categoryDrawableRes(selectedCategory),
                        contentDescription = name.ifBlank { item.name },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Food Photo",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (hasCustomPhoto) {
                                "Custom photo active"
                            } else {
                                "Using default category photo"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        OutlinedButton(
                            onClick = {
                                foodPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("edit_item_pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasCustomPhoto) "Change" else "Upload")
                        }
                        if (hasCustomPhoto) {
                            TextButton(
                                onClick = {
                                    pendingImageUri = null
                                    removeExistingImage = true
                                },
                                modifier = Modifier.testTag("edit_item_remove_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Remove", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isAvailable) "In Stock (Orderable)" else "Sold Out (Paused)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Controls customer quick-add and QR scanning",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isAvailable,
                        onCheckedChange = { isAvailable = it },
                        modifier = Modifier.testTag("edit_item_availability_switch")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuCategory.entries
                    .filter { it != MenuCategory.ALL }
                    .forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.displayName) },
                            modifier = Modifier.testTag("edit_item_cat_${category.name.lowercase()}")
                        )
                    }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    validationError = null
                },
                label = { Text("Food Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_item_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_item_desc_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        validationError = null
                    },
                    label = { Text("Price (${currencyOption.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_item_price_input")
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter(Char::isDigit) },
                    label = { Text("Calories") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_item_cal_input")
                )
                OutlinedTextField(
                    value = prepText,
                    onValueChange = { prepText = it.filter(Char::isDigit) },
                    label = { Text("Prep (m)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_item_prep_input")
                )
            }

            OutlinedTextField(
                value = modifierText,
                onValueChange = { modifierText = it },
                label = { Text("Default Style / Modifier") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_item_mod_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val minorUnits = parsePriceInputToMinorUnits(priceText, currencyOption)
                    if (cleanName.isEmpty()) {
                        validationError = "Please enter a food name."
                        return@Button
                    }
                    if (minorUnits == null) {
                        validationError = "Please enter a valid price greater than ${currencyOption.symbol}0."
                        return@Button
                    }
                    onSave(
                        item,
                        cleanName,
                        description.trim().ifEmpty { item.description },
                        selectedCategory,
                        minorUnits,
                        caloriesText.toIntOrNull() ?: item.calories,
                        prepText.toIntOrNull() ?: item.prepMinutes,
                        modifierText,
                        isAvailable,
                        pendingImageUri,
                        removeExistingImage
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_edited_item_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text("Save Customization & Update QR")
            }
        }
    }
}
