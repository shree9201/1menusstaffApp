package com.droptechsolution.menus.push

import com.onesignal.notifications.INotificationReceivedEvent
import com.onesignal.notifications.INotificationServiceExtension

class OneSignalNotificationServiceExtension : INotificationServiceExtension {

    override fun onNotificationReceived(event: INotificationReceivedEvent) {
        val context = event.context
        val presenter = PushNotificationPresenter(context)
        presenter.ensureChannel()
        event.notification.setExtender { builder ->
            presenter.applyStyle(builder, event.notification)
            builder.setChannelId(PushNotificationPresenter.CHANNEL_ID)
            builder
        }
    }
}
