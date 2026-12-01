package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.ScheduleTask
import com.example.data.model.TeamMember
import com.example.data.repository.IkarusRepository
import com.example.ui.components.IkarusCard
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.IkarusBorder
import com.example.ui.theme.IkarusCream
import com.example.ui.theme.IkarusDanger
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusMuted
import com.example.ui.theme.IkarusNavy
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangePressed
import com.example.ui.theme.IkarusOrangeSoft
import com.example.ui.theme.IkarusSegmentedBg
import com.example.ui.theme.IkarusSlate
import com.example.ui.theme.IkarusWarmTint

const val ACTIVE_SEASON_WEEK = 13

data class SeasonMonthGroup(
    val name: String,
    val weeks: List<Int>
)

val SEASON_MONTH_GROUPS = listOf(
    SeasonMonthGroup("EYLÜL", listOf(1, 2, 3, 4)),
    SeasonMonthGroup("EKİM", listOf(5, 6, 7, 8)),
    SeasonMonthGroup("KASIM", listOf(9, 10, 11, 12, 13)),
    SeasonMonthGroup("ARALIK", listOf(14, 15, 16, 17)),
    SeasonMonthGroup("OCAK", listOf(18, 19, 20, 21)),
    SeasonMonthGroup("ŞUBAT", listOf(22, 23, 24, 25)),
    SeasonMonthGroup("MART", listOf(26, 27, 28, 29)),
    SeasonMonthGroup("NİSAN", listOf(30, 31, 32, 33)),
    SeasonMonthGroup("MAYIS", listOf(34, 35, 36))
)

