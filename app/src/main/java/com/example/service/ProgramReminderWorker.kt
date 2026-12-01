package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.SessionPreferences
import com.example.data.model.ScheduleTask
import com.example.data.model.TeamNotification
import com.example.data.repository.IkarusRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class ProgramReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
            val prefs = SessionPreferences(applicationContext)
            val currentMemberId = prefs.loggedInMemberId.first()
            val seenIds = prefs.seenNotificationIds.first()
            val db = FirebaseFirestore.getInstance(
                applicationContext.getString(R.string.firestore_database_id)
            )
            val teamRef = db.collection("teams").document(IkarusRepository.TEAM_ID)

            // 1. Deliver any unseen targeted/team notifications
            if (!currentMemberId.isNullOrBlank()) {
                val notifSnap = teamRef.collection("notifications")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                val notifications = notifSnap.toObjects(
                    TeamNotification::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val unseen = notifications.filter { notif ->
                    notif.id.isNotBlank() &&
                        notif.id !in seenIds &&
                        (notif.targetMemberId == currentMemberId || notif.targetMemberId == "ALL") &&
                        (notif.senderMemberId != currentMemberId || (notif.category == "DIRECT" && notif.targetMemberId == currentMemberId))
                }
                unseen.forEach { notif ->
                    ReminderScheduler.showDirectNotification(
                        context = applicationContext,
                        notificationKey = notif.id.hashCode(),
                        title = notif.title.ifBlank { "İkarus Bildirim" },
                        message = if (notif.senderName.isNotBlank()) "${notif.senderName}: ${notif.message}" else notif.message
                    )
                }
                if (unseen.isNotEmpty()) {
                    prefs.markNotificationsSeen(unseen.map { it.id }.toSet())
                }
            }

            // 2. Remind about pending tasks assigned to this member
            val taskSnap = teamRef.collection("tasks")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()

            val pendingTasks = taskSnap.toObjects(
                ScheduleTask::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { task ->
                !task.completed && (
                    currentMemberId.isNullOrBlank() ||
                        task.targetMemberId == currentMemberId ||
                        task.targetMemberId == "ALL" ||
                        task.targetMemberId.isBlank()
                    )
            }

            if (pendingTasks.isNotEmpty()) {
                val activeWeek = prefs.currentWeekNumber.first().toLong()
                val overdueCount = pendingTasks.count { it.weekNumber < activeWeek }
                val firstTitle = pendingTasks.first().title
                val summaryText = buildString {
                    append("${pendingTasks.size} aktif görevin bekliyor")
                    if (overdueCount > 0) append(" ($overdueCount geciken)")
                    append(" • Öncelikli: $firstTitle")
                }
                ReminderScheduler.showReminderNotification(
                    context = applicationContext,
                    title = "İkarus Program Hatırlatıcısı",
                    message = summaryText
                )
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "ikarus_program_reminders"
    const val DIRECT_CHANNEL_ID = "ikarus_direct_notifications"
    private const val UNIQUE_WORK_NAME = "ikarus_continuous_program_reminder"
    private const val NOTIFICATION_ID = 2026

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.reminder_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(DIRECT_CHANNEL_ID) == null) {
                val directChannel = NotificationChannel(
                    DIRECT_CHANNEL_ID,
                    "İkarus Ekip Bildirimleri",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Yönetici ve takım kaptanından gelen anlık bildirimler, görevler ve duyurular"
                }
                manager.createNotificationChannel(directChannel)
            }
        }
    }

    fun areAppNotificationsBlocked(context: Context): Boolean {
        ensureChannel(context)
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val reminderOff = manager.getNotificationChannel(CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE
            val directOff = manager.getNotificationChannel(DIRECT_CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE
            if (reminderOff || directOff) return true
        }
        return false
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun scheduleContinuousReminder(context: Context, intervalMinutes: Int) {
        ensureChannel(context)
        val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<ProgramReminderWorker>(
            safeMinutes,
            TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelContinuousReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    fun triggerImmediateReminder(context: Context) {
        ensureChannel(context)
        val request = OneTimeWorkRequestBuilder<ProgramReminderWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }

    fun showReminderNotification(context: Context, title: String, message: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_ID,
            notificationId = NOTIFICATION_ID,
            priority = NotificationCompat.PRIORITY_DEFAULT,
            title = title,
            message = message
        )
    }

    fun showDirectNotification(
        context: Context,
        notificationKey: Int,
        title: String,
        message: String
    ) {
        val safeId = if (notificationKey == NOTIFICATION_ID || notificationKey == 0) 3001 else notificationKey
        postNotification(
            context = context,
            channelId = DIRECT_CHANNEL_ID,
            notificationId = safeId,
            priority = NotificationCompat.PRIORITY_HIGH,
            title = title,
            message = message
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        priority: Int,
        title: String,
        message: String
    ) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
