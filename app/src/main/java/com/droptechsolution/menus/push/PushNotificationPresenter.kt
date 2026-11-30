package com.droptechsolution.menus.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.droptechsolution.menus.R
import com.onesignal.notifications.INotification
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class PushNotificationPresenter(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        manager.deleteNotificationChannel(SYSTEM_RINGTONE_CHANNEL_ID)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = CHANNEL_DESCRIPTION
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            setSound(alertSoundUri(appContext), alertAudioAttributes())
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setBypassDnd(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun display(notification: INotification) {
        ensureChannel()
        executor.execute {
            val imageUrl = imageUrlFrom(notification)
            val image = imageUrl?.let { loadBitmap(it) }
            show(notification, image)
        }
    }

    fun applyStyle(
        builder: NotificationCompat.Builder,
        notification: INotification,
        image: Bitmap? = null,
    ): NotificationCompat.Builder {
        val title = notification.title?.takeIf { it.isNotBlank() } ?: "1Menus"
        val body = notification.body.orEmpty()
        val picture = image ?: imageUrlFrom(notification)?.let { loadBitmap(it) }

        builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                if (picture != null) {
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(picture)
                        .setSummaryText(body)
                } else {
                    NotificationCompat.BigTextStyle().bigText(body)
                },
            )
            .setChannelId(CHANNEL_ID)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setSound(alertSoundUri(appContext), AudioManager.STREAM_RING)
            .setVibrate(VIBRATION_PATTERN)
            .setDefaults(0)
            .setContentIntent(NotificationIntents.contentPendingIntent(appContext, notification))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(false)

        if (picture != null) {
            builder.setLargeIcon(picture)
        }
        return builder
    }

    private fun show(notification: INotification, image: Bitmap?) {
        if (!canPostNotifications()) return
        val notificationId = notification.androidNotificationId.takeIf { it != 0 }
            ?: notification.notificationId.hashCode()
        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
        applyStyle(builder, notification, image)
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, builder.build())
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            manager.areNotificationsEnabled()
        } else {
            true
        }
    }

    private fun imageUrlFrom(notification: INotification): String? {
        notification.bigPicture?.takeIf { it.isNotBlank() }?.let { return it }
        notification.largeIcon?.takeIf { it.isNotBlank() }?.let { return it }
        return imageUrlFromData(notification.additionalData)
    }

    companion object {
        const val CHANNEL_ID = "menus_push_alerts_custom_ring"
        private const val LEGACY_CHANNEL_ID = "menus_push_alerts"
        private const val SYSTEM_RINGTONE_CHANNEL_ID = "menus_push_alerts_ringtone"
        private const val CHANNEL_NAME = "Service alerts"
        private const val CHANNEL_DESCRIPTION = "High-priority alerts with a custom ring"
        private val VIBRATION_PATTERN = longArrayOf(0, 400, 200, 400)
        private const val IMAGE_TIMEOUT_MS = 4_000

        fun imageUrlFromData(data: JSONObject?): String? {
            if (data == null) return null
            val keys = listOf("image", "imageUrl", "image_url", "picture", "bigPicture", "big_picture")
            return keys.firstNotNullOfOrNull { key ->
                data.optString(key).takeIf { it.isNotBlank() }
            }
        }

        fun alertSoundUri(context: Context): Uri =
            Uri.parse("android.resource://${context.packageName}/${R.raw.alert_ring}")

        fun alertAudioAttributes(): AudioAttributes =
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

        fun loadBitmap(url: String): Bitmap? =
            runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = IMAGE_TIMEOUT_MS
                    readTimeout = IMAGE_TIMEOUT_MS
                    instanceFollowRedirects = true
                    doInput = true
                }
                connection.connect()
                connection.inputStream.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
    }
}
