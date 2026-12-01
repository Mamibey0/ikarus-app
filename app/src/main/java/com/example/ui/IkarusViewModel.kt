package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.SessionPreferences
import com.example.data.model.Announcement
import com.example.data.model.ChatMessage
import com.example.data.model.MeetingParticipant
import com.example.data.model.ScheduleTask
import com.example.data.model.TeamMember
import com.example.data.model.TeamNotification
import com.example.data.repository.IkarusRepository
import com.example.service.LiveMediaController
import com.example.service.ReminderScheduler
import com.example.service.ScreenShareService
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter(val label: String) {
    ALL("Tümü"),
    REMAINING("Kalanlar"),
    COMPLETED("Yapılanlar")
}

enum class AppDestination(val route: String, val label: String) {
    DASHBOARD("dashboard", "Panelim"),
    ANNOUNCEMENTS("announcements", "Duyurular"),
    SCHEDULE("schedule", "Haftalık Program"),
    SCHEDULE_EDIT("schedule_edit", "Program Düzenle"),
    CHAT("chat", "Ekip Sohbeti"),
    MEETING("meeting", "Canlı Oda"),
    SETTINGS("settings", "Ayarlar"),
    ADMIN("admin", "Yönetim")
}

@OptIn(ExperimentalCoroutinesApi::class)
class IkarusViewModel(
    private val appContext: Context,
    private val repository: IkarusRepository,
    @Suppress("unused") private val currentFirebaseUid: String
) : ViewModel() {

    private val _isSessionReady = MutableStateFlow(false)
    val isSessionReady: StateFlow<Boolean> = _isSessionReady.asStateFlow()

    val currentUser: StateFlow<TeamMember?> = repository.currentUser
        .onEach { _isSessionReady.value = true }
        .catch { error ->
            handleStreamError(error)
            _isSessionReady.value = true
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val members: StateFlow<List<TeamMember>> = repository.members
        .catch { error ->
            handleStreamError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<Announcement>> = repository.announcements
        .catch { error ->
            handleStreamError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<ScheduleTask>> = repository.tasks
        .catch { error ->
            handleStreamError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<TeamNotification>> = repository.notifications
        .catch { error ->
            handleStreamError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeParticipants: StateFlow<List<MeetingParticipant>> = repository.activeMeetingParticipants
        .catch { error ->
            handleStreamError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminderEnabled: StateFlow<Boolean> = repository.reminderEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val reminderIntervalMinutes: StateFlow<Int> = repository.reminderIntervalMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 15)

    val currentWeek: StateFlow<Int> = repository.currentWeekNumber
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 13)

    private val _taskFilter = MutableStateFlow(TaskFilter.ALL)
    val taskFilter: StateFlow<TaskFilter> = _taskFilter.asStateFlow()

    private val _selectedChannel = MutableStateFlow("Genel")
    val selectedChannel: StateFlow<String> = _selectedChannel.asStateFlow()

    val chatMessages: StateFlow<List<ChatMessage>> = _selectedChannel
        .flatMapLatest { channel -> repository.observeMessages(channel) }
        .catch { error ->
            handleStreamError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _isLoggingIn = MutableStateFlow(false)
    val isLoggingIn: StateFlow<Boolean> = _isLoggingIn.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _isInMeeting = MutableStateFlow(false)
    val isInMeeting: StateFlow<Boolean> = _isInMeeting.asStateFlow()

    private val _isCameraOn = MutableStateFlow(false)
    val isCameraOn: StateFlow<Boolean> = _isCameraOn.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(true)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    val isMicActive: StateFlow<Boolean> = LiveMediaController.isMicActive
    val micLevel: StateFlow<Float> = LiveMediaController.micLevel
    val isScreenSharing: StateFlow<Boolean> = LiveMediaController.isScreenSharing
    val screenFrame: StateFlow<ImageBitmap?> = LiveMediaController.screenFrame

    init {
        viewModelScope.launch {
            repository.ensureWorkspaceAndAdminSeeded()
        }
        viewModelScope.launch {
            repository.workspaceMemberUids.collect { uids ->
                repository.syncWorkspaceUidsAcrossTeamDocs(uids)
            }
        }
        viewModelScope.launch {
            combine(
                currentUser,
                repository.reminderEnabled,
                repository.reminderIntervalMinutes
            ) { user, enabled, mins ->
                Triple(user, enabled, mins)
            }.collect { (user, enabled, mins) ->
                val canDisable = user == null || user.adminFlag || user.canDisableReminders
                if (!canDisable && !enabled) {
                    repository.setReminderEnabled(true)
                    ReminderScheduler.scheduleContinuousReminder(appContext, mins)
                } else if (enabled) {
                    ReminderScheduler.scheduleContinuousReminder(appContext, mins)
                } else {
                    ReminderScheduler.cancelContinuousReminder(appContext)
                }
            }
        }
        viewModelScope.launch {
            combine(
                currentUser,
                notifications,
                repository.seenNotificationIds
            ) { user, list, seenIds ->
                Triple(user, list, seenIds)
            }.collect { (user, list, seenIds) ->
                if (user == null) return@collect
                val unseen = list.filter { notif ->
                    notif.id.isNotBlank() &&
                        notif.id !in seenIds &&
                        (notif.targetMemberId == user.id || notif.targetMemberId == "ALL") &&
                        (notif.senderMemberId != user.id || (notif.category == "DIRECT" && notif.targetMemberId == user.id))
                }
                if (unseen.isNotEmpty()) {
                    repository.markNotificationsSeen(unseen.map { it.id }.toSet())
                    unseen.forEach { notif ->
                        val body = if (notif.senderName.isNotBlank()) {
                            "${notif.senderName}: ${notif.message}"
                        } else {
                            notif.message
                        }
                        ReminderScheduler.showDirectNotification(
                            context = appContext,
                            notificationKey = notif.id.hashCode(),
                            title = notif.title.ifBlank { "İkarus Bildirim" },
                            message = body
                        )
                    }
                }
            }
        }
    }

    private fun handleStreamError(error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        emitToast((fsErr ?: error).localizedMessage ?: "Sunucu senkronizasyon hatası.")
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _isLoggingIn.value = true
            _loginError.value = null
            val result = repository.authenticate(username, password)
            _isLoggingIn.value = false
            result.onFailure { err ->
                _loginError.value = err.message ?: "Giriş başarısız."
            }
        }
    }

    fun logoutMemberSession() {
        viewModelScope.launch {
            leaveMeeting()
            repository.logoutMemberSession(currentUser.value?.id)
        }
    }

    fun setTaskFilter(filter: TaskFilter) {
        _taskFilter.value = filter
    }

    fun setWeekNumber(week: Int) {
        viewModelScope.launch {
            repository.setCurrentWeekNumber(week)
        }
    }

    fun changeWeek(delta: Int) {
        viewModelScope.launch {
            repository.setCurrentWeekNumber(currentWeek.value + delta)
        }
    }

    fun selectChannel(channel: String) {
        _selectedChannel.value = channel
    }

    fun sendMessage(
        content: String,
        attachmentType: String = "",
        attachmentName: String = "",
        attachmentMimeType: String = "",
        attachmentDataBase64: String = ""
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.sendChatMessage(
                channel = _selectedChannel.value,
                sender = user,
                content = content,
                attachmentType = attachmentType,
                attachmentName = attachmentName,
                attachmentMimeType = attachmentMimeType,
                attachmentDataBase64 = attachmentDataBase64
            ).onFailure { emitToast(it.localizedMessage ?: "Mesaj gönderilemedi.") }
        }
    }

    fun togglePinChatMessage(message: ChatMessage) {
        viewModelScope.launch {
            repository.togglePinChatMessage(message)
                .onSuccess {
                    emitToast(if (!message.pinned) "Mesaj kanala sabitlendi." else "Mesaj sabitlemesi kaldırıldı.")
                }
                .onFailure { emitToast(it.localizedMessage ?: "Sabitleme güncellenemedi.") }
        }
    }

    fun deleteChatMessage(message: ChatMessage) {
        val user = currentUser.value ?: return
        if (!user.adminFlag && message.senderMemberId != user.id) {
            emitToast("Yalnızca kendi mesajlarınızı silebilirsiniz.")
            return
        }
        viewModelScope.launch {
            repository.deleteChatMessage(message, user)
                .onSuccess { emitToast("Mesaj silindi.") }
                .onFailure { emitToast(it.localizedMessage ?: "Mesaj silinemedi.") }
        }
    }

    fun notifyMessage(msg: String) {
        emitToast(msg)
    }

    fun addAnnouncement(title: String, content: String, isPinned: Boolean) {
        val user = currentUser.value ?: return
        if (title.isBlank() || content.isBlank()) {
            emitToast("Başlık ve içerik boş bırakılamaz.")
            return
        }
        viewModelScope.launch {
            repository.addAnnouncement(title, content, user, isPinned)
                .onSuccess { emitToast("Duyuru yayınlandı ve ekibe bildirim gönderildi.") }
                .onFailure { emitToast(it.message ?: "Duyuru eklenemedi.") }
        }
    }

    fun togglePinAnnouncement(announcement: Announcement) {
        val user = currentUser.value ?: return
        if (!user.adminFlag && !user.canPostAnnouncement) return
        viewModelScope.launch {
            repository.togglePinAnnouncement(announcement)
                .onFailure { emitToast(it.localizedMessage ?: "Güncellenemedi.") }
        }
    }

    fun deleteAnnouncement(id: String) {
        val user = currentUser.value ?: return
        if (!user.adminFlag && !user.canPostAnnouncement) return
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
                .onSuccess { emitToast("Duyuru silindi.") }
                .onFailure { emitToast(it.localizedMessage ?: "Silinemedi.") }
        }
    }

    fun addTask(
        targetMemberId: String,
        targetMemberName: String,
        title: String,
        description: String,
        weekNumber: Int,
        dueDateLabel: String,
        reminderTimeLabel: String,
        category: String
    ) {
        val user = currentUser.value ?: return
        if (title.isBlank()) {
            emitToast("Görev başlığı boş bırakılamaz.")
            return
        }
        viewModelScope.launch {
            repository.addTask(
                targetMemberId = targetMemberId,
                targetMemberName = targetMemberName,
                title = title,
                description = description,
                weekNumber = weekNumber,
                dueDateLabel = dueDateLabel,
                reminderTimeLabel = reminderTimeLabel,
                category = category,
                actor = user
            )
                .onSuccess { emitToast("$targetMemberName programına görev eklendi ve bildirim atıldı.") }
                .onFailure { emitToast(it.message ?: "Görev eklenemedi.") }
        }
    }

    fun updateTask(
        task: ScheduleTask,
        targetMemberId: String,
        targetMemberName: String,
        title: String,
        description: String,
        weekNumber: Int,
        dueDateLabel: String,
        reminderTimeLabel: String,
        category: String
    ) {
        val user = currentUser.value ?: return
        if (title.isBlank()) {
            emitToast("Görev başlığı boş bırakılamaz.")
            return
        }
        viewModelScope.launch {
            repository.updateTask(
                task = task,
                targetMemberId = targetMemberId,
                targetMemberName = targetMemberName,
                title = title,
                description = description,
                weekNumber = weekNumber,
                dueDateLabel = dueDateLabel,
                reminderTimeLabel = reminderTimeLabel,
                category = category,
                actor = user
            )
                .onSuccess { emitToast("$targetMemberName programı güncellendi.") }
                .onFailure { emitToast(it.message ?: "Görev güncellenemedi.") }
        }
    }

    fun toggleTaskCompleted(task: ScheduleTask) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task)
                .onFailure { emitToast(it.localizedMessage ?: "Görev güncellenemedi.") }
        }
    }

    fun deleteTask(id: String) {
        val user = currentUser.value ?: return
        if (!user.adminFlag && !user.canEditSchedule) return
        viewModelScope.launch {
            repository.deleteTask(id)
                .onSuccess { emitToast("Görev silindi.") }
                .onFailure { emitToast(it.localizedMessage ?: "Görev silinemedi.") }
        }
    }

    fun sendDirectNotification(
        targetMemberId: String,
        targetMemberName: String,
        title: String,
        message: String
    ) {
        val user = currentUser.value ?: return
        if (!user.adminFlag && !user.canSendNotification) {
            emitToast("Bildirim gönderme yetkiniz yok.")
            return
        }
        viewModelScope.launch {
            repository.sendDirectNotification(
                targetMemberId = targetMemberId,
                targetMemberName = targetMemberName,
                title = title,
                message = message,
                sender = user
            )
                .onSuccess { emitToast("$targetMemberName cihazına bildirim gönderildi.") }
                .onFailure { emitToast(it.message ?: "Bildirim gönderilemedi.") }
        }
    }

    fun addMember(
        fullName: String,
        roleTitle: String,
        username: String,
        password: String,
        canPostAnnouncement: Boolean,
        canEditSchedule: Boolean,
        canSendNotification: Boolean,
        canDisableReminders: Boolean
    ) {
        val actor = currentUser.value ?: return
        if (!actor.adminFlag) {
            emitToast("Bu işlem için yalnızca Muhammed yetkilidir.")
            return
        }
        viewModelScope.launch {
            repository.addMember(
                fullName = fullName,
                roleTitle = roleTitle,
                username = username,
                password = password,
                canPostAnnouncement = canPostAnnouncement,
                canEditSchedule = canEditSchedule,
                canSendNotification = canSendNotification,
                canDisableReminders = canDisableReminders
            )
                .onSuccess { emitToast("$fullName online ekibe eklendi.") }
                .onFailure { emitToast(it.message ?: "Üye eklenemedi.") }
        }
    }

    fun updateMemberPermissions(
        member: TeamMember,
        canPostAnnouncement: Boolean,
        canEditSchedule: Boolean,
        canSendNotification: Boolean,
        canDisableReminders: Boolean
    ) {
        val actor = currentUser.value ?: return
        if (!actor.adminFlag) return
        viewModelScope.launch {
            repository.updateMemberPermissions(
                member = member,
                canPostAnnouncement = canPostAnnouncement,
                canEditSchedule = canEditSchedule,
                canSendNotification = canSendNotification,
                canDisableReminders = canDisableReminders
            )
                .onSuccess { emitToast("${member.fullName} yetkileri güncellendi.") }
                .onFailure { emitToast(it.localizedMessage ?: "Yetkiler güncellenemedi.") }
        }
    }

    fun updateMemberCredentials(member: TeamMember, newUsername: String, newPassword: String) {
        val actor = currentUser.value ?: return
        if (!actor.adminFlag) return
        viewModelScope.launch {
            repository.updateMemberCredentials(member, newUsername, newPassword)
                .onSuccess { emitToast("${member.fullName} giriş bilgileri güncellendi.") }
                .onFailure { emitToast(it.message ?: "Bilgiler güncellenemedi.") }
        }
    }

    fun deleteMember(member: TeamMember) {
        val actor = currentUser.value ?: return
        if (!actor.adminFlag || member.adminFlag) return
        viewModelScope.launch {
            repository.deleteMember(member.id)
                .onSuccess { emitToast("${member.fullName} ekipten çıkarıldı.") }
                .onFailure { emitToast(it.localizedMessage ?: "Üye silinemedi.") }
        }
    }

    fun toggleReminders(enabled: Boolean) {
        val user = currentUser.value
        if (!enabled && user != null && !user.adminFlag && !user.canDisableReminders) {
            emitToast("Yönetici izni olmadan hatırlatıcı kapatılamaz. Muhammed'den izin alın.")
            return
        }
        viewModelScope.launch {
            repository.setReminderEnabled(enabled)
            emitToast(
                if (enabled) "Sürekli program hatırlatıcısı açıldı."
                else "Program hatırlatıcısı duraklatıldı."
            )
        }
    }

    fun setReminderInterval(minutes: Int) {
        viewModelScope.launch {
            repository.setReminderIntervalMinutes(minutes)
            emitToast("Hatırlatıcı aralığı $minutes dakika olarak ayarlandı.")
        }
    }

    fun triggerTestReminder() {
        ReminderScheduler.triggerImmediateReminder(appContext)
        emitToast("Hatırlatıcı bildirimi gönderildi.")
    }

    fun joinMeeting(enableMic: Boolean) {
        val user = currentUser.value ?: return
        _isInMeeting.value = true
        if (enableMic) {
            LiveMediaController.startMicrophone(appContext)
        }
        syncParticipantState(user)
    }

    fun leaveMeeting() {
        val user = currentUser.value
        _isInMeeting.value = false
        _isCameraOn.value = false
        LiveMediaController.stopMicrophone()
        LiveMediaController.stopScreenShare(appContext)
        if (user != null) {
            viewModelScope.launch { repository.leaveMeeting(user.id) }
        }
    }

    fun toggleMic(hasPermission: Boolean) {
        val user = currentUser.value ?: return
        if (LiveMediaController.isMicActive.value) {
            LiveMediaController.stopMicrophone()
        } else if (hasPermission) {
            _isInMeeting.value = true
            LiveMediaController.startMicrophone(appContext)
        }
        syncParticipantState(user)
    }

    fun setCameraEnabled(enabled: Boolean) {
        val user = currentUser.value ?: return
        if (enabled) _isInMeeting.value = true
        _isCameraOn.value = enabled
        syncParticipantState(user)
    }

    fun flipCamera() {
        _isFrontCamera.value = !_isFrontCamera.value
    }

    fun startScreenShare(resultCode: Int, data: Intent) {
        val user = currentUser.value ?: return
        _isInMeeting.value = true
        ScreenShareService.start(appContext, resultCode, data)
        viewModelScope.launch {
            repository.upsertMeetingParticipant(
                MeetingParticipant(
                    id = user.id,
                    memberId = user.id,
                    name = user.fullName,
                    roleTitle = user.roleTitle,
                    micOn = LiveMediaController.isMicActive.value,
                    cameraOn = _isCameraOn.value,
                    screenSharing = true,
                    inRoom = true
                )
            )
        }
        emitToast("Ekran paylaşımı başlatıldı.")
    }

    fun stopScreenShare() {
        val user = currentUser.value ?: return
        LiveMediaController.stopScreenShare(appContext)
        syncParticipantState(user, overrideScreenShare = false)
        emitToast("Ekran paylaşımı durduruldu.")
    }

    private fun syncParticipantState(
        user: TeamMember,
        overrideScreenShare: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.upsertMeetingParticipant(
                MeetingParticipant(
                    id = user.id,
                    memberId = user.id,
                    name = user.fullName,
                    roleTitle = user.roleTitle,
                    micOn = LiveMediaController.isMicActive.value,
                    cameraOn = _isCameraOn.value,
                    screenSharing = overrideScreenShare ?: LiveMediaController.isScreenSharing.value,
                    inRoom = _isInMeeting.value
                )
            )
        }
    }

    private fun emitToast(msg: String) {
        viewModelScope.launch {
            _snackbarMessage.emit(msg)
        }
    }

    override fun onCleared() {
        LiveMediaController.stopMicrophone()
        super.onCleared()
    }

    companion object {
        fun factory(firebaseUid: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as Application
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                val prefs = SessionPreferences(app)
                val repo = IkarusRepository(db = db, prefs = prefs)
                IkarusViewModel(app.applicationContext, repo, firebaseUid)
            }
        }
    }
}
