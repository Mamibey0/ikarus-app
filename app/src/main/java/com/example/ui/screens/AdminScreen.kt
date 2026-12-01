package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TeamMember
import com.example.data.model.TeamNotification
import com.example.ui.components.IkarusCard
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

private val TEAM_ROLE_PRESETS = listOf(
    "Uçuş Dinamiği Sorumlusu",
    "Mekanik Sorumlusu",
    "ARGE Sorumlusu",
    "Yazılım Sorumlusu",
    "PR Sorumlusu",
    "Tasarım Sorumlusu",
    "Takım Kaptanı",
    "Takım Kaptan Yardımcısı"
)

@Composable
fun AdminScreen(
    currentUser: TeamMember,
    members: List<TeamMember>,
    notifications: List<TeamNotification>,
    onAddMember: (String, String, String, String, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onUpdatePermissions: (TeamMember, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onUpdateCredentials: (TeamMember, String, String) -> Unit,
    onDeleteMember: (TeamMember) -> Unit,
    onSendDirectNotification: (String, String, String, String) -> Unit
) {
    val canManageMembers = currentUser.adminFlag
    val canSendNotifications = currentUser.adminFlag || currentUser.canSendNotification

    if (!canManageMembers && !canSendNotifications) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(IkarusCream)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.AdminPanelSettings,
                contentDescription = null,
                tint = IkarusOrange
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Yetki Gerekli",
                style = MaterialTheme.typography.titleLarge,
                color = IkarusInk
            )
            Text(
                text = "Üye yönetimi yalnızca Muhammed içindir; bildirim gönderimi ise yetkilendirilen üyeler içindir.",
                style = MaterialTheme.typography.bodyMedium,
                color = IkarusSlate
            )
        }
        return
    }

    var showAddMemberDialog by remember { mutableStateOf(false) }
    var credentialTarget by remember { mutableStateOf<TeamMember?>(null) }

    Scaffold(
        containerColor = IkarusCream,
        floatingActionButton = {
            if (canManageMembers) {
                FloatingActionButton(
                    onClick = { showAddMemberDialog = true },
                    containerColor = IkarusOrange,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_add_member_fab")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Üye Ekle")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .clearFocusOnTap(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (canManageMembers) "Yönetim & Bildirim Paneli" else "Bildirim Gönderme Paneli",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IkarusInk
                        )
                        Text(
                            text = if (canManageMembers)
                                "${members.size} kayıtlı üye • Üye ekle, giriş/yetki düzenle ve bildirim yolla"
                            else
                                "Takım kaptanı ve yetkili üyeler için doğrudan cihaz bildirimi",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IkarusSlate
                        )
                    }
                    if (canManageMembers) {
                        Button(
                            onClick = { showAddMemberDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = IkarusOrange),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("admin_add_member_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Üye Ekle")
                        }
                    }
                }
            }

            if (canSendNotifications) {
                item {
                    DirectNotificationSenderCard(
                        members = members,
                        recentNotifications = notifications.take(4),
                        onSend = onSendDirectNotification
                    )
                }
            }

            if (canManageMembers) {
                item {
                    IkarusCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = IkarusOrange
                                )
                                Text(
                                    text = "Online Sunucu Senkronizasyonu Aktif",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IkarusInk
                                )
                            }
                            Text(
                                text = "Eklediğiniz üyeler, duyurular, görevler, mesajlar ve bildirimler Cloud Firestore üzerinden tüm ekip telefonlarında anlık çalışır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IkarusSlate
                            )
                            HorizontalDivider(color = IkarusBorder)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    tint = IkarusNavy
                                )
                                Text(
                                    text = "Telefonlara APK İndirme & Kurulum",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IkarusInk
                                )
                            }
                            Text(
                                text = "Ekip telefonlarına kurmak için AI Studio sağ üst ayar menüsünden APK Oluştur (Generate APK) seçeneği ile kurulum dosyasını indirip paylaşabilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IkarusSlate
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "EKİP ÜYELERİ VE YETKİLERİ",
                        style = MaterialTheme.typography.labelMedium,
                        color = IkarusSlate
                    )
                }

                items(members, key = { it.id }) { member ->
                    IkarusCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MemberAvatar(
                                        fullName = member.fullName,
                                        size = 44.dp,
                                        backgroundColor = if (member.adminFlag) IkarusOrange else IkarusNavy
                                    )
                                    Column {
                                        Text(
                                            text = member.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = IkarusInk
                                        )
                                        Text(
                                            text = "@${member.username} • ${member.roleTitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IkarusSlate
                                        )
                                    }
                                }

                                Row {
                                    IconButton(
                                        onClick = { credentialTarget = member },
                                        modifier = Modifier.testTag("edit_credentials_${member.username}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Kullanıcı Adı ve Şifre Düzenle",
                                            tint = IkarusNavy
                                        )
                                    }
                                    if (!member.adminFlag) {
                                        IconButton(onClick = { onDeleteMember(member) }) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Üyeyi Çıkar",
                                                tint = IkarusDanger
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = IkarusBorder)

                            PermissionSwitchRow(
                                title = "Duyuru Yetkisi",
                                subtitle = "Ekip duyurusu paylaşabilir ve sabitleyebilir",
                                checked = member.adminFlag || member.canPostAnnouncement,
                                enabled = !member.adminFlag,
                                onCheckedChange = { checked ->
                                    onUpdatePermissions(
                                        member,
                                        checked,
                                        member.canEditSchedule,
                                        member.canSendNotification,
                                        member.canDisableReminders
                                    )
                                }
                            )

                            PermissionSwitchRow(
                                title = "Program Düzenleme Yetkisi",
                                subtitle = "Üyelerin haftalık programına görev ekleyip düzenleyebilir",
                                checked = member.adminFlag || member.canEditSchedule,
                                enabled = !member.adminFlag,
                                onCheckedChange = { checked ->
                                    onUpdatePermissions(
                                        member,
                                        member.canPostAnnouncement,
                                        checked,
                                        member.canSendNotification,
                                        member.canDisableReminders
                                    )
                                }
                            )

                            PermissionSwitchRow(
                                title = "Bildirim Gönderme Yetkisi",
                                subtitle = "Seçilen üyenin telefonuna doğrudan bildirim gönderebilir",
                                checked = member.adminFlag || member.canSendNotification,
                                enabled = !member.adminFlag,
                                onCheckedChange = { checked ->
                                    onUpdatePermissions(
                                        member,
                                        member.canPostAnnouncement,
                                        member.canEditSchedule,
                                        checked,
                                        member.canDisableReminders
                                    )
                                }
                            )

                            PermissionSwitchRow(
                                title = "Hatırlatıcı Kapatma İzni",
                                subtitle = "Ayarlardan hatırlatıcıları ve bildirimleri kapatabilir",
                                checked = member.adminFlag || member.canDisableReminders,
                                enabled = !member.adminFlag,
                                onCheckedChange = { checked ->
                                    onUpdatePermissions(
                                        member,
                                        member.canPostAnnouncement,
                                        member.canEditSchedule,
                                        member.canSendNotification,
                                        checked
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddMemberDialog) {
        AddMemberDialog(
            onDismiss = { showAddMemberDialog = false },
            onSave = { name, role, username, password, canAnnounce, canSchedule, canNotify, canDisableRem ->
                onAddMember(name, role, username, password, canAnnounce, canSchedule, canNotify, canDisableRem)
                showAddMemberDialog = false
            }
        )
    }

    credentialTarget?.let { target ->
        EditCredentialsDialog(
            member = target,
            onDismiss = { credentialTarget = null },
            onSave = { newUser, newPass ->
                onUpdateCredentials(target, newUser, newPass)
                credentialTarget = null
            }
        )
    }
}

@Composable
private fun DirectNotificationSenderCard(
    members: List<TeamMember>,
    recentNotifications: List<TeamNotification>,
    onSend: (String, String, String, String) -> Unit
) {
    var selectedTargetId by remember {
        mutableStateOf(members.firstOrNull { !it.adminFlag }?.id ?: "ALL")
    }
    LaunchedEffect(members) {
        if (selectedTargetId != "ALL" && members.none { it.id == selectedTargetId }) {
            selectedTargetId = members.firstOrNull { !it.adminFlag }?.id ?: "ALL"
        }
    }
    var customTitle by remember { mutableStateOf("İkarus Bildirim") }
    var message by remember { mutableStateOf("") }

    val selectedTargetName = if (selectedTargetId == "ALL") {
        "Tüm Ekip"
    } else {
        members.firstOrNull { it.id == selectedTargetId }?.fullName ?: "Tüm Ekip"
    }

    IkarusCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IkarusOrangeSoft
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = IkarusOrange,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column {
                    Text(
                        text = "Kişiye Özel Bildirim Gönder",
                        style = MaterialTheme.typography.titleMedium,
                        color = IkarusInk
                    )
                    Text(
                        text = "Seçilen hesabın açık olduğu telefona anında düz bildirim yollar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = IkarusSlate
                    )
                }
            }

            Text(
                text = "Kişi Seç:",
                style = MaterialTheme.typography.labelMedium,
                color = IkarusInk
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                members.forEach { member ->
                    FilterChip(
                        selected = selectedTargetId == member.id,
                        onClick = { selectedTargetId = member.id },
                        label = { Text("${member.fullName} (@${member.username})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IkarusOrangeSoft,
                            selectedLabelColor = IkarusOrangePressed
                        ),
                        modifier = Modifier.testTag("notify_target_${member.username}")
                    )
                }
                FilterChip(
                    selected = selectedTargetId == "ALL",
                    onClick = { selectedTargetId = "ALL" },
                    label = { Text("Tüm Ekip") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IkarusOrangeSoft,
                        selectedLabelColor = IkarusOrangePressed
                    ),
                    modifier = Modifier.testTag("notify_target_all")
                )
            }

            OutlinedTextField(
                value = customTitle,
                onValueChange = { customTitle = it },
                label = { Text("Bildirim Başlığı") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = IkarusCardWhite,
                    unfocusedContainerColor = IkarusCardWhite,
                    focusedBorderColor = IkarusOrange,
                    unfocusedBorderColor = IkarusBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Bildirimde Ne Yazsın?") },
                placeholder = { Text("Örn: $selectedTargetName atölyeye gelir misin?") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = IkarusCardWhite,
                    unfocusedContainerColor = IkarusCardWhite,
                    focusedBorderColor = IkarusOrange,
                    unfocusedBorderColor = IkarusBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_notification_message_input")
            )

            Button(
                onClick = {
                    onSend(selectedTargetId, selectedTargetName, customTitle, message)
                    message = ""
                },
                enabled = message.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = IkarusOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_send_notification_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("$selectedTargetName Cihazına Gönder", fontWeight = FontWeight.Bold)
            }

            if (recentNotifications.isNotEmpty()) {
                HorizontalDivider(color = IkarusBorder)
                Text(
                    text = "SON GÖNDERİLEN BİLDİRİMLER",
                    style = MaterialTheme.typography.labelSmall,
                    color = IkarusMuted
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentNotifications.forEach { notif ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IkarusCream,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${notif.targetMemberName} • ${notif.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IkarusInk
                                )
                                Text(
                                    text = notif.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IkarusSlate
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = IkarusInk
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IkarusSlate
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IkarusOrange
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMemberDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var roleTitle by remember { mutableStateOf(TEAM_ROLE_PRESETS.first()) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var canPostAnnouncement by remember { mutableStateOf(false) }
    var canEditSchedule by remember { mutableStateOf(false) }
    var canSendNotification by remember { mutableStateOf(false) }
    var canDisableReminders by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Ekip Üyesi Ekle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Üye İsmi") },
                    placeholder = { Text("Örn: Ahmet Kaya") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_member_name_input")
                )

                Text(
                    text = "Mevki / Birim Seç:",
                    style = MaterialTheme.typography.labelMedium,
                    color = IkarusInk
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TEAM_ROLE_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = roleTitle == preset,
                            onClick = { roleTitle = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IkarusOrangeSoft,
                                selectedLabelColor = IkarusOrangePressed
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    label = { Text("Seçili Mevki / Özel Ünvan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Kullanıcı Adı") },
                    placeholder = { Text("Örn: ahmet") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_member_username_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Şifre (en az 4 karakter)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_member_password_input")
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IkarusCream
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Duyuru Yetkisi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Switch(
                                checked = canPostAnnouncement,
                                onCheckedChange = { canPostAnnouncement = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IkarusOrange)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Program Düzenleme Yetkisi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Switch(
                                checked = canEditSchedule,
                                onCheckedChange = { canEditSchedule = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IkarusOrange)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bildirim Gönderme Yetkisi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Switch(
                                checked = canSendNotification,
                                onCheckedChange = { canSendNotification = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IkarusOrange)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hatırlatıcı Kapatma İzni", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Switch(
                                checked = canDisableReminders,
                                onCheckedChange = { canDisableReminders = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IkarusOrange)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        fullName,
                        roleTitle,
                        username,
                        password,
                        canPostAnnouncement,
                        canEditSchedule,
                        canSendNotification,
                        canDisableReminders
                    )
                },
                enabled = fullName.isNotBlank() && username.isNotBlank() && password.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = IkarusOrange),
                modifier = Modifier.testTag("admin_save_member_button")
            ) {
                Text("Üyeyi Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun EditCredentialsDialog(
    member: TeamMember,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var newUsername by remember(member.id) { mutableStateOf(member.username) }
    var newPassword by remember { mutableStateOf("") }
    val isValid = newUsername.trim().length >= 3 &&
        !newUsername.trim().contains(" ") &&
        (newPassword.isEmpty() || newPassword.length >= 4)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${member.fullName} Giriş Bilgileri") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newUsername,
                    onValueChange = { newUsername = it },
                    label = { Text("Kullanıcı Adı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_credentials_username_input")
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Yeni Şifre (boş bırakılırsa değişmez)") },
                    placeholder = { Text("En az 4 karakter") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_credentials_password_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(newUsername, newPassword) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = IkarusOrange),
                modifier = Modifier.testTag("edit_credentials_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
