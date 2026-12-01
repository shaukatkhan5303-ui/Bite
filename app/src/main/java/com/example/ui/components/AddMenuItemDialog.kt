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
import androidx.compose.material.icons.filled.QrCode2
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
import com.example.data.model.formatMinorUnitsForInput
import com.example.data.model.parsePriceInputToMinorUnits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMenuItemBottomSheet(
    currencyOption: CurrencyOption = CurrencyOption.INR,
    onDismiss: () -> Unit,
    onCreateItem: (
        name: String,
        description: String,
        category: MenuCategory,
        priceCents: Int,
        calories: Int,
        prepMinutes: Int,
        defaultModifier: String,
        imageUri: Uri?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceText by remember(currencyOption) {
        mutableStateOf(formatMinorUnitsForInput(19900, currencyOption))
    }
    var caloriesText by remember { mutableStateOf("640") }
    var prepText by remember { mutableStateOf("4") }
    var modifierText by remember { mutableStateOf("Classic") }
    var selectedCategory by remember { mutableStateOf(MenuCategory.BURGERS) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val foodPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.testTag("add_menu_item_sheet")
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
                        text = "New Fast Food Item & QR",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Upload food photo, set ${currencyOption.displayLabel} price & auto-generate QR",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_add_item_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            // Food Photo Picker Preview Card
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
                        imagePath = "",
                        pendingUri = selectedImageUri,
                        fallbackResId = categoryDrawableRes(selectedCategory),
                        contentDescription = "New food item preview",
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Food Item Photo",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (selectedImageUri != null) {
                                "Custom photo selected"
                            } else {
                                "Optional — upload from gallery"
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
                                .testTag("new_item_pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (selectedImageUri != null) "Change" else "Upload")
                        }
                        if (selectedImageUri != null) {
                            TextButton(
                                onClick = { selectedImageUri = null },
                                modifier = Modifier.testTag("new_item_remove_photo_button")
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
                            modifier = Modifier.testTag("new_item_cat_${category.name.lowercase()}")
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
                placeholder = { Text("e.g., Paneer Tikka Smash") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_item_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Short Description") },
                placeholder = { Text("Crispy patty, spiced sauce, toasted bun") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_item_desc_input")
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
                        .testTag("new_item_price_input")
                )
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter(Char::isDigit) },
                    label = { Text("Calories") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_item_cal_input")
                )
                OutlinedTextField(
                    value = prepText,
                    onValueChange = { prepText = it.filter(Char::isDigit) },
                    label = { Text("Prep (m)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_item_prep_input")
                )
            }

            OutlinedTextField(
                value = modifierText,
                onValueChange = { modifierText = it },
                label = { Text("Default Style / Modifier") },
                placeholder = { Text("Classic, Extra Spicy, Large") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_item_mod_input")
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
                    val cals = caloriesText.toIntOrNull() ?: 500
                    val prep = prepText.toIntOrNull() ?: 4
                    val desc = description.trim().ifEmpty {
                        "Freshly prepared ${selectedCategory.displayName.lowercase()} menu item."
                    }
                    onCreateItem(
                        cleanName,
                        desc,
                        selectedCategory,
                        minorUnits,
                        cals,
                        prep,
                        modifierText,
                        selectedImageUri
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_item_qr_button")
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text("Create Item & Generate QR Code")
            }
        }
    }
}
