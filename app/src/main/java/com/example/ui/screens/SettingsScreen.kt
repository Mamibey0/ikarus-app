package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.TeamMember
import com.example.service.ReminderScheduler
import com.example.ui.components.IkarusCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.PermissionBadge
import com.example.ui.theme.IkarusBorder
import com.example.ui.theme.IkarusCream
import com.example.ui.theme.IkarusDanger
import com.example.ui.theme.IkarusDangerSoft
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusNavy
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangePressed
import com.example.ui.theme.IkarusOrangeSoft
import com.example.ui.theme.IkarusSlate
import com.example.ui.theme.IkarusSuccess
import com.example.ui.theme.IkarusSuccessSoft

@Composable
fun SettingsScreen(
    currentUser: TeamMember,
    reminderEnabled: Boolean,
    reminderIntervalMinutes: Int,
    systemNotificationsBlocked: Boolean,
    onToggleReminders: (Boolean) -> Unit,
    onSetReminderInterval: (Int) -> Unit,
    onTriggerTestReminder: () -> Unit,
    onRecheckNotifications: () -> Unit
) {
    val context = LocalContext.current
    val canDisableReminders = currentUser.adminFlag || currentUser.canDisableReminders

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRecheckNotifications()
        if (granted) {
            onTriggerTestReminder()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IkarusCream),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "UYGULAMA AYARLARI",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = IkarusOrange
                )
                Text(
                    text = "Ayarlar ve Hatırlatıcılar",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IkarusInk
                )
                Text(
                    text = "Program hatırlatıcıları ve telefon bildirim izinleri",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IkarusSlate
                )
            }
        }

        // User Account Info Card
        item {
            IkarusCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MemberAvatar(
                        fullName = currentUser.fullName,
                        size = 46.dp,
                        backgroundColor = if (currentUser.adminFlag) IkarusOrange else IkarusNavy
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentUser.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = IkarusInk
                        )
                        Text(
                            text = "@${currentUser.username} • ${currentUser.roleTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = IkarusSlate
                        )
                    }
                    PermissionBadge(
                        text = if (canDisableReminders) "Kapatma İzinli" else "Bildirim Zorunlu",
                        active = canDisableReminders
                    )
                }
            }
        }

        // Continuous Program Reminder Card (moved here from ScheduleScreen)
        item {
            IkarusCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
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
                                    text = "Sürekli Program Hatırlatıcısı",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IkarusInk
                                )
                                Text(
                                    text = if (reminderEnabled)
                                        "Tamamlanmayan görevlerin her $reminderIntervalMinutes dakikada bir hatırlatılır."
                                    else "Otomatik hatırlatıcılar duraklatıldı.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IkarusSlate
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { checked ->
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                onToggleReminders(checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = IkarusOrange
                            ),
                            modifier = Modifier.testTag("reminder_toggle_switch")
                        )
                    }

                    if (!canDisableReminders) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = IkarusOrangeSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = IkarusOrangePressed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Yönetici izni olmadan hatırlatıcı kapatılamaz. Kapatma izni için Muhammed'den onay almalısınız.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IkarusOrangePressed
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = IkarusBorder)

                    Text(
                        text = "Hatırlatma Sıklığı",
                        style = MaterialTheme.typography.labelMedium,
                        color = IkarusInk
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(15, 30, 60, 180).forEach { mins ->
                            val label = if (mins < 60) "$mins dk" else "${mins / 60} saat"
                            FilterChip(
                                selected = reminderIntervalMinutes == mins,
                                onClick = { onSetReminderInterval(mins) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IkarusOrangeSoft,
                                    selectedLabelColor = IkarusOrangePressed
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) onTriggerTestReminder()
                                    else notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onTriggerTestReminder()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, IkarusOrange),
                            modifier = Modifier.testTag("send_test_reminder_button")
                        ) {
                            Text("Şimdi Hatırlat", color = IkarusOrange)
                        }
                    }
                }
            }
        }

        // Device System Notification Status Card
        item {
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
                            color = if (systemNotificationsBlocked) IkarusDangerSoft else IkarusSuccessSoft
                        ) {
                            Icon(
                                imageVector = if (systemNotificationsBlocked)
                                    Icons.Default.NotificationsOff
                                else
                                    Icons.Default.Settings,
                                contentDescription = null,
                                tint = if (systemNotificationsBlocked) IkarusDanger else IkarusSuccess,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (systemNotificationsBlocked)
                                    "Telefon Bildirimleri Kapalı"
                                else
                                    "Telefon Bildirimleri Açık",
                                style = MaterialTheme.typography.titleMedium,
                                color = IkarusInk
                            )
                            Text(
                                text = if (systemNotificationsBlocked)
                                    "Manuel olarak telefon ayarlarından kapatılmış görünüyor."
                                else
                                    "Duyuru, görev ve doğrudan ekip bildirimleri anlık ulaşır.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IkarusSlate
                            )
                        }
                    }

                    Button(
                        onClick = { ReminderScheduler.openAppNotificationSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = IkarusNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_device_notification_settings_button")
                    ) {
                        Text("Telefon Bildirim Ayarlarını Aç", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
