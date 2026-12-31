package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.LogoImageEncoder
import com.example.data.NewsItem
import com.example.data.NotificationItem

object JcbSeenPrefs {
    private const val PREFS_NAME = "jcb_notification_prefs"
    private const val KEY_SEEN_NEWS_IDS = "seen_news_ids"
    private const val KEY_NOTIFIED_NOTIF_IDS = "notified_notif_ids"
    private const val KEY_PAUSED = "notifications_paused"
    private const val KEY_CACHED_LOGO = "cached_logo_data_url"
    private const val PREFIX_REMINDED_AT = "reminded_at_"

    const val REMINDER_INTERVAL_MS = 20L * 60L * 1000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSeenNewsIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_SEEN_NEWS_IDS, emptySet())?.toSet() ?: emptySet()

    fun markNewsSeen(context: Context, newsId: String): Set<String> {
        if (newsId.isBlank()) return getSeenNewsIds(context)
        val updated = getSeenNewsIds(context).toMutableSet().apply { add(newsId) }
        prefs(context).edit()
            .putStringSet(KEY_SEEN_NEWS_IDS, updated)
            .remove(PREFIX_REMINDED_AT + newsId)
            .apply()
        return updated
    }

    fun markAllNewsSeen(context: Context, newsIds: Collection<String>): Set<String> {
        val updated = getSeenNewsIds(context).toMutableSet().apply { addAll(newsIds.filter { it.isNotBlank() }) }
        val editor = prefs(context).edit().putStringSet(KEY_SEEN_NEWS_IDS, updated)
        newsIds.forEach { if (it.isNotBlank()) editor.remove(PREFIX_REMINDED_AT + it) }
        editor.apply()
        return updated
    }

    fun getLastRemindedAt(context: Context, newsId: String): Long =
        prefs(context).getLong(PREFIX_REMINDED_AT + newsId, 0L)

    fun shouldNotifyNewsNow(context: Context, newsId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (newsId.isBlank() || getNotificationsPaused(context)) return false
        if (getSeenNewsIds(context).contains(newsId)) return false
        val last = getLastRemindedAt(context, newsId)
        return last == 0L || (nowMs - last) >= REMINDER_INTERVAL_MS
    }

    fun recordNewsReminded(context: Context, newsId: String, nowMs: Long = System.currentTimeMillis()) {
        if (newsId.isBlank()) return
        prefs(context).edit().putLong(PREFIX_REMINDED_AT + newsId, nowMs).apply()
    }

    fun isNotifDispatched(context: Context, notifId: String): Boolean =
        prefs(context).getStringSet(KEY_NOTIFIED_NOTIF_IDS, emptySet())?.contains(notifId) == true

    fun markNotifDispatched(context: Context, notifId: String) {
        if (notifId.isBlank()) return
        val existing = prefs(context).getStringSet(KEY_NOTIFIED_NOTIF_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (existing.add(notifId)) {
            val trimmed = if (existing.size > 150) existing.toList().takeLast(100).toSet() else existing
            prefs(context).edit().putStringSet(KEY_NOTIFIED_NOTIF_IDS, trimmed).apply()
        }
    }

    fun getNotificationsPaused(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PAUSED, false)

    fun setNotificationsPaused(context: Context, paused: Boolean) {
        prefs(context).edit().putBoolean(KEY_PAUSED, paused).apply()
    }

    fun cacheLogoDataUrl(context: Context, logoDataUrl: String?) {
        val current = prefs(context).getString(KEY_CACHED_LOGO, null)
        if (current != logoDataUrl) {
            prefs(context).edit().putString(KEY_CACHED_LOGO, logoDataUrl).apply()
        }
    }

    fun getCachedLogoDataUrl(context: Context): String? =
        prefs(context).getString(KEY_CACHED_LOGO, null)
}

object JcbNotificationHelper {
    const val CHANNEL_ID = "jcb_official_channel"
    const val EXTRA_OPEN_NEWS_ID = "extra_open_news_id"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    private const val JCB_BRAND_GREEN = 0xFF0A6847.toInt()

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "JCB • Annonces & Rappels",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Annonces officielles JCB Bondoukou et rappels toutes les 20 minutes"
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showAnnouncementNotification(
        context: Context,
        news: NewsItem,
        isReminder: Boolean
    ) {
        if (!hasNotificationPermission(context) || JcbSeenPrefs.getNotificationsPaused(context)) return
        ensureChannel(context)

        val logoBitmap = loadJcbBrandBitmap(context)
        val bannerBitmap = LogoImageEncoder.decodeDataUrl(news.imageDataUrl)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_NEWS_ID, news.id)
            putExtra(EXTRA_OPEN_TAB, "home")
        }
        val requestCode = ("news_" + news.id).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val headerTitle = if (isReminder) {
            "JCB • Rappel (non lu)"
        } else {
            "JCB • ${news.categoryEnum.label}"
        }
        val bodyText = buildString {
            append(news.title)
            if (news.summary.isNotBlank()) {
                append("\n")
                append(news.summary)
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_jcb)
            .setLargeIcon(logoBitmap)
            .setColor(JCB_BRAND_GREEN)
            .setSubText("JCB Bondoukou")
            .setContentTitle(headerTitle)
            .setContentText(news.title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (bannerBitmap != null) {
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bannerBitmap)
                    .bigLargeIcon(logoBitmap)
                    .setBigContentTitle(headerTitle)
                    .setSummaryText(news.summary.ifBlank { news.title })
            )
        } else {
            builder.setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(headerTitle)
                    .bigText(bodyText)
            )
        }

        try {
            NotificationManagerCompat.from(context).notify(requestCode, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked mid-flight
        }
    }

    fun showMemberNotification(
        context: Context,
        notif: NotificationItem
    ) {
        if (!hasNotificationPermission(context) || JcbSeenPrefs.getNotificationsPaused(context)) return
        ensureChannel(context)

        val logoBitmap = loadJcbBrandBitmap(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TAB, "home")
        }
        val requestCode = ("notif_" + notif.id).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_jcb)
            .setLargeIcon(logoBitmap)
            .setColor(JCB_BRAND_GREEN)
            .setSubText("JCB Bondoukou")
            .setContentTitle("JCB • ${notif.title}")
            .setContentText(notif.message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("JCB • ${notif.title}")
                    .bigText(notif.message)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(requestCode, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun cancelNewsNotification(context: Context, newsId: String) {
        if (newsId.isBlank()) return
        try {
            NotificationManagerCompat.from(context).cancel(("news_" + newsId).hashCode())
        } catch (_: Exception) {
        }
    }

    private fun loadJcbBrandBitmap(context: Context): Bitmap {
        val custom = LogoImageEncoder.decodeDataUrl(JcbSeenPrefs.getCachedLogoDataUrl(context))
        val raw = custom ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_jcb_emblem)
        return toCircularIcon(raw, 192)
    }

    private fun toCircularIcon(source: Bitmap, targetSizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = targetSizePx / 2f

        canvas.drawCircle(radius, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

        val minSide = minOf(source.width, source.height).coerceAtLeast(1)
        val left = (source.width - minSide) / 2
        val top = (source.height - minSide) / 2
        val srcRect = Rect(left, top, left + minSide, top + minSide)
        val dstRect = Rect(0, 0, targetSizePx, targetSizePx)
        canvas.drawBitmap(source, srcRect, dstRect, paint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.WHITE
        }
        canvas.drawCircle(radius, radius, radius - 3f, borderPaint)
        return output
    }
}
