package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ShopkeeperAccountEntity
import com.example.ui.components.ShopkeeperAvatar

@Composable
fun ShopkeeperAccountScreen(
    existingAccount: ShopkeeperAccountEntity?,
    onSaveAccount: (
        shopName: String,
        ownerName: String,
        phoneNumber: String,
        identityNumber: String,
        email: String,
        address: String,
        newPhotoUri: Uri?,
        removeExistingPhoto: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var shopName by rememberSaveable(existingAccount?.updatedAtMillis) {
        mutableStateOf(existingAccount?.shopName.orEmpty())
    }
    var ownerName by rememberSaveable(existingAccount?.updatedAtMillis) {
        mutableStateOf(existingAccount?.ownerName.orEmpty())
    }
    var phoneNumber by rememberSaveable(existingAccount?.updatedAtMillis) {
        mutableStateOf(existingAccount?.phoneNumber.orEmpty())
    }
    var identityNumber by rememberSaveable(existingAccount?.updatedAtMillis) {
        mutableStateOf(existingAccount?.identityNumber.orEmpty())
    }
    var email by rememberSaveable(existingAccount?.updatedAtMillis) {
        mutableStateOf(existingAccount?.email.orEmpty())
    }
    var address by rememberSaveable(existingAccount?.updatedAtMillis) {
        mutableStateOf(existingAccount?.address.orEmpty())
    }

    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var removeExistingPhoto by rememberSaveable(existingAccount?.updatedAtMillis) {
        mutableStateOf(false)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val savedPhotoPath = if (removeExistingPhoto) "" else existingAccount?.profilePhotoPath.orEmpty()
    val hasAnyPhoto = pendingPhotoUri != null || savedPhotoPath.isNotBlank()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPhotoUri = uri
            removeExistingPhoto = false
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.shopkeeper_account_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Live Identity Badge & Profile Photo Preview
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shopkeeper_identity_preview_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("shopkeeper_pfp_picker_avatar")
                        ) {
                            ShopkeeperAvatar(
                                photoPath = savedPhotoPath,
                                pendingPhotoUri = pendingPhotoUri,
                                fallbackName = ownerName.ifBlank { shopName },
                                size = 92.dp,
                                updatedAtMillis = existingAccount?.updatedAtMillis ?: 0L,
                                borderColor = MaterialTheme.colorScheme.primary
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Change profile photo",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = shopName.ifBlank { "Your Fast-Food Outlet" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ownerName.ifBlank { "Shopkeeper Name" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (phoneNumber.isNotBlank() || identityNumber.isNotBlank()) {
                                val metaLine = listOfNotNull(
                                    phoneNumber.takeIf { it.isNotBlank() },
                                    identityNumber.takeIf { it.isNotBlank() }?.let { "ID: $it" }
                                ).joinToString(" • ")
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Add phone, ID number & photo",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("choose_pfp_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasAnyPhoto) "Change PFP" else "Upload PFP")
                        }
                        if (hasAnyPhoto) {
                            OutlinedButton(
                                onClick = {
                                    pendingPhotoUri = null
                                    removeExistingPhoto = true
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("remove_pfp_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Remove photo",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Remove")
                            }
                        }
                    }
                }
            }

            // Shopkeeper Identity Form
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Shopkeeper Identity & Contact",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = shopName,
                        onValueChange = {
                            shopName = it
                            validationError = null
                        },
                        label = { Text("Shop / Outlet Name") },
                        placeholder = { Text("e.g. Bite Express Grill") },
                        leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_name_input")
                    )

                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = {
                            ownerName = it
                            validationError = null
                        },
                        label = { Text("Shopkeeper Name") },
                        placeholder = { Text("Full name of owner or manager") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_name_input")
                    )

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = {
                            phoneNumber = it
                            validationError = null
                        },
                        label = { Text("Phone / Mobile Number") },
                        placeholder = { Text("e.g. +1 555 234 5678") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phone_number_input")
                    )

                    OutlinedTextField(
                        value = identityNumber,
                        onValueChange = {
                            identityNumber = it
                            validationError = null
                        },
                        label = { Text("Identity / Shop ID / GST / License No.") },
                        placeholder = { Text("e.g. SHOP-4092 or Tax/ID Number") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("identity_number_input")
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Business Email (Optional)") },
                        placeholder = { Text("shop@example.com") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_input")
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Shop Address / Counter Location (Optional)") },
                        placeholder = { Text("e.g. Stall 4, Food Court Main St") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        maxLines = 2,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("address_input")
                    )

                    validationError?.let { errorMsg ->
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val hasCoreField = shopName.isNotBlank() ||
                        ownerName.isNotBlank() ||
                        phoneNumber.isNotBlank() ||
                        identityNumber.isNotBlank()
                    if (!hasCoreField && !hasAnyPhoto) {
                        validationError = "Please enter at least a shop name, owner name, phone number, ID number, or profile photo."
                    } else {
                        onSaveAccount(
                            shopName,
                            ownerName,
                            phoneNumber,
                            identityNumber,
                            email,
                            address,
                            pendingPhotoUri,
                            removeExistingPhoto
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_shopkeeper_account_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Shopkeeper Account")
            }
        }
    }
}
