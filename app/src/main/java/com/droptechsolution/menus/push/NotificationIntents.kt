package com.droptechsolution.menus.push

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.droptechsolution.menus.MainActivity
import com.onesignal.notifications.INotification
import org.json.JSONObject

object NotificationIntents {
    const val EXTRA_FROM_PUSH = "extra_from_push_notification"
    const val EXTRA_NOTIFICATION_ID = "extra_push_notification_id"
    const val EXTRA_TITLE = "extra_push_title"
    const val EXTRA_BODY = "extra_push_body"
    const val EXTRA_ADDITIONAL_DATA = "extra_push_additional_data"

    fun mainActivityIntent(
        context: Context,
        notificationId: String?,
        title: String?,
        body: String?,
        additionalData: JSONObject?,
    ): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_FROM_PUSH, true)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId.orEmpty())
            putExtra(EXTRA_TITLE, title.orEmpty())
            putExtra(EXTRA_BODY, body.orEmpty())
            putExtra(EXTRA_ADDITIONAL_DATA, additionalData?.toString().orEmpty())
        }

    fun contentPendingIntent(
        context: Context,
        notification: INotification,
    ): PendingIntent {
        val intent = mainActivityIntent(
            context = context,
            notificationId = notification.notificationId,
            title = notification.title,
            body = notification.body,
            additionalData = notification.additionalData,
        )
        val requestCode = notification.androidNotificationId.takeIf { it != 0 }
            ?: notification.notificationId.hashCode()
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_IMMUTABLE
            } else {
                0
            }
        return PendingIntent.getActivity(context, requestCode, intent, flags)
    }

    /**
     * Hook for future in-app navigation from a notification tap.
     * Extras currently include [EXTRA_ADDITIONAL_DATA] as a JSON string.
     */
    fun handleIncoming(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_FROM_PUSH, false) != true) return
        // Future: parse EXTRA_ADDITIONAL_DATA and navigate (e.g. request details).
    }
}
