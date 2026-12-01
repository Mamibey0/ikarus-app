package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.SessionPreferences
import com.example.data.model.Announcement
import com.example.data.model.ChatMessage
import com.example.data.model.MeetingParticipant
import com.example.data.model.ScheduleTask
import com.example.data.model.TeamMember
import com.example.data.model.TeamNotification
import com.example.data.model.TeamWorkspace
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class IkarusRepository(
    private val db: FirebaseFirestore,
    private val prefs: SessionPreferences,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, prefs: SessionPreferences) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        prefs = prefs
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Bulut sunucuya bağlanmak için Google ile giriş yapılmalıdır.")
        }
        return uid
    }

    private fun teamRef() = db.collection("teams").document(TEAM_ID)

    val workspaceMemberUids: Flow<List<String>> = flow {
        val uid = requireUserId()
        emitAll(
            teamRef().snapshots()
                .map { snap ->
                    val ws = snap.toObject(TeamWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    (ws?.memberUids ?: emptyList()).ifEmpty { listOf(uid) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, "teams/$TEAM_ID")
                    }
                    emit(listOf(uid))
                }
        )
    }

    val members: Flow<List<TeamMember>> = flow {
        val uid = requireUserId()
        val path = "teams/$TEAM_ID/members"
        emitAll(
            teamRef().collection("members")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<TeamMember> { it.adminFlag }
                                .thenByDescending { it.id == DEMIR_MEMBER_DOC_ID }
                                .thenByDescending { it.id == AYSE_MEMBER_DOC_ID }
                                .thenBy { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    val currentUser: Flow<TeamMember?> = prefs.loggedInMemberId.flatMapLatest { memberId ->
        if (memberId.isNullOrBlank() || auth.currentUser?.uid.isNullOrBlank()) {
            flowOf(null)
        } else {
            members.map { list -> list.firstOrNull { it.id == memberId } }
        }
    }

    val announcements: Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        val path = "teams/$TEAM_ID/announcements"
        emitAll(
            teamRef().collection("announcements")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Announcement> { it.pinned }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    val tasks: Flow<List<ScheduleTask>> = flow {
        val uid = requireUserId()
        val path = "teams/$TEAM_ID/tasks"
        emitAll(
            teamRef().collection("tasks")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScheduleTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<ScheduleTask> { it.weekNumber }
                                .thenBy { it.completed }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    val notifications: Flow<List<TeamNotification>> = flow {
        val uid = requireUserId()
        val path = "teams/$TEAM_ID/notifications"
        emitAll(
            teamRef().collection("notifications")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeMessages(channel: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "teams/$TEAM_ID/messages"
        emitAll(
            teamRef().collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.channel == channel }
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    val activeMeetingParticipants: Flow<List<MeetingParticipant>> = flow {
        val uid = requireUserId()
        val path = "teams/$TEAM_ID/participants"
        emitAll(
            teamRef().collection("participants")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MeetingParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.inRoom }
                        .sortedBy { it.name }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    val reminderEnabled: Flow<Boolean> = prefs.reminderEnabled
    val reminderIntervalMinutes: Flow<Int> = prefs.reminderIntervalMinutes
    val currentWeekNumber: Flow<Int> = prefs.currentWeekNumber
    val seenNotificationIds: Flow<Set<String>> = prefs.seenNotificationIds

    suspend fun markNotificationsSeen(ids: Set<String>) {
        prefs.markNotificationsSeen(ids)
    }

    /**
     * Ensures the shared team workspace exists on Firestore and seeds ONLY:
     * 1) Muhammed (sole admin)
     * 2) Demir Kutay Savaşal (Takım Kaptanı: announcement, schedule edit, notification permissions; not admin)
     */
    suspend fun ensureWorkspaceAndAdminSeeded(): Result<List<String>> {
        val path = "teams/$TEAM_ID"
        return try {
            val uid = requireUserId()
            val wsSnap = try {
                teamRef().get().await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    teamRef().update(
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    teamRef().get().await()
                } else {
                    throw e
                }
            }

            val memberUids: List<String> = if (!wsSnap.exists()) {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "teamName" to "İkarus Ekip Paneli",
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                teamRef().set(payload).await()
                listOf(uid)
            } else {
                val existingUids = (wsSnap.get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.distinct()
                    ?: emptyList()
                if (uid !in existingUids) {
                    teamRef().update(
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    (existingUids + uid).distinct()
                } else {
                    existingUids.ifEmpty { listOf(uid) }
                }
            }

            // 1. Seed or upgrade Muhammed (Sole Admin, role: Mekanik Sorumlusu)
            val adminRef = teamRef().collection("members").document(ADMIN_MEMBER_DOC_ID)
            val adminSnap = try {
                adminRef.get().await()
            } catch (_: FirebaseFirestoreException) {
                null
            }

            if (adminSnap == null || !adminSnap.exists()) {
                val adminPayload = mapOf(
                    "teamId" to TEAM_ID,
                    "createdByUid" to uid,
                    "memberUids" to memberUids,
                    "fullName" to "Muhammed",
                    "roleTitle" to "Mekanik Sorumlusu",
                    "username" to "muhammed",
                    "passwordHash" to sha256("Asdasdas44"),
                    "adminFlag" to true,
                    "canPostAnnouncement" to true,
                    "canEditSchedule" to true,
                    "canSendNotification" to true,
                    "canDisableReminders" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    adminRef.set(adminPayload).await()
                } catch (_: Exception) {
                }
            } else if (
                adminSnap.getBoolean("canSendNotification") != true ||
                adminSnap.getBoolean("canDisableReminders") != true ||
                adminSnap.getString("roleTitle") != "Mekanik Sorumlusu"
            ) {
                try {
                    adminRef.update(
                        mapOf(
                            "roleTitle" to "Mekanik Sorumlusu",
                            "canSendNotification" to true,
                            "canDisableReminders" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                }
            }

            // 2. Seed or upgrade Takım Kaptanı Demir Kutay Savaşal (Yazılım Sorumlusu)
            val demirRef = teamRef().collection("members").document(DEMIR_MEMBER_DOC_ID)
            val demirSnap = try {
                demirRef.get().await()
            } catch (_: FirebaseFirestoreException) {
                null
            }
            if (demirSnap == null || !demirSnap.exists()) {
                val existingMembersCount = try {
                    teamRef().collection("members")
                        .whereArrayContains("memberUids", uid)
                        .get()
                        .await()
                        .size()
                } catch (_: Exception) {
                    1
                }
                if (existingMembersCount <= 2) {
                    val demirPayload = mapOf(
                        "teamId" to TEAM_ID,
                        "createdByUid" to uid,
                        "memberUids" to memberUids,
                        "fullName" to "Demir Kutay Savaşal",
                        "roleTitle" to "Takım Kaptanı • Yazılım Sorumlusu",
                        "username" to "demir",
                        "passwordHash" to sha256("Demir1234"),
                        "adminFlag" to false,
                        "canPostAnnouncement" to true,
                        "canEditSchedule" to true,
                        "canSendNotification" to true,
                        "canDisableReminders" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    try {
                        demirRef.set(demirPayload).await()
                    } catch (_: Exception) {
                    }
                }
            } else if (
                demirSnap.getString("roleTitle") == "Takım Kaptanı" ||
                demirSnap.get("canDisableReminders") == null
            ) {
                try {
                    val updates = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (demirSnap.getString("roleTitle") == "Takım Kaptanı") {
                        updates["roleTitle"] = "Takım Kaptanı • Yazılım Sorumlusu"
                    }
                    if (demirSnap.get("canDisableReminders") == null) {
                        updates["canDisableReminders"] = true
                    }
                    demirRef.update(updates).await()
                } catch (_: Exception) {
                }
            }

            // 3. Seed Ayşe İpek (Takım Kaptan Yardımcısı • Tasarım Sorumlusu)
            val ayseRef = teamRef().collection("members").document(AYSE_MEMBER_DOC_ID)
            val ayseSnap = try {
                ayseRef.get().await()
            } catch (_: FirebaseFirestoreException) {
                null
            }
            if (ayseSnap == null || !ayseSnap.exists()) {
                val existingMembersCount = try {
                    teamRef().collection("members")
                        .whereArrayContains("memberUids", uid)
                        .get()
                        .await()
                        .size()
                } catch (_: Exception) {
                    2
                }
                if (existingMembersCount <= 2) {
                    val aysePayload = mapOf(
                        "teamId" to TEAM_ID,
                        "createdByUid" to uid,
                        "memberUids" to memberUids,
                        "fullName" to "Ayşe İpek",
                        "roleTitle" to "Takım Kaptan Yardımcısı • Tasarım Sorumlusu",
                        "username" to "ayse",
                        "passwordHash" to sha256("Ayse1234"),
                        "adminFlag" to false,
                        "canPostAnnouncement" to true,
                        "canEditSchedule" to false,
                        "canSendNotification" to false,
                        "canDisableReminders" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    try {
                        ayseRef.set(aysePayload).await()
                    } catch (_: Exception) {
                    }
                }
            } else if (ayseSnap.get("canDisableReminders") == null) {
                try {
                    ayseRef.update(
                        mapOf(
                            "canDisableReminders" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                }
            }

            Result.success(memberUids)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Propagates any newly joined device Google UIDs onto shared team documents so
     * real-time sync works seamlessly across multiple team phones.
     */
    suspend fun syncWorkspaceUidsAcrossTeamDocs(workspaceUids: List<String>) {
        if (workspaceUids.isEmpty()) return
        val uid = auth.currentUser?.uid ?: return
        val subcollections = listOf("members", "announcements", "tasks", "messages", "participants", "notifications")
        for (col in subcollections) {
            try {
                val docs = teamRef().collection(col)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                for (doc in docs.documents) {
                    val docUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val missing = workspaceUids.filter { it !in docUids }
                    if (missing.isNotEmpty()) {
                        val updatePayload = if (col == "messages") {
                            mapOf("memberUids" to FieldValue.arrayUnion(*missing.toTypedArray()))
                        } else {
                            mapOf(
                                "memberUids" to FieldValue.arrayUnion(*missing.toTypedArray()),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        }
                        doc.reference.update(updatePayload).await()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun getCurrentWorkspaceUids(): List<String> {
        val uid = requireUserId()
        return try {
            val wsSnap = teamRef().get().await()
            val list = (wsSnap.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.distinct() ?: emptyList()
            if (uid in list) list else (list + uid).distinct()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            listOf(uid)
        }
    }

    suspend fun authenticate(username: String, password: String): Result<TeamMember> {
        val trimmed = username.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Kullanıcı adı ve şifre boş bırakılamaz."))
        }
        return try {
            val uid = requireUserId()
            ensureWorkspaceAndAdminSeeded()
            val snapshot = teamRef().collection("members")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val membersList = snapshot.toObjects(
                TeamMember::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val member = membersList.firstOrNull { it.username.equals(trimmed, ignoreCase = true) }
                ?: return Result.failure(IllegalArgumentException("Kullanıcı adı veya şifre hatalı."))

            val expectedHash = sha256(password)
            if (member.passwordHash == expectedHash) {
                prefs.setLoggedInMemberId(member.id)
                Result.success(member)
            } else {
                Result.failure(IllegalArgumentException("Kullanıcı adı veya şifre hatalı."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "teams/$TEAM_ID/members")
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Sunucuya bağlanılamadı."))
        }
    }

    suspend fun logoutMemberSession(currentMemberId: String?) {
        if (!currentMemberId.isNullOrBlank()) {
            leaveMeeting(currentMemberId)
        }
        prefs.setLoggedInMemberId(null)
    }

    suspend fun addMember(
        fullName: String,
        roleTitle: String,
        username: String,
        password: String,
        canPostAnnouncement: Boolean,
        canEditSchedule: Boolean,
        canSendNotification: Boolean,
        canDisableReminders: Boolean = false
    ): Result<Unit> {
        val cleanName = fullName.trim()
        val cleanUser = username.trim().lowercase(Locale.ROOT)
        if (cleanName.length !in 2..80) {
            return Result.failure(IllegalArgumentException("Üye ismi 2-80 karakter olmalıdır."))
        }
        if (cleanUser.length !in 3..40 || cleanUser.contains(" ")) {
            return Result.failure(IllegalArgumentException("Kullanıcı adı 3-40 karakter ve boşluksuz olmalıdır."))
        }
        if (password.length < 4) {
            return Result.failure(IllegalArgumentException("Şifre en az 4 karakter olmalıdır."))
        }
        val path = "teams/$TEAM_ID/members"
        return try {
            val uid = requireUserId()
            val existingDocs = teamRef().collection("members")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .toObjects(TeamMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            if (existingDocs.any { it.username.equals(cleanUser, ignoreCase = true) }) {
                return Result.failure(IllegalArgumentException("Bu kullanıcı adı zaten kayıtlı."))
            }

            val memberUids = getCurrentWorkspaceUids()
            val docRef = teamRef().collection("members").document()
            val payload = mapOf(
                "teamId" to TEAM_ID,
                "createdByUid" to uid,
                "memberUids" to memberUids,
                "fullName" to cleanName,
                "roleTitle" to roleTitle.trim().ifBlank { "Ekip Üyesi" }.take(80),
                "username" to cleanUser,
                "passwordHash" to sha256(password),
                "adminFlag" to false,
                "canPostAnnouncement" to canPostAnnouncement,
                "canEditSchedule" to canEditSchedule,
                "canSendNotification" to canSendNotification,
                "canDisableReminders" to canDisableReminders,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberPermissions(
        member: TeamMember,
        canPostAnnouncement: Boolean,
        canEditSchedule: Boolean,
        canSendNotification: Boolean,
        canDisableReminders: Boolean
    ): Result<Unit> {
        val path = "teams/$TEAM_ID/members/${member.id}"
        return try {
            requireUserId()
            require(member.id.isNotBlank()) { "Member ID missing" }
            teamRef().collection("members").document(member.id)
                .update(
                    mapOf(
                        "canPostAnnouncement" to canPostAnnouncement,
                        "canEditSchedule" to canEditSchedule,
                        "canSendNotification" to canSendNotification,
                        "canDisableReminders" to canDisableReminders,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberCredentials(
        member: TeamMember,
        newUsername: String,
        newPassword: String
    ): Result<Unit> {
        val cleanUser = newUsername.trim().lowercase(Locale.ROOT)
        if (cleanUser.length !in 3..40 || cleanUser.contains(" ")) {
            return Result.failure(IllegalArgumentException("Kullanıcı adı 3-40 karakter ve boşluksuz olmalıdır."))
        }
        if (newPassword.isNotEmpty() && newPassword.length < 4) {
            return Result.failure(IllegalArgumentException("Yeni şifre en az 4 karakter olmalıdır."))
        }
        val path = "teams/$TEAM_ID/members/${member.id}"
        return try {
            val uid = requireUserId()
            require(member.id.isNotBlank()) { "Member ID missing" }
            val existingDocs = teamRef().collection("members")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .toObjects(TeamMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existingDocs.any { it.id != member.id && it.username.equals(cleanUser, ignoreCase = true) }) {
                return Result.failure(IllegalArgumentException("Bu kullanıcı adı başka bir üyede kayıtlı."))
            }
            val updates = mutableMapOf<String, Any>(
                "username" to cleanUser,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newPassword.isNotEmpty()) {
                updates["passwordHash"] = sha256(newPassword)
            }
            teamRef().collection("members").document(member.id)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(memberId: String): Result<Unit> {
        val path = "teams/$TEAM_ID/members/$memberId"
        return try {
            requireUserId()
            require(memberId.isNotBlank()) { "Member ID missing" }
            teamRef().collection("members").document(memberId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addAnnouncement(
        title: String,
        content: String,
        author: TeamMember,
        isPinned: Boolean
    ): Result<Unit> {
        if (!author.adminFlag && !author.canPostAnnouncement) {
            return Result.failure(SecurityException("Duyuru paylaşma yetkiniz yok."))
        }
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(2000)
        if (cleanTitle.isEmpty() || cleanContent.isEmpty()) {
            return Result.failure(IllegalArgumentException("Başlık ve içerik boş bırakılamaz."))
        }
        val path = "teams/$TEAM_ID/announcements"
        return try {
            val uid = requireUserId()
            val memberUids = getCurrentWorkspaceUids()
            val dateLabel = SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date())
            val payload = mapOf(
                "teamId" to TEAM_ID,
                "createdByUid" to uid,
                "memberUids" to memberUids,
                "title" to cleanTitle,
                "content" to cleanContent,
                "authorName" to author.fullName.take(80),
                "authorRole" to author.roleTitle.ifBlank { "Ekip Üyesi" }.take(80),
                "dateLabel" to dateLabel,
                "pinned" to isPinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            teamRef().collection("announcements").document().set(payload).await()

            // Automatically push a team-wide notification for the new announcement
            createNotificationInternal(
                uid = uid,
                memberUids = memberUids,
                targetMemberId = "ALL",
                targetMemberName = "Tüm Ekip",
                title = "Yeni Duyuru: $cleanTitle",
                message = cleanContent.take(300),
                category = "ANNOUNCEMENT",
                sender = author
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinAnnouncement(announcement: Announcement): Result<Unit> {
        val path = "teams/$TEAM_ID/announcements/${announcement.id}"
        return try {
            requireUserId()
            require(announcement.id.isNotBlank())
            teamRef().collection("announcements").document(announcement.id)
                .update(
                    mapOf(
                        "pinned" to !announcement.pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        val path = "teams/$TEAM_ID/announcements/$id"
        return try {
            requireUserId()
            require(id.isNotBlank())
            teamRef().collection("announcements").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addTask(
        targetMemberId: String,
        targetMemberName: String,
        title: String,
        description: String,
        weekNumber: Int,
        dueDateLabel: String,
        reminderTimeLabel: String,
        category: String,
        actor: TeamMember
    ): Result<Unit> {
        if (!actor.adminFlag && !actor.canEditSchedule) {
            return Result.failure(SecurityException("Program düzenleme yetkiniz yok."))
        }
        val cleanTitle = title.trim().take(140)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Görev başlığı boş bırakılamaz."))
        }
        val safeTargetId = targetMemberId.trim().ifBlank { actor.id }.take(128)
        val safeAssignee = targetMemberName.trim().ifBlank { actor.fullName }.take(80)
        val safeDue = dueDateLabel.trim().ifBlank { "Cuma" }.take(40)
        val safeTime = reminderTimeLabel.trim().ifBlank { "15:30" }.take(20)
        val safeWeek = weekNumber.coerceIn(1, 52)
        val path = "teams/$TEAM_ID/tasks"
        return try {
            val uid = requireUserId()
            val memberUids = getCurrentWorkspaceUids()
            val payload = mapOf(
                "teamId" to TEAM_ID,
                "createdByUid" to uid,
                "memberUids" to memberUids,
                "targetMemberId" to safeTargetId,
                "title" to cleanTitle,
                "description" to description.trim().take(500),
                "weekNumber" to safeWeek.toLong(),
                "weekRangeLabel" to weekRangeFor(safeWeek),
                "dueDateLabel" to safeDue,
                "reminderTimeLabel" to safeTime,
                "assigneeName" to safeAssignee,
                "category" to category.trim().ifBlank { "Genel" }.take(40),
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            teamRef().collection("tasks").document().set(payload).await()

            // Automatically notify the assigned member (or entire team)
            createNotificationInternal(
                uid = uid,
                memberUids = memberUids,
                targetMemberId = safeTargetId,
                targetMemberName = safeAssignee,
                title = "Yeni Görev: $cleanTitle",
                message = "$safeAssignee için Hafta $safeWeek ($safeDue $safeTime) programına eklendi.",
                category = "TASK",
                sender = actor
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        task: ScheduleTask,
        targetMemberId: String,
        targetMemberName: String,
        title: String,
        description: String,
        weekNumber: Int,
        dueDateLabel: String,
        reminderTimeLabel: String,
        category: String,
        actor: TeamMember
    ): Result<Unit> {
        if (!actor.adminFlag && !actor.canEditSchedule) {
            return Result.failure(SecurityException("Program düzenleme yetkiniz yok."))
        }
        val cleanTitle = title.trim().take(140)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Görev başlığı boş bırakılamaz."))
        }
        val safeTargetId = targetMemberId.trim().ifBlank { task.targetMemberId.ifBlank { actor.id } }.take(128)
        val safeAssignee = targetMemberName.trim().ifBlank { task.assigneeName.ifBlank { actor.fullName } }.take(80)
        val safeDue = dueDateLabel.trim().ifBlank { "Cuma" }.take(40)
        val safeTime = reminderTimeLabel.trim().ifBlank { "15:30" }.take(20)
        val safeWeek = weekNumber.coerceIn(1, 52)
        val path = "teams/$TEAM_ID/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank())
            val memberUids = getCurrentWorkspaceUids()
            teamRef().collection("tasks").document(task.id)
                .update(
                    mapOf(
                        "targetMemberId" to safeTargetId,
                        "assigneeName" to safeAssignee,
                        "title" to cleanTitle,
                        "description" to description.trim().take(500),
                        "weekNumber" to safeWeek.toLong(),
                        "weekRangeLabel" to weekRangeFor(safeWeek),
                        "dueDateLabel" to safeDue,
                        "reminderTimeLabel" to safeTime,
                        "category" to category.trim().ifBlank { "Genel" }.take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            createNotificationInternal(
                uid = uid,
                memberUids = memberUids,
                targetMemberId = safeTargetId,
                targetMemberName = safeAssignee,
                title = "Program Düzenlendi: $cleanTitle",
                message = "$safeAssignee için Hafta $safeWeek ($safeDue $safeTime) görevi güncellendi.",
                category = "TASK",
                sender = actor
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(task: ScheduleTask): Result<Unit> {
        val path = "teams/$TEAM_ID/tasks/${task.id}"
        return try {
            requireUserId()
            require(task.id.isNotBlank())
            teamRef().collection("tasks").document(task.id)
                .update(
                    mapOf(
                        "completed" to !task.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(id: String): Result<Unit> {
        val path = "teams/$TEAM_ID/tasks/$id"
        return try {
            requireUserId()
            require(id.isNotBlank())
            teamRef().collection("tasks").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectNotification(
        targetMemberId: String,
        targetMemberName: String,
        title: String,
        message: String,
        sender: TeamMember
    ): Result<Unit> {
        if (!sender.adminFlag && !sender.canSendNotification) {
            return Result.failure(SecurityException("Bildirim gönderme yetkiniz yok."))
        }
        val cleanMessage = message.trim().take(1000)
        if (cleanMessage.isEmpty()) {
            return Result.failure(IllegalArgumentException("Bildirim metni boş bırakılamaz."))
        }
        val cleanTitle = title.trim().ifBlank { "İkarus Bildirim" }.take(120)
        val path = "teams/$TEAM_ID/notifications"
        return try {
            val uid = requireUserId()
            val memberUids = getCurrentWorkspaceUids()
            createNotificationInternal(
                uid = uid,
                memberUids = memberUids,
                targetMemberId = targetMemberId.ifBlank { "ALL" },
                targetMemberName = targetMemberName.ifBlank { "Tüm Ekip" },
                title = cleanTitle,
                message = cleanMessage,
                category = "DIRECT",
                sender = sender
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun createNotificationInternal(
        uid: String,
        memberUids: List<String>,
        targetMemberId: String,
        targetMemberName: String,
        title: String,
        message: String,
        category: String,
        sender: TeamMember
    ) {
        val payload = mapOf(
            "teamId" to TEAM_ID,
            "createdByUid" to uid,
            "memberUids" to memberUids,
            "targetMemberId" to targetMemberId.take(128),
            "targetMemberName" to targetMemberName.take(80),
            "title" to title.ifBlank { "İkarus Bildirim" }.take(120),
            "message" to message.ifBlank { "Yeni ekip bildirimi" }.take(1000),
            "category" to category.take(30),
            "senderMemberId" to sender.id.ifBlank { "system" }.take(128),
            "senderName" to sender.fullName.ifBlank { "İkarus" }.take(80),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            teamRef().collection("notifications").document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "teams/$TEAM_ID/notifications")
            if (category == "DIRECT") throw e
        }
    }

    suspend fun sendChatMessage(
        channel: String,
        sender: TeamMember,
        content: String,
        attachmentType: String = "",
        attachmentName: String = "",
        attachmentMimeType: String = "",
        attachmentDataBase64: String = ""
    ): Result<Unit> {
        val clean = content.trim().take(2000)
        if (clean.isEmpty() && attachmentType.isBlank()) return Result.success(Unit)
        val path = "teams/$TEAM_ID/messages"
        return try {
            val uid = requireUserId()
            val memberUids = getCurrentWorkspaceUids()
            val timeLabel = SimpleDateFormat("HH:mm", Locale("tr", "TR")).format(Date())
            val payload = mapOf(
                "teamId" to TEAM_ID,
                "createdByUid" to uid,
                "memberUids" to memberUids,
                "channel" to channel.take(40),
                "senderMemberId" to sender.id,
                "senderName" to sender.fullName.take(80),
                "senderRole" to sender.roleTitle.take(80),
                "senderAdmin" to sender.adminFlag,
                "content" to clean,
                "timeLabel" to timeLabel,
                "pinned" to false,
                "attachmentType" to attachmentType.take(20),
                "attachmentName" to attachmentName.take(160),
                "attachmentMimeType" to attachmentMimeType.take(120),
                "attachmentDataBase64" to attachmentDataBase64.take(850000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            teamRef().collection("messages").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinChatMessage(message: ChatMessage): Result<Unit> {
        val path = "teams/$TEAM_ID/messages/${message.id}"
        return try {
            requireUserId()
            require(message.id.isNotBlank())
            teamRef().collection("messages").document(message.id)
                .update(mapOf("pinned" to !message.pinned))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(message: ChatMessage, actor: TeamMember): Result<Unit> {
        if (!actor.adminFlag && message.senderMemberId != actor.id) {
            return Result.failure(SecurityException("Yalnızca kendi mesajlarınızı silebilirsiniz."))
        }
        val path = "teams/$TEAM_ID/messages/${message.id}"
        return try {
            requireUserId()
            require(message.id.isNotBlank())
            teamRef().collection("messages").document(message.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertMeetingParticipant(participant: MeetingParticipant): Result<Unit> {
        val path = "teams/$TEAM_ID/participants/${participant.memberId}"
        return try {
            val uid = requireUserId()
            require(participant.memberId.isNotBlank())
            val memberUids = getCurrentWorkspaceUids()
            val docRef = teamRef().collection("participants").document(participant.memberId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "micOn" to participant.micOn,
                        "cameraOn" to participant.cameraOn,
                        "screenSharing" to participant.screenSharing,
                        "inRoom" to participant.inRoom,
                        "memberUids" to memberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "teamId" to TEAM_ID,
                        "createdByUid" to uid,
                        "memberUids" to memberUids,
                        "memberId" to participant.memberId,
                        "name" to participant.name.take(80),
                        "roleTitle" to participant.roleTitle.take(80),
                        "micOn" to participant.micOn,
                        "cameraOn" to participant.cameraOn,
                        "screenSharing" to participant.screenSharing,
                        "inRoom" to participant.inRoom,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveMeeting(memberId: String): Result<Unit> {
        val path = "teams/$TEAM_ID/participants/$memberId"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            if (memberId.isBlank()) return Result.success(Unit)
            val docRef = teamRef().collection("participants").document(memberId)
            val snap = docRef.get().await()
            if (snap.exists() && uid in ((snap.get("memberUids") as? List<*>) ?: emptyList<Any>())) {
                docRef.update(
                    mapOf(
                        "inRoom" to false,
                        "cameraOn" to false,
                        "screenSharing" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        prefs.setReminderEnabled(enabled)
    }

    suspend fun setReminderIntervalMinutes(minutes: Int) {
        prefs.setReminderIntervalMinutes(minutes)
    }

    suspend fun setCurrentWeekNumber(week: Int) {
        prefs.setCurrentWeekNumber(week.coerceIn(1, 52))
    }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun handleFlowError(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val fsErr = extractFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        val exceptionToLog = fsErr ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    companion object {
        const val TEAM_ID = "ikarus_main"
        private const val ADMIN_MEMBER_DOC_ID = "member_muhammed"
        private const val DEMIR_MEMBER_DOC_ID = "member_demir"
        private const val AYSE_MEMBER_DOC_ID = "member_ayse"

        fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun weekRangeFor(week: Int): String = when (week) {
            1 -> "7 Eyl - 13 Eyl"
            2 -> "14 Eyl - 20 Eyl"
            3 -> "21 Eyl - 27 Eyl"
            4 -> "28 Eyl - 4 Eki"
            5 -> "5 Eki - 11 Eki"
            6 -> "12 Eki - 18 Eki"
            7 -> "19 Eki - 25 Eki"
            8 -> "26 Eki - 1 Kas"
            9 -> "2 Kas - 8 Kas"
            10 -> "9 Kas - 15 Kas"
            11 -> "16 Kas - 22 Kas"
            12 -> "23 Kas - 29 Kas"
            13 -> "30 Kas - 6 Ara"
            14 -> "7 Ara - 13 Ara"
            15 -> "14 Ara - 20 Ara"
            16 -> "21 Ara - 27 Ara"
            17 -> "28 Ara - 3 Oca"
            18 -> "4 Oca - 10 Oca"
            19 -> "11 Oca - 17 Oca"
            20 -> "18 Oca - 24 Oca"
            21 -> "25 Oca - 31 Oca"
            22 -> "1 Şub - 7 Şub"
            23 -> "8 Şub - 14 Şub"
            24 -> "15 Şub - 21 Şub"
            25 -> "22 Şub - 28 Şub"
            26 -> "1 Mar - 7 Mar"
            27 -> "8 Mar - 14 Mar"
            28 -> "15 Mar - 21 Mar"
            29 -> "22 Mar - 28 Mar"
            30 -> "29 Mar - 4 Nis"
            31 -> "5 Nis - 11 Nis"
            32 -> "12 Nis - 18 Nis"
            33 -> "19 Nis - 25 Nis"
            34 -> "26 Nis - 2 May"
            35 -> "3 May - 9 May"
            36 -> "10 May - 16 May"
            else -> "Hafta $week"
        }
    }
}
