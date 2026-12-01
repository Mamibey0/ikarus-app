package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScheduleTask
import com.example.data.model.TeamMember
import com.example.data.repository.IkarusRepository
import com.example.ui.components.IkarusCard
import com.example.ui.components.clearFocusOnTap
import com.example.ui.theme.IkarusCream
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangePressed
import com.example.ui.theme.IkarusOrangeSoft
import com.example.ui.theme.IkarusSlate

@Composable
fun ScheduleEditScreen(
    currentUser: TeamMember,
    currentWeek: Int,
    tasks: List<ScheduleTask>,
    members: List<TeamMember>,
    onSelectWeek: (Int) -> Unit,
    onToggleTask: (ScheduleTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddTask: (String, String, String, String, Int, String, String, String) -> Unit,
    onUpdateTask: (ScheduleTask, String, String, String, String, Int, String, String, String) -> Unit
) {
    val canEdit = currentUser.adminFlag || currentUser.canEditSchedule
    if (!canEdit) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(IkarusCream)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.EditCalendar,
                contentDescription = null,
                tint = IkarusOrange,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Yetki Gerekli",
                style = MaterialTheme.typography.titleLarge,
                color = IkarusInk
            )
            Text(
                text = "Program düzenleme yalnızca yetkili üyeler içindir.",
                style = MaterialTheme.typography.bodyMedium,
                color = IkarusSlate
            )
        }
        return
    }

    var selectedTargetMemberId by remember {
        mutableStateOf(members.firstOrNull()?.id ?: currentUser.id)
    }
    LaunchedEffect(members) {
        if (selectedTargetMemberId != "ALL" && members.none { it.id == selectedTargetMemberId }) {
            selectedTargetMemberId = members.firstOrNull()?.id ?: currentUser.id
        }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<ScheduleTask?>(null) }

    val selectedMemberName = when (selectedTargetMemberId) {
        "ALL" -> "Tüm Ekip Ortak"
        else -> members.firstOrNull { it.id == selectedTargetMemberId }?.fullName ?: currentUser.fullName
    }

    val memberTasks = tasks.filter { task ->
        if (selectedTargetMemberId == "ALL") {
            true
        } else {
            task.targetMemberId == selectedTargetMemberId ||
                task.targetMemberId == "ALL" ||
                task.targetMemberId.isBlank()
        }
    }
    val weekTasks = memberTasks.filter { it.weekNumber.toInt() == currentWeek }
    val overdueTasks = memberTasks.filter { !it.completed && it.weekNumber.toInt() < currentWeek }

    Scaffold(
        containerColor = IkarusCream,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = IkarusOrange,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Görev Ekle")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .clearFocusOnTap(),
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
                            text = "PROGRAM YÖNETİMİ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = IkarusOrange
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Program Düzenle",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IkarusInk
                        )
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IkarusOrange,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("program_edit_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Görev Ekle")
                    }
                }
            }

            // Top Person Selector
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
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = IkarusOrange
                            )
                            Text(
                                text = "Kişi Seç ($selectedMemberName)",
                                style = MaterialTheme.typography.titleSmall,
                                color = IkarusInk
                            )
                        }
                        Text(
                            text = "Üstten bir kişi seçin; haftalar ve görevler seçilen kişiye göre görünür. İstediğiniz haftaya görev ekleyip silebilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IkarusSlate
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            members.forEach { member ->
                                val selected = selectedTargetMemberId == member.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedTargetMemberId = member.id },
                                    label = { Text(member.fullName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = IkarusOrangeSoft,
                                        selectedLabelColor = IkarusOrangePressed
                                    ),
                                    modifier = Modifier.testTag("schedule_edit_member_${member.username}")
                                )
                            }
                            FilterChip(
                                selected = selectedTargetMemberId == "ALL",
                                onClick = { selectedTargetMemberId = "ALL" },
                                label = { Text("Tüm Ekip") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IkarusOrangeSoft,
                                    selectedLabelColor = IkarusOrangePressed
                                ),
                                modifier = Modifier.testTag("schedule_edit_member_all")
                            )
                        }
                    }
                }
            }

            // Month-Grouped Week Strip scoped to the selected person
            item {
                SeasonWeekCalendarCard(
                    selectedWeek = currentWeek,
                    tasks = memberTasks,
                    onSelectWeek = onSelectWeek
                )
            }

            // Tasks for selected person & selected week with Edit/Delete
            item {
                SeasonWeekDetailCard(
                    selectedWeek = currentWeek,
                    weekTasks = weekTasks,
                    emptyMessage = "$selectedMemberName için Hafta $currentWeek görevi yok. Sağ alttan görev ekleyebilirsiniz.",
                    canModify = true,
                    onToggleTask = onToggleTask,
                    onEditTask = { editingTask = it },
                    onDeleteTask = { onDeleteTask(it.id) }
                )
            }

            if (overdueTasks.isNotEmpty()) {
                item {
                    Text(
                        text = "ÖNCEKİ HAFTALARDAN KALANLAR (${overdueTasks.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = IkarusOrangePressed
                    )
                }
                items(overdueTasks, key = { "edit_overdue_${it.id}" }) { task ->
                    SeasonTaskItemCard(
                        task = task,
                        canModify = true,
                        onToggle = { onToggleTask(task) },
                        onEdit = { editingTask = task },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        TaskEditorDialog(
            dialogTitle = "Programa Görev Ekle",
            initialTask = null,
            initialWeek = currentWeek,
            initialTargetMemberId = selectedTargetMemberId,
            members = members,
            onDismiss = { showAddDialog = false },
            onSave = { targetId, targetName, title, desc, week, day, time ->
                onAddTask(targetId, targetName, title, desc, week, day, time, "Kişisel")
                showAddDialog = false
            }
        )
    }

    editingTask?.let { target ->
        TaskEditorDialog(
            dialogTitle = "Görevi Düzenle",
            initialTask = target,
            initialWeek = target.weekNumber.toInt(),
            initialTargetMemberId = target.targetMemberId.ifBlank { selectedTargetMemberId },
            members = members,
            onDismiss = { editingTask = null },
            onSave = { targetId, targetName, title, desc, week, day, time ->
                onUpdateTask(target, targetId, targetName, title, desc, week, day, time, "Kişisel")
                editingTask = null
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    dialogTitle: String,
    initialTask: ScheduleTask?,
    initialWeek: Int,
    initialTargetMemberId: String,
    members: List<TeamMember>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var description by remember { mutableStateOf(initialTask?.description ?: "") }
    var weekNumber by remember { mutableIntStateOf(initialWeek.coerceIn(1, 36)) }
    var dueDay by remember { mutableStateOf(initialTask?.dueDateLabel ?: "Cuma") }
    var reminderTime by remember { mutableStateOf(initialTask?.reminderTimeLabel ?: "15:30") }
    var selectedMemberId by remember { mutableStateOf(initialTargetMemberId) }

    val selectedMemberName = when (selectedMemberId) {
        "ALL" -> "Tüm Ekip"
        else -> members.firstOrNull { it.id == selectedMemberId }?.fullName
            ?: initialTask?.assigneeName
            ?: members.firstOrNull()?.fullName
            ?: "Tüm Ekip"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .clearFocusOnTap(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Program Sahibi:",
                    style = MaterialTheme.typography.labelMedium,
                    color = IkarusInk
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    members.forEach { m ->
                        FilterChip(
                            selected = selectedMemberId == m.id,
                            onClick = { selectedMemberId = m.id },
                            label = { Text(m.fullName) }
                        )
                    }
                    FilterChip(
                        selected = selectedMemberId == "ALL",
                        onClick = { selectedMemberId = "ALL" },
                        label = { Text("Tüm Ekip") }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Görev Başlığı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Açıklama (Opsiyonel)") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = dueDay,
                        onValueChange = { dueDay = it },
                        label = { Text("Gün") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it },
                        label = { Text("Saat") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Hafta:", style = MaterialTheme.typography.bodyMedium)
                    IconButton(onClick = { if (weekNumber > 1) weekNumber-- }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Azalt")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Hafta $weekNumber", fontWeight = FontWeight.Bold)
                        Text(
                            text = IkarusRepository.weekRangeFor(weekNumber),
                            style = MaterialTheme.typography.labelSmall,
                            color = IkarusSlate
                        )
                    }
                    IconButton(onClick = { if (weekNumber < 36) weekNumber++ }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Artır")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedMemberId, selectedMemberName, title, description, weekNumber, dueDay, reminderTime)
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = IkarusOrange),
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}
