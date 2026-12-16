package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.NotePageEntity

private data class PaperColorOption(
    val id: String,
    val argb: Long?,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageEditorScreen(
    existingPage: NotePageEntity?,
    initialPageId: Long,
    onSavePage: (
        existingId: Long,
        title: String,
        content: String,
        paperColorArgb: Long?,
        createdAt: Long?,
        showToast: Boolean,
        onSaved: (Long) -> Unit
    ) -> Unit,
    onShareText: (title: String, content: String) -> Unit,
    onDeletePage: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentPageId by remember(initialPageId) { mutableLongStateOf(initialPageId) }
    var initializedFromDb by remember(initialPageId) { mutableStateOf(false) }

    var title by remember(initialPageId) { mutableStateOf("") }
    var content by remember(initialPageId) { mutableStateOf("") }
    var paperColorArgb by remember(initialPageId) { mutableStateOf<Long?>(null) }
    var createdAt by remember(initialPageId) { mutableStateOf<Long?>(null) }
    var fontSizeStep by remember { mutableIntStateOf(1) } // 0=15sp, 1=17sp, 2=20sp
    var showDeleteDialog by remember { mutableStateOf(false) }

    val contentFocusRequester = remember { FocusRequester() }

    LaunchedEffect(existingPage?.id) {
        if (existingPage != null && !initializedFromDb) {
            title = existingPage.title
            content = existingPage.content
            paperColorArgb = existingPage.paperColorArgb
            createdAt = existingPage.createdAt
            currentPageId = existingPage.id
            initializedFromDb = true
        }
    }

    LaunchedEffect(initialPageId) {
        if (initialPageId == 0L) {
            contentFocusRequester.requestFocus()
        }
    }

    val paperOptions = remember {
        listOf(
            PaperColorOption("default", null, Color(0xFFFAF8F5)),
            PaperColorOption("cream", 0xFFFFFBF0, Color(0xFFFFFBF0)),
            PaperColorOption("sky", 0xFFEAF4FC, Color(0xFFEAF4FC)),
            PaperColorOption("mint", 0xFFE8F6EF, Color(0xFFE8F6EF)),
            PaperColorOption("rose", 0xFFFDF0F2, Color(0xFFFDF0F2)),
            PaperColorOption("sand", 0xFFF9EFE2, Color(0xFFF9EFE2)),
            PaperColorOption("night", 0xFF151822, Color(0xFF151822))
        )
    }

    val paperBg = paperColorArgb?.let { Color(it.toInt()) } ?: MaterialTheme.colorScheme.background
    val isDarkPaper = paperColorArgb?.let { Color(it.toInt()).luminance() < 0.45f }
        ?: (MaterialTheme.colorScheme.background.luminance() < 0.45f)
    val inkColor = if (isDarkPaper) Color(0xFFF4F1EC) else Color(0xFF1A1917)
    val hintColor = inkColor.copy(alpha = 0.45f)

    val bodyFontSp = when (fontSizeStep) {
        0 -> 15.sp
        2 -> 20.sp
        else -> 17.sp
    }

    val wordCount = remember(content) {
        content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val charCount = content.length

    val saveAndGoBack: () -> Unit = {
        val hasChanges = existingPage == null && (title.isNotBlank() || content.isNotBlank()) ||
            (existingPage != null && (
                title.trim() != existingPage.title ||
                    content != existingPage.content ||
                    paperColorArgb != existingPage.paperColorArgb
                ))
        if (hasChanges && (title.isNotBlank() || content.isNotBlank())) {
            onSavePage(currentPageId, title, content, paperColorArgb, createdAt, false) { savedId ->
                currentPageId = savedId
            }
        }
        onBack()
    }

    BackHandler(onBack = saveAndGoBack)

    Scaffold(
        containerColor = paperBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (currentPageId > 0L) R.string.page_edit_title else R.string.page_create_new
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = inkColor
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = saveAndGoBack,
                        modifier = Modifier.testTag("page_editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = inkColor
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { fontSizeStep = (fontSizeStep + 1) % 3 },
                        modifier = Modifier.testTag("page_font_size_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FormatSize,
                            contentDescription = stringResource(R.string.page_font_size),
                            tint = inkColor
                        )
                    }
                    if (title.isNotBlank() || content.isNotBlank()) {
                        IconButton(
                            onClick = { onShareText(title, content) },
                            modifier = Modifier.testTag("page_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.action_share),
                                tint = inkColor
                            )
                        }
                    }
                    if (currentPageId > 0L) {
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("page_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = inkColor
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onSavePage(currentPageId, title, content, paperColorArgb, createdAt, true) { savedId ->
                                currentPageId = savedId
                            }
                        },
                        enabled = title.isNotBlank() || content.isNotBlank(),
                        modifier = Modifier.testTag("page_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.action_save),
                            tint = if (title.isNotBlank() || content.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                hintColor
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = paperBg)
            )
        },
        bottomBar = {
            Surface(
                color = paperBg,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Column {
                    HorizontalDivider(color = inkColor.copy(alpha = 0.12f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.page_word_char_count, wordCount, charCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = inkColor.copy(alpha = 0.65f)
                        )
                        Text(
                            text = stringResource(R.string.offline_ready_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Paper Color Swatches Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(paperOptions, key = { it.id }) { option ->
                    val isSelected = paperColorArgb == option.argb
                    val checkTint = if (option.color.luminance() < 0.45f) Color.White else Color.Black
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(option.color)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else inkColor.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .clickable { paperColorArgb = option.argb }
                            .testTag("page_paper_${option.id}")
                    ) {
                        if (option.argb == null) {
                            Icon(
                                imageVector = Icons.Filled.FormatColorReset,
                                contentDescription = stringResource(R.string.bg_color_default),
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else checkTint,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = checkTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = inkColor.copy(alpha = 0.1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // Title Input
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (title.isEmpty()) {
                        Text(
                            text = stringResource(R.string.page_title_placeholder),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = hintColor
                            )
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = inkColor
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("page_title_input")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Body Free-Typing Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(480.dp)
                ) {
                    if (content.isEmpty()) {
                        Text(
                            text = stringResource(R.string.page_content_placeholder),
                            style = TextStyle(
                                fontSize = bodyFontSp,
                                lineHeight = bodyFontSp * 1.45f,
                                color = hintColor
                            )
                        )
                    }
                    BasicTextField(
                        value = content,
                        onValueChange = { content = it },
                        textStyle = TextStyle(
                            fontSize = bodyFontSp,
                            lineHeight = bodyFontSp * 1.45f,
                            color = inkColor
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(contentFocusRequester)
                            .testTag("page_content_input")
                    )
                }
            }
        }
    }

    if (showDeleteDialog && currentPageId > 0L) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.page_delete_title)) },
            text = { Text(stringResource(R.string.page_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeletePage(currentPageId)
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete_forever))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