@Composable
fun ScheduleScreen(
    currentUser: TeamMember,
    currentWeek: Int,
    tasks: List<ScheduleTask>,
    onSelectWeek: (Int) -> Unit,
    onToggleTask: (ScheduleTask) -> Unit
) {
    // Strictly personal schedule: only tasks assigned to currentUser or ALL
    val myTasks = tasks.filter { task ->
        task.targetMemberId == currentUser.id ||
            task.targetMemberId == "ALL" ||
            task.targetMemberId.isBlank()
    }
    val weekTasks = myTasks.filter { it.weekNumber.toInt() == currentWeek }
    val overdueTasks = myTasks.filter { !it.completed && it.weekNumber.toInt() < currentWeek }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IkarusCream),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "2026-2027 SEZONU",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = IkarusOrange
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Haftalık Görev Programı",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IkarusInk
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFE7E2D8)
                ) {
                    Text(
                        text = "Sadece görüntüleme",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = IkarusSlate
                    )
                }
            }
        }

        // Week-by-week stepper with month header on top
        item {
            val activeMonthName = SEASON_MONTH_GROUPS.firstOrNull { currentWeek in it.weeks }?.name ?: "SEZON"
            IkarusCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = IkarusOrangeSoft
                        ) {
                            Text(
                                text = activeMonthName,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = IkarusOrangePressed
                            )
                        }
                        if (currentWeek == ACTIVE_SEASON_WEEK) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = IkarusNavy
                            ) {
                                Text(
                                    text = "Bu hafta",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = IkarusWarmTint,
                            border = BorderStroke(1.dp, IkarusBorder)
                        ) {
                            IconButton(
                                onClick = { if (currentWeek > 1) onSelectWeek(currentWeek - 1) },
                                enabled = currentWeek > 1,
                                modifier = Modifier.testTag("schedule_prev_week_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Önceki Hafta",
                                    tint = if (currentWeek > 1) IkarusInk else IkarusMuted
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Hafta $currentWeek",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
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
                                onClick = { if (currentWeek < 36) onSelectWeek(currentWeek + 1) },
                                enabled = currentWeek < 36,
                                modifier = Modifier.testTag("schedule_next_week_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Sonraki Hafta",
                                    tint = if (currentWeek < 36) IkarusInk else IkarusMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Week Tasks Card
        item {
            SeasonWeekDetailCard(
                selectedWeek = currentWeek,
                weekTasks = weekTasks,
                emptyMessage = "Bu hafta için size atanmış görev yok.",
                canModify = false,
                onToggleTask = onToggleTask,
                onEditTask = {},
                onDeleteTask = {}
            )
        }

        // Overdue Tasks Card (if any)
        if (overdueTasks.isNotEmpty()) {
            item {
                Text(
                    text = "ÖNCEKİ HAFTALARDAN KALANLAR (${overdueTasks.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = IkarusOrangePressed
                )
            }
            items(overdueTasks, key = { "overdue_${it.id}" }) { task ->
                SeasonTaskItemCard(
                    task = task,
                    canModify = false,
                    onToggle = { onToggleTask(task) },
                    onEdit = {},
                    onDelete = {}
                )
            }
        }
    }
}

@Composable
fun SeasonWeekCalendarCard(
    selectedWeek: Int,
    tasks: List<ScheduleTask>,
    onSelectWeek: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        val monthIdx = SEASON_MONTH_GROUPS.indexOfFirst { selectedWeek in it.weeks }
        if (monthIdx > 0) {
            listState.scrollToItem((monthIdx - 1).coerceAtLeast(0))
        }
    }

    IkarusCard(modifier = modifier.fillMaxWidth()) {
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            items(SEASON_MONTH_GROUPS, key = { it.name }) { month ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = month.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = IkarusMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        month.weeks.forEach { weekNum ->
                            val isSelected = weekNum == selectedWeek
                            val isCurrentSeasonWeek = weekNum == ACTIVE_SEASON_WEEK
                            val weekItems = tasks.filter { it.weekNumber.toInt() == weekNum }
                            val totalInWeek = weekItems.size
                            val doneInWeek = weekItems.count { it.completed }
                            val progress = if (totalInWeek > 0) doneInWeek.toFloat() / totalInWeek else 0f

                            Box(
                                modifier = Modifier.size(width = 48.dp, height = 48.dp)
                            ) {
                                Surface(
                                    onClick = { onSelectWeek(weekNum) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSelected -> IkarusNavy
                                        totalInWeek > 0 -> IkarusWarmTint
                                        else -> Color.White
                                    },
                                    border = when {
                                        isSelected -> null
                                        totalInWeek > 0 -> BorderStroke(1.2.dp, IkarusOrange.copy(alpha = 0.45f))
                                        else -> BorderStroke(1.dp, IkarusBorder)
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("week_tile_$weekNum")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 6.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "$weekNum",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isSelected || totalInWeek > 0) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isSelected -> Color.White
                                                totalInWeek > 0 -> IkarusInk
                                                else -> IkarusMuted
                                            },
                                            modifier = Modifier.align(Alignment.Center)
                                        )

                                        if (totalInWeek > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(
                                                        if (isSelected) Color.White.copy(alpha = 0.25f)
                                                        else IkarusOrangeSoft
                                                    )
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(
                                                            if (progress > 0f) progress else 0.35f
                                                        )
                                                        .height(3.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(
                                                            if (doneInWeek > 0) IkarusOrange
                                                            else IkarusOrange.copy(alpha = 0.5f)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isCurrentSeasonWeek) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(IkarusOrange)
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

@Composable
fun SeasonWeekDetailCard(
    selectedWeek: Int,
    weekTasks: List<ScheduleTask>,
    emptyMessage: String,
    canModify: Boolean,
    onToggleTask: (ScheduleTask) -> Unit,
    onEditTask: (ScheduleTask) -> Unit,
    onDeleteTask: (ScheduleTask) -> Unit
) {
    IkarusCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Hafta $selectedWeek",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = IkarusInk
                    )
                    if (selectedWeek == ACTIVE_SEASON_WEEK) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = IkarusOrangeSoft
                        ) {
                            Text(
                                text = "Bu hafta",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = IkarusOrangePressed
                            )
                        }
                    }
                }
                Text(
                    text = IkarusRepository.weekRangeFor(selectedWeek),
                    style = MaterialTheme.typography.bodySmall,
                    color = IkarusSlate
                )
            }

            if (weekTasks.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = IkarusMuted,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IkarusSlate
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    weekTasks.forEach { task ->
                        SeasonTaskItemCard(
                            task = task,
                            canModify = canModify,
                            onToggle = { onToggleTask(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SeasonTaskItemCard(
    task: ScheduleTask,
    canModify: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, IkarusBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = task.completed,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(checkedColor = IkarusOrange)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (task.completed) IkarusMuted else IkarusInk
                    )
                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = IkarusSlate
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFF1F5F9)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                MemberAvatar(
                                    fullName = task.assigneeName,
                                    size = 18.dp,
                                    backgroundColor = Color(0xFF3B82F6)
                                )
                                Text(
                                    text = task.assigneeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IkarusSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = "Hafta ${task.weekNumber} • ${task.dueDateLabel} ${task.reminderTimeLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                            color = IkarusMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (canModify) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Görevi Düzenle",
                            tint = IkarusNavy
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Görevi Sil",
                            tint = IkarusDanger
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { if (task.completed) 1f else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = IkarusOrange,
                trackColor = IkarusSegmentedBg,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
