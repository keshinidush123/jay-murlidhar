package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PhotoEntity
import com.example.ui.components.EmptyGalleryState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecureFolderScreen(
    hasPin: Boolean,
    isUnlocked: Boolean,
    lockedPhotos: List<PhotoEntity>,
    onBack: () -> Unit,
    onSetupPin: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onChangePin: (String) -> Unit,
    onLockNow: () -> Unit,
    onPhotoClick: (index: Int) -> Unit,
    onUnlockPhoto: (Long) -> Unit,
    onTrashPhoto: (Long) -> Unit,
    onImportToVault: () -> Unit
) {
    var isChangingPin by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.secure_folder_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("secure_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (isUnlocked && !isChangingPin) {
                        IconButton(
                            onClick = { isChangingPin = true },
                            modifier = Modifier.testTag("secure_change_pin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = stringResource(R.string.secure_change_pin)
                            )
                        }
                        IconButton(
                            onClick = onLockNow,
                            modifier = Modifier.testTag("secure_lock_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.secure_lock_now)
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (isUnlocked && !isChangingPin) {
                FloatingActionButton(
                    onClick = onImportToVault,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("secure_import_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.action_import_photos)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                !hasPin || isChangingPin -> {
                    PinSetupPad(
                        isChanging = isChangingPin,
                        onPinConfirmed = { newPin ->
                            if (isChangingPin) {
                                onChangePin(newPin)
                                isChangingPin = false
                            } else {
                                onSetupPin(newPin)
                            }
                        }
                    )
                }

                !isUnlocked -> {
                    PinUnlockPad(
                        onVerifyPin = onVerifyPin
                    )
                }

                lockedPhotos.isEmpty() -> {
                    EmptyGalleryState(
                        icon = Icons.Filled.Lock,
                        title = stringResource(R.string.secure_empty_title),
                        subtitle = stringResource(R.string.secure_empty_subtitle),
                        actionLabel = stringResource(R.string.action_import_photos),
                        onActionClick = onImportToVault
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 132.dp),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 12.dp,
                            bottom = 96.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(lockedPhotos, key = { _, p -> p.id }) { index, photo ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onPhotoClick(index) }
                                    .testTag("secure_photo_card_${photo.id}")
                            ) {
                                AsyncImage(
                                    model = photo.uriString,
                                    contentDescription = photo.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                            )
                                        )
                                        .padding(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        IconButton(
                                            onClick = { onUnlockPhoto(photo.id) },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.2f))
                                                .testTag("unlock_photo_${photo.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LockOpen,
                                                contentDescription = stringResource(R.string.secure_unlock_photo),
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onTrashPhoto(photo.id) },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.2f))
                                                .testTag("trash_secure_photo_${photo.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = stringResource(R.string.action_delete),
                                                tint = Color(0xFFFF9B9B),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinSetupPad(
    isChanging: Boolean,
    onPinConfirmed: (String) -> Unit
) {
    var firstPin by remember { mutableStateOf<String?>(null) }
    var currentInput by remember { mutableStateOf("") }
    var mismatchError by remember { mutableStateOf(false) }

    val heading = when {
        firstPin != null -> stringResource(R.string.secure_confirm_pin_title)
        isChanging -> stringResource(R.string.secure_new_pin_title)
        else -> stringResource(R.string.secure_create_pin_title)
    }

    PinKeypadLayout(
        title = heading,
        subtitle = stringResource(R.string.secure_pin_offline_hint),
        pinLength = currentInput.length,
        errorText = if (mismatchError) stringResource(R.string.secure_pin_mismatch) else null,
        onDigit = { digit ->
            mismatchError = false
            if (currentInput.length < 4) {
                val updated = currentInput + digit
                currentInput = updated
                if (updated.length == 4) {
                    val savedFirst = firstPin
                    if (savedFirst == null) {
                        firstPin = updated
                        currentInput = ""
                    } else if (savedFirst == updated) {
                        onPinConfirmed(updated)
                    } else {
                        mismatchError = true
                        firstPin = null
                        currentInput = ""
                    }
                }
            }
        },
        onBackspace = {
            mismatchError = false
            if (currentInput.isNotEmpty()) {
                currentInput = currentInput.dropLast(1)
            }
        }
    )
}

@Composable
private fun PinUnlockPad(
    onVerifyPin: (String) -> Boolean
) {
    var currentInput by remember { mutableStateOf("") }
    var wrongPinError by remember { mutableStateOf(false) }

    PinKeypadLayout(
        title = stringResource(R.string.secure_enter_pin_title),
        subtitle = stringResource(R.string.secure_pin_offline_hint),
        pinLength = currentInput.length,
        errorText = if (wrongPinError) stringResource(R.string.secure_pin_incorrect) else null,
        onDigit = { digit ->
            wrongPinError = false
            if (currentInput.length < 4) {
                val updated = currentInput + digit
                currentInput = updated
                if (updated.length == 4) {
                    if (!onVerifyPin(updated)) {
                        wrongPinError = true
                        currentInput = ""
                    }
                }
            }
        },
        onBackspace = {
            wrongPinError = false
            if (currentInput.isNotEmpty()) {
                currentInput = currentInput.dropLast(1)
            }
        }
    )
}

@Composable
private fun PinKeypadLayout(
    title: String,
    subtitle: String,
    pinLength: Int,
    errorText: String?,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { index ->
                val filled = index < pinLength
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .border(
                            width = 2.dp,
                            color = if (errorText != null) MaterialTheme.colorScheme.error
                            else if (filled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                )
            }
        }

        AnimatedVisibility(visible = errorText != null) {
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "back")
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(modifier = Modifier.size(68.dp))
                            "back" -> {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onBackspace)
                                        .testTag("pin_key_backspace")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = stringResource(R.string.action_back),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            else -> {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .clickable { onDigit(key) }
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
