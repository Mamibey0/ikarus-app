package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Announcement
import com.example.data.model.ScheduleTask
import com.example.data.model.TeamMember
import com.example.data.repository.IkarusRepository
import com.example.ui.TaskFilter
import com.example.ui.components.IkarusCard
import com.example.ui.theme.IkarusBorder
import com.example.ui.theme.IkarusCream
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusMuted
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangePressed
import com.example.ui.theme.IkarusOrangeSoft
import com.example.ui.theme.IkarusSegmentedBg
import com.example.ui.theme.IkarusSlate
import com.example.ui.theme.IkarusWarmTint
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    currentUser: TeamMember,
    currentWeek: Int,
    tasks: List<ScheduleTask>,
    announcements: List<Announcement>,
    taskFilter: TaskFilter,
    reminderEnabled: Boolean,
    onChangeWeek: (Int) -> Unit,
    onFilterChange: (TaskFilter) -> Unit,
    onToggleTask: (ScheduleTask) -> Unit,
    onOpenAllAnnouncements: () -> Unit,
    onOpenScheduleAdd: () -> Unit,
    onOpenMeetingRoom: () -> Unit
) {
    val myTasks = tasks.filter {
        it.targetMemberId == currentUser.id ||
            it.targetMemberId == "ALL" ||
            it.targetMemberId.isBlank()
    }
    val weekTasks = myTasks.filter { it.weekNumber.toInt() == currentWeek }
    val weekCompleted = weekTasks.count { it.completed }
    val totalTasks = myTasks.size
    val totalCompleted = myTasks.count { it.completed }
    val seasonPercent = if (totalTasks == 0) 0 else ((totalCompleted * 100f) / totalTasks).roundToInt()
    val overdueTasks = myTasks.filter { !it.completed && it.weekNumber.toInt() < currentWeek }

    val filteredWeekTasks = when (taskFilter) {
        TaskFilter.ALL -> weekTasks
        TaskFilter.REMAINING -> weekTasks.filter { !it.completed }
        TaskFilter.COMPLETED -> weekTasks.filter { it.completed }
    }

    val firstName = currentUser.fullName.substringBefore(" ").ifBlank { currentUser.fullName }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IkarusCream),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Greeting Header matching screenshot ("Hoş geldin, Muhammed 👋")
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hoş geldin, $firstName 👋",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp),
                        color = IkarusInk,
                        modifier = Modifier.testTag("dashboard_greeting")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentUser.roleTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IkarusSlate
                    )
                }

                Surface(
                    onClick = onOpenMeetingRoom,
                    shape = RoundedCornerShape(14.dp),
                    color = IkarusOrangeSoft,
                    border = BorderStroke(1.dp, IkarusOrange.copy(alpha = 0.25f)),
                    modifier = Modifier.testTag("dashboard_quick_meeting_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Text(
                            text = "Canlı Oda",
                            style = MaterialTheme.typography.labelMedium,
                            color = IkarusOrangePressed
                        )
                    }
                }
            }
        }

        // KPI Row (Adaptive 3-col on wide screens, 2+1 on compact)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 600.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ThisWeekKpiCard(
                            completed = weekCompleted,
                            total = weekTasks.size,
                            modifier = Modifier.weight(1f)
                        )
                        SeasonProgressKpiCard(
                            percent = seasonPercent,
                            completed = totalCompleted,
                            total = totalTasks,
                            modifier = Modifier.weight(1f)
                        )
                        OverdueKpiCard(
                            overdueCount = overdueTasks.size,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ThisWeekKpiCard(
                                completed = weekCompleted,
                                total = weekTasks.size,
                                modifier = Modifier.weight(1f)
                            )
                            OverdueKpiCard(
                                overdueCount = overdueTasks.size,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        SeasonProgressKpiCard(
                            percent = seasonPercent,
                            completed = totalCompleted,
                            total = totalTasks,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Main Split: Weekly Tasks + Recent Announcements (side-by-side on wide, stacked on phone)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 780.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        WeeklyTasksPanelCard(
                            currentWeek = currentWeek,
                            taskFilter = taskFilter,
                            filteredWeekTasks = filteredWeekTasks,
                            overdueTasks = overdueTasks,
                            canEditSchedule = currentUser.adminFlag || currentUser.canEditSchedule,
                            reminderEnabled = reminderEnabled,
                            onChangeWeek = onChangeWeek,
                            onFilterChange = onFilterChange,
                            onToggleTask = onToggleTask,
                            onOpenScheduleAdd = onOpenScheduleAdd,
                            modifier = Modifier.weight(1.45f)
                        )
                        RecentAnnouncementsCard(
                            announcements = announcements.take(3),
                            onOpenAll = onOpenAllAnnouncements,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        WeeklyTasksPanelCard(
                            currentWeek = currentWeek,
                            taskFilter = taskFilter,
                            filteredWeekTasks = filteredWeekTasks,
                            overdueTasks = overdueTasks,
                            canEditSchedule = currentUser.adminFlag || currentUser.canEditSchedule,
                            reminderEnabled = reminderEnabled,
                            onChangeWeek = onChangeWeek,
                            onFilterChange = onFilterChange,
                            onToggleTask = onToggleTask,
                            onOpenScheduleAdd = onOpenScheduleAdd,
                            modifier = Modifier.fillMaxWidth()
                        )
                        RecentAnnouncementsCard(
                            announcements = announcements.take(3),
                            onOpenAll = onOpenAllAnnouncements,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThisWeekKpiCard(
    completed: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    IkarusCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "BU HAFTA",
                style = MaterialTheme.typography.labelSmall,
                color = IkarusSlate
            )
            Text(
                text = "$completed/$total",
                style = MaterialTheme.typography.displaySmall,
                color = IkarusInk
            )
            Text(
                text = "görev tamamlandı",
                style = MaterialTheme.typography.bodySmall,
                color = IkarusSlate
            )
        }
    }
}

@Composable
private fun SeasonProgressKpiCard(
    percent: Int,
    completed: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    IkarusCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "SEZON İLERLEMESİ",
                style = MaterialTheme.typography.labelSmall,
                color = IkarusSlate
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.displaySmall,
                    color = IkarusInk
                )
                Text(
                    text = "$completed / $total görev",
                    style = MaterialTheme.typography.bodySmall,
                    color = IkarusSlate,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            LinearProgressIndicator(
                progress = { (percent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = IkarusOrange,
                trackColor = IkarusSegmentedBg,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun OverdueKpiCard(
    overdueCount: Int,
    modifier: Modifier = Modifier
) {
    IkarusCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "GECİKEN",
                style = MaterialTheme.typography.labelSmall,
                color = IkarusSlate
            )
            Text(
                text = "$overdueCount",
                style = MaterialTheme.typography.displaySmall,
                color = if (overdueCount > 0) IkarusOrangePressed else IkarusInk
            )
            Text(
                text = "önceki haftalardan kalan",
                style = MaterialTheme.typography.bodySmall,
                color = IkarusSlate
            )
        }
    }
}

@Composable
private fun WeeklyTasksPanelCard(
    currentWeek: Int,
    taskFilter: TaskFilter,
    filteredWeekTasks: List<ScheduleTask>,
    overdueTasks: List<ScheduleTask>,
    canEditSchedule: Boolean,
    reminderEnabled: Boolean,
    onChangeWeek: (Int) -> Unit,
    onFilterChange: (TaskFilter) -> Unit,
    onToggleTask: (ScheduleTask) -> Unit,
    onOpenScheduleAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    IkarusCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar: Week navigator + Filter segmented pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = IkarusWarmTint,
                        border = BorderStroke(1.dp, IkarusBorder)
                    ) {
                        IconButton(
                            onClick = { onChangeWeek(-1) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Önceki Hafta",
                                tint = IkarusInk
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Hafta $currentWeek",
                            style = MaterialTheme.typography.titleMedium,
                            color = IkarusInk
                        )
                        Text(
                            text = IkarusRepository.weekRangeFor(currentWeek),
                            style = MaterialTheme.typography.bodySmall,
                            color = IkarusSlate
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = IkarusWarmTint,
                        border = BorderStroke(1.dp, IkarusBorder)
                    ) {
                        IconButton(
                            onClick = { onChangeWeek(1) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Sonraki Hafta",
                                tint = IkarusInk
                            )
                        }
                    }
                }

                if (reminderEnabled) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = IkarusOrangeSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Hatırlatıcı Aktif",
                                tint = IkarusOrangePressed,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Hatırlatıcı Açık",
                                style = MaterialTheme.typography.labelSmall,
                                color = IkarusOrangePressed
                            )
                        }
                    }
                }
            }

            // Segmented Filter Pill (Tümü / Kalanlar / Yapılanlar)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = IkarusSegmentedBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TaskFilter.entries.forEach { filter ->
                        val selected = filter == taskFilter
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onFilterChange(filter) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color.White else Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) IkarusInk else IkarusSlate
                                )
                            }
                        }
                    }
                }
            }

            // Current week tasks or empty state
            if (filteredWeekTasks.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Bu hafta için sana atanmış görev yok.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IkarusMuted
                    )
                    if (canEditSchedule) {
                        TextButton(onClick = onOpenScheduleAdd) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                tint = IkarusOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Program Düzenle",
                                color = IkarusOrange,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredWeekTasks.forEach { task ->
                        DashboardTaskRow(
                            task = task,
                            tagText = task.dueDateLabel,
                            onToggle = { onToggleTask(task) }
                        )
                    }
                }
            }

            // Overdue section matching screenshot ("ÖNCEKİ HAFTALARDAN KALANLAR")
            if (overdueTasks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ÖNCEKİ HAFTALARDAN KALANLAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = IkarusOrangePressed
                    )
                    overdueTasks.forEach { task ->
                        DashboardTaskRow(
                            task = task,
                            tagText = "Hafta ${task.weekNumber}",
                            onToggle = { onToggleTask(task) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTaskRow(
    task: ScheduleTask,
    tagText: String,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = IkarusWarmTint,
        border = BorderStroke(1.dp, IkarusBorder.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.completed,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = IkarusOrange,
                    uncheckedColor = IkarusSlate
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.completed) IkarusMuted else IkarusInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${task.assigneeName} • ${task.reminderTimeLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = IkarusSlate
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = tagText,
                style = MaterialTheme.typography.labelSmall,
                color = IkarusSlate
            )
        }
    }
}

@Composable
private fun RecentAnnouncementsCard(
    announcements: List<Announcement>,
    onOpenAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    IkarusCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Son duyurular",
                    style = MaterialTheme.typography.titleLarge,
                    color = IkarusInk
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenAll)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Tümü",
                        style = MaterialTheme.typography.labelLarge,
                        color = IkarusOrange
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Tüm duyurular",
                        tint = IkarusOrange,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (announcements.isEmpty()) {
                Text(
                    text = "Henüz duyuru paylaşılmadı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IkarusMuted
                )
            } else {
                announcements.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(IkarusOrange)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (item.pinned) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = "Sabitlenmiş",
                                        tint = IkarusOrange,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IkarusInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = item.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = IkarusSlate,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.authorName} · ${item.dateLabel}",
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
