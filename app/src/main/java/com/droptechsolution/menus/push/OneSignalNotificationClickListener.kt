package com.droptechsolution.menus.push

import android.content.Context
import com.onesignal.notifications.INotificationClickEvent
import com.onesignal.notifications.INotificationClickListener

class OneSignalNotificationClickListener(
    context: Context,
) : INotificationClickListener {

    private val appContext = context.applicationContext

    override fun onClick(event: INotificationClickEvent) {
        val notification = event.notification
        val intent = NotificationIntents.mainActivityIntent(
            context = appContext,
            notificationId = notification.notificationId,
            title = notification.title,
            body = notification.body,
            additionalData = notification.additionalData,
        )
        appContext.startActivity(intent)
        NotificationIntents.handleIncoming(intent)
    }
}
