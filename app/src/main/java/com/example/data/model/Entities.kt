package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class TeamWorkspace(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val teamName: String = "İkarus Ekip Paneli",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeamMember(
    @DocumentId val id: String = "",
    val teamId: String = "ikarus_main",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val fullName: String = "",
    val roleTitle: String = "",
    val username: String = "",
    val passwordHash: String = "",
    val adminFlag: Boolean = false,
    val canPostAnnouncement: Boolean = false,
    val canEditSchedule: Boolean = false,
    val canSendNotification: Boolean = false,
    val canDisableReminders: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val teamId: String = "ikarus_main",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val content: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    val dateLabel: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduleTask(
    @DocumentId val id: String = "",
    val teamId: String = "ikarus_main",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val targetMemberId: String = "",
    val title: String = "",
    val description: String = "",
    val weekNumber: Long = 13L,
    val weekRangeLabel: String = "",
    val dueDateLabel: String = "",
    val reminderTimeLabel: String = "15:30",
    val assigneeName: String = "",
    val category: String = "Genel",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val teamId: String = "ikarus_main",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val channel: String = "Genel",
    val senderMemberId: String = "",
    val senderName: String = "",
    val senderRole: String = "",
    val senderAdmin: Boolean = false,
    val content: String = "",
    val timeLabel: String = "",
    val pinned: Boolean = false,
    val attachmentType: String = "",
    val attachmentName: String = "",
    val attachmentMimeType: String = "",
    val attachmentDataBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MeetingParticipant(
    @DocumentId val id: String = "",
    val teamId: String = "ikarus_main",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberId: String = "",
    val name: String = "",
    val roleTitle: String = "",
    val micOn: Boolean = false,
    val cameraOn: Boolean = false,
    val screenSharing: Boolean = false,
    val inRoom: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeamNotification(
    @DocumentId val id: String = "",
    val teamId: String = "ikarus_main",
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    val targetMemberId: String = "",
    val targetMemberName: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "DIRECT",
    val senderMemberId: String = "",
    val senderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
