package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.NewsItem
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class AnnouncementReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (JcbSeenPrefs.getNotificationsPaused(applicationContext)) {
            return Result.success()
        }
        if (!JcbNotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = Firebase.firestore(dbId)

            // Refresh cached custom logo if available
            try {
                val brandingSnap = db.collection("public_config").document("branding").get().await()
                if (brandingSnap.exists()) {
                    val logoUrl = brandingSnap.getString("logoDataUrl")
                    JcbSeenPrefs.cacheLogoDataUrl(applicationContext, logoUrl)
                }
            } catch (_: Exception) {
            }

            val snapshot = db.collection("news")
                .whereEqualTo("status", "PUBLISHED")
                .get()
                .await()

            val now = System.currentTimeMillis()
            val publishedNews = snapshot.documents.mapNotNull { doc ->
                doc.toObject(NewsItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.copy(id = doc.id)
            }.sortedWith(
                compareByDescending<NewsItem> { it.pinned }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )

            val unseenDue = publishedNews.filter { item ->
                JcbSeenPrefs.shouldNotifyNewsNow(applicationContext, item.id, now)
            }

            // Show at most 2 unread reminders per 20-minute cycle to stay clean and informative
            unseenDue.take(2).forEach { news ->
                val wasNotifiedBefore = JcbSeenPrefs.getLastRemindedAt(applicationContext, news.id) > 0L
                JcbNotificationHelper.showAnnouncementNotification(
                    context = applicationContext,
                    news = news,
                    isReminder = wasNotifiedBefore
                )
                JcbSeenPrefs.recordNewsReminded(applicationContext, news.id, now)
            }

            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "jcb_20min_announcement_reminders"

        fun schedulePeriodicReminders(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<AnnouncementReminderWorker>(
                20,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
