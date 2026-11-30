package com.droptechsolution.menus.push

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.onesignal.notifications.INotificationLifecycleListener
import com.onesignal.notifications.INotificationWillDisplayEvent

class OneSignalForegroundNotificationListener(
    context: Context,
) : INotificationLifecycleListener {

    private val presenter = PushNotificationPresenter(context)
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onWillDisplay(event: INotificationWillDisplayEvent) {
        event.preventDefault()
        val notification = event.notification
        mainHandler.post {
            presenter.display(notification)
        }
    }
}
