package app.callgate

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class CallListenerService : NotificationListenerService() {

    private val handled = HashMap<String, Long>()

    // Button labels WhatsApp uses for "Decline" in different phone languages.
    // Add more words here if your phone is set to another language.
    private val declineWords = listOf(
        "decline", "reject", "weiger", "afwijz", "rechaz", "refus", "ablehn", "recus", "rifiut"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp" && sbn.packageName != "com.whatsapp.w4b") return
        if (!Prefs.enabled(this)) return

        val n = sbn.notification
        if (n.category != Notification.CATEGORY_CALL) return
        val actions = n.actions ?: return
        if (actions.size < 2) return

        val now = System.currentTimeMillis()
        val it = handled.entries.iterator()
        while (it.hasNext()) if (now - it.next().value > 60_000) it.remove()
        if (handled.containsKey(sbn.key)) return

        val caller = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        if (caller.isNullOrEmpty()) return
        if (!Prefs.shouldDecline(this, caller)) return

        val decline = actions.firstOrNull { a ->
            val t = a.title?.toString() ?: ""
            declineWords.any { w -> t.contains(w, ignoreCase = true) }
        } ?: return

        handled[sbn.key] = now
        try {
            decline.actionIntent.send()
        } catch (e: PendingIntent.CanceledException) {
            // notification vanished before we could tap it
        }
    }
}
