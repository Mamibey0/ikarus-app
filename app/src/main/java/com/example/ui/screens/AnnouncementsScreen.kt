package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.TeamMember
import com.example.ui.components.IkarusCard
import com.example.ui.components.PermissionBadge
import com.example.ui.theme.IkarusCream
import com.example.ui.theme.IkarusDanger
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusMuted
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangeSoft
import com.example.ui.theme.IkarusSlate

@Composable
fun AnnouncementsScreen(
    currentUser: TeamMember,
    announcements: List<Announcement>,
    onAddAnnouncement: (String, String, Boolean) -> Unit,
    onTogglePin: (Announcement) -> Unit,
    onDeleteAnnouncement: (String) -> Unit
) {
    val canManage = currentUser.adminFlag || currentUser.canPostAnnouncement
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = IkarusCream,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = IkarusOrange,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_announcement_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Yeni Duyuru")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Duyurular",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IkarusInk
                        )
                        Text(
                            text = "${announcements.size} ekip duyurusu",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IkarusSlate
                        )
                    }
                    PermissionBadge(
                        text = if (canManage) "Duyuru Yetkiniz Açık" else "Salt Okunur",
                        active = canManage
                    )
                }
            }

            if (announcements.isEmpty()) {
                item {
                    IkarusCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = null,
                                tint = IkarusOrange,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Henüz duyuru yok",
                                style = MaterialTheme.typography.titleMedium,
                                color = IkarusInk
                            )
                            Text(
                                text = "Yetkili ekip üyeleri buradan tüm takıma duyuru yayınlayabilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IkarusSlate
                            )
                        }
                    }
                }
            } else {
                items(announcements, key = { it.id }) { item ->
                    IkarusCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(18.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (item.pinned) IkarusOrange else Color(0xFFCBD5E1))
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (item.pinned) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = IkarusOrangeSoft
                                            ) {
                                                Text(
                                                    text = "SABİT",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = IkarusOrange
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = IkarusInk
                                        )
                                    }
                                    if (canManage) {
                                        Row {
                                            IconButton(onClick = { onTogglePin(item) }) {
                                                Icon(
                                                    imageVector = if (item.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                    contentDescription = "Sabitle",
                                                    tint = if (item.pinned) IkarusOrange else IkarusSlate
                                                )
                                            }
                                            IconButton(onClick = { onDeleteAnnouncement(item.id) }) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Duyuruyu Sil",
                                                    tint = IkarusDanger
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = item.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IkarusInk.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${item.authorName} (${item.authorRole}) · ${item.dateLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                                    color = IkarusMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAnnouncementDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { title, content, pinned ->
                onAddAnnouncement(title, content, pinned)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateAnnouncementDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var isPinned by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Ekip Duyurusu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Duyuru Başlığı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_title_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Duyuru Metni") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_content_input")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it },
                        colors = CheckboxDefaults.colors(checkedColor = IkarusOrange)
                    )
                    Text("Üst kısma sabitle", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, isPinned) },
                enabled = title.isNotBlank() && content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = IkarusOrange),
                modifier = Modifier.testTag("save_announcement_button")
            ) {
                Text("Yayınla")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}
