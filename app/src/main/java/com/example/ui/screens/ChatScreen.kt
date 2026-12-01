package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.ChatMessage
import com.example.data.model.TeamMember
import com.example.ui.components.MemberAvatar
import com.example.ui.components.clearFocusOnTap
import com.example.ui.theme.IkarusBorder
import com.example.ui.theme.IkarusCardWhite
import com.example.ui.theme.IkarusCream
import com.example.ui.theme.IkarusDanger
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusMuted
import com.example.ui.theme.IkarusNavy
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangePressed
import com.example.ui.theme.IkarusOrangeSoft
import com.example.ui.theme.IkarusSlate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

private val CHAT_CHANNELS = listOf(
    "Genel",
    "Elektronik",
    "Yazılım",
    "Mekanik",
    "Tasarım",
    "PR",
    "ARGE",
    "Uçuş Dinamiği"
)

private data class PendingChatAttachment(
    val type: String,
    val name: String,
    val mimeType: String,
    val base64: String,
    val previewBitmap: ImageBitmap? = null
)

@Composable
fun ChatScreen(
    currentUser: TeamMember,
    selectedChannel: String,
    messages: List<ChatMessage>,
    onSelectChannel: (String) -> Unit,
    onSendMessage: (String, String, String, String, String) -> Unit,
    onTogglePinMessage: (ChatMessage) -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit,
    onNotifyError: (String) -> Unit,
    onBack: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var pendingAttachment by remember { mutableStateOf<PendingChatAttachment?>(null) }
    var fullScreenImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var messageToDelete by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    fun closeChatCleanly() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onBack()
    }

    BackHandler {
        closeChatCleanly()
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { encodeCompressedImage(context, uri) }
                if (loaded != null) {
                    pendingAttachment = loaded
                } else {
                    onNotifyError("Resim işlenemedi. Daha küçük bir görsel seçin.")
                }
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) { encodeFileAttachment(context, uri) }
                if (loaded != null) {
                    pendingAttachment = loaded
                } else {
                    onNotifyError("Dosya en fazla 550 KB boyutunda olabilir.")
                }
            }
        }
    }

    var previousMessageCount by remember(selectedChannel) { mutableIntStateOf(0) }
    LaunchedEffect(messages.size, selectedChannel) {
        if (messages.isNotEmpty() && messages.size > previousMessageCount) {
            listState.animateScrollToItem(messages.lastIndex)
        }
        previousMessageCount = messages.size
    }

    val pinnedMessages = remember(messages) { messages.filter { it.pinned } }

    fun submitCurrentMessage() {
        val att = pendingAttachment
        if (draft.isBlank() && att == null) return
        onSendMessage(
            draft,
            att?.type ?: "",
            att?.name ?: "",
            att?.mimeType ?: "",
            att?.base64 ?: ""
        )
        draft = ""
        pendingAttachment = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IkarusCream)
            .navigationBarsPadding()
            .imePadding()
            .clearFocusOnTap()
    ) {
        // Channel Header with Back, KeyboardHide & Channels
        Surface(
            color = IkarusCardWhite,
            border = BorderStroke(1.dp, IkarusBorder),
            modifier = Modifier.clearFocusOnTap()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { closeChatCleanly() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Sohbetten Çık",
                                tint = IkarusInk
                            )
                        }
                        Text(
                            text = "Ekip Sohbeti",
                            style = MaterialTheme.typography.headlineSmall,
                            color = IkarusInk
                        )
                    }

                    IconButton(
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_hide_keyboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardHide,
                            contentDescription = "Klavyeyi Gizle",
                            tint = IkarusSlate
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CHAT_CHANNELS.forEach { channel ->
                        FilterChip(
                            selected = selectedChannel == channel,
                            onClick = { onSelectChannel(channel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Tag,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(channel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IkarusOrangeSoft,
                                selectedLabelColor = IkarusOrangePressed,
                                selectedLeadingIconColor = IkarusOrange
                            )
                        )
                    }
                }
            }
        }

        // Pinned Message Banner
        if (pinnedMessages.isNotEmpty()) {
            val latestPinned = pinnedMessages.last()
            Surface(
                color = IkarusOrangeSoft,
                border = BorderStroke(1.dp, IkarusOrange.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val idx = messages.indexOfFirst { it.id == latestPinned.id }
                        if (idx >= 0) {
                            scope.launch { listState.animateScrollToItem(idx) }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = "Sabit Mesaj",
                        tint = IkarusOrangePressed,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sabitlenen Mesaj (${pinnedMessages.size}) • ${latestPinned.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IkarusOrangePressed
                        )
                        Text(
                            text = latestPinned.content.ifBlank {
                                latestPinned.attachmentName.ifBlank { "Ekli dosya / görsel" }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IkarusInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onTogglePinMessage(latestPinned) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Sabitlemeyi Kaldır",
                            tint = IkarusOrangePressed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clearFocusOnTap(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "#$selectedChannel kanalında henüz mesaj yok. İlk mesajı sen yaz!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IkarusSlate
                        )
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderMemberId == currentUser.id
                    val canDelete = currentUser.adminFlag || isMine
                    ChatMessageRow(
                        message = msg,
                        isMine = isMine,
                        canDelete = canDelete,
                        onTogglePin = { onTogglePinMessage(msg) },
                        onDelete = { messageToDelete = msg },
                        onOpenImage = { bmp -> fullScreenImage = bmp },
                        onOpenFile = {
                            val opened = openBase64Attachment(context, msg)
                            if (!opened) {
                                onNotifyError("Bu dosya açılamadı veya uygun uygulama bulunamadı.")
                            }
                        }
                    )
                }
            }
        }

        // Pending attachment preview strip
        pendingAttachment?.let { att ->
            Surface(
                color = IkarusCardWhite,
                border = BorderStroke(1.dp, IkarusBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (att.previewBitmap != null) {
                        Image(
                            bitmap = att.previewBitmap,
                            contentDescription = "Seçilen Resim",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = IkarusOrange
                        )
                    }
                    Text(
                        text = att.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = IkarusInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { pendingAttachment = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Eki Kaldır", tint = IkarusSlate)
                    }
                }
            }
        }

        // Message Composer with Image + File Pickers
        Surface(
            color = IkarusCardWhite,
            border = BorderStroke(1.dp, IkarusBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("chat_attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Resim Ekle",
                        tint = IkarusNavy
                    )
                }

                IconButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("chat_attach_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AttachFile,
                        contentDescription = "Dosya Ekle",
                        tint = IkarusNavy
                    )
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("#$selectedChannel mesaj...") },
                    singleLine = false,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitCurrentMessage() }),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = IkarusCream,
                        unfocusedContainerColor = IkarusCream,
                        focusedBorderColor = IkarusOrange,
                        unfocusedBorderColor = IkarusBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                IconButton(
                    onClick = { submitCurrentMessage() },
                    enabled = draft.isNotBlank() || pendingAttachment != null,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = IkarusOrange,
                        contentColor = Color.White,
                        disabledContainerColor = IkarusBorder,
                        disabledContentColor = IkarusMuted
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Gönder"
                    )
                }
            }
        }
    }

    fullScreenImage?.let { bmp ->
        Dialog(
            onDismissRequest = { fullScreenImage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { fullScreenImage = null },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Tam Ekran Görsel",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
            }
        }
    }
    messageToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { messageToDelete = null },
            title = { Text("Mesajı Sil") },
            text = {
                val preview = target.content.ifBlank {
                    target.attachmentName.ifBlank { "Ekli içerik" }
                }
                Text("\"${preview.take(80)}\" mesajı herkes için kalıcı olarak silinsin mi?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMessage(target)
                        messageToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IkarusDanger),
                    modifier = Modifier.testTag("confirm_delete_message_button")
                ) {
                    Text("Sil", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { messageToDelete = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun ChatMessageRow(
    message: ChatMessage,
    isMine: Boolean,
    canDelete: Boolean,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onOpenImage: (ImageBitmap) -> Unit,
    onOpenFile: () -> Unit
) {
    val decodedBitmap = remember(message.id, message.attachmentDataBase64) {
        if (message.attachmentType == "IMAGE" && message.attachmentDataBase64.isNotBlank()) {
            try {
                val bytes = Base64.decode(message.attachmentDataBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            MemberAvatar(
                fullName = message.senderName,
                size = 34.dp,
                backgroundColor = if (message.senderAdmin) IkarusOrange else IkarusNavy
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            color = if (isMine) IkarusNavy else IkarusCardWhite,
            border = if (message.pinned) {
                BorderStroke(1.5.dp, IkarusOrange)
            } else if (isMine) {
                null
            } else {
                BorderStroke(1.dp, IkarusBorder)
            }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMine) "Sen (${message.senderName})" else message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isMine) IkarusOrange else IkarusInk
                        )
                        if (message.senderRole.isNotBlank()) {
                            Text(
                                text = message.senderRole,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                color = if (isMine) Color(0xFF94A3B8) else IkarusSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (message.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (message.pinned) "Sabitlemeyi Kaldır" else "Mesajı Sabitle",
                                tint = if (message.pinned) IkarusOrange else if (isMine) Color(0xFF94A3B8) else IkarusMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (canDelete) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("chat_delete_message_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Mesajı Sil",
                                    tint = if (isMine) Color(0xFFFCA5A5) else IkarusDanger,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = message.attachmentName.ifBlank { "Paylaşılan Görsel" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenImage(decodedBitmap) }
                    )
                }

                if (message.attachmentType == "FILE" && message.attachmentName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMine) Color(0xFF1A2540) else IkarusCream,
                        border = BorderStroke(1.dp, if (isMine) Color(0xFF2D3C63) else IkarusBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenFile)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = IkarusOrange
                            )
                            Text(
                                text = message.attachmentName,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isMine) Color.White else IkarusInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = "Dosyayı Aç",
                                tint = IkarusOrange,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (message.content.isNotBlank()) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMine) Color.White else IkarusInk
                    )
                }

                Text(
                    text = message.timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = if (isMine) Color(0xFF94A3B8) else IkarusMuted,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

private fun queryFileDisplayName(context: Context, uri: Uri, fallback: String): String {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) {
            val name = cursor.getString(idx)
            if (!name.isNullOrBlank()) return name
        }
    }
    return fallback
}

private fun encodeCompressedImage(context: Context, uri: Uri): PendingChatAttachment? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val maxDimInt = 1024
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDimInt * 2 ||
            boundsOpts.outHeight / sampleSize > maxDimInt * 2
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val original = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val maxDim = 1024f
        val scale = minOf(1f, maxDim / maxOf(original.width, original.height))
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(original, targetW, targetH, true) else original

        var quality = 78
        var jpegBytes: ByteArray
        do {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            jpegBytes = baos.toByteArray()
            quality -= 12
        } while (jpegBytes.size > 480_000 && quality >= 30)

        if (jpegBytes.size > 580_000) return null
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val name = queryFileDisplayName(context, uri, "gorsel.jpg")
        PendingChatAttachment(
            type = "IMAGE",
            name = name,
            mimeType = "image/jpeg",
            base64 = b64,
            previewBitmap = scaled.asImageBitmap()
        )
    } catch (_: Exception) {
        null
    }
}

private fun encodeFileAttachment(context: Context, uri: Uri): PendingChatAttachment? {
    return try {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (bytes.size > 560_000) return null
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val name = queryFileDisplayName(context, uri, "dosya")
        PendingChatAttachment(
            type = "FILE",
            name = name,
            mimeType = mime,
            base64 = b64
        )
    } catch (_: Exception) {
        null
    }
}

private fun openBase64Attachment(context: Context, message: ChatMessage): Boolean {
    return try {
        val bytes = Base64.decode(message.attachmentDataBase64, Base64.DEFAULT)
        val dir = File(context.cacheDir, "chat_attachments").apply { mkdirs() }
        val safeName = message.attachmentName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").ifBlank { "dosya" }
        val file = File(dir, safeName)
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, message.attachmentMimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, message.attachmentName))
        true
    } catch (_: Exception) {
        false
    }
}
