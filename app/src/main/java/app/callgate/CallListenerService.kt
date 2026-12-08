package app.callgate

import android.app.PendingIntent
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.widget.Toast

class CallListenerService : NotificationListenerService() {

    private val handled = HashMap<String, Long>()
    private val ui = Handler(Looper.getMainLooper())

    private val declineWords = listOf(
        "decline", "reject", "weiger", "afwijz", "rechaz", "refus", "ablehn", "recus", "rifiut"
    )

    private fun say(msg: String) {
        ui.post { Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show() }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp" && sbn.packageName != "com.whatsapp.w4b") return

        val n = sbn.notification
        val title = n.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()?.trim() ?: ""
        val text = n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString()?.trim() ?: ""
        val actions = n.actions
        val labels = actions?.joinToString(" / ") { it.title?.toString() ?: "?" } ?: "none"

        say("CG saw: [$title] [$text] cat=${n.category} actions=$labels")

        if (!Prefs.enabled(this)) { say("CG: switch is OFF"); return }
        if (actions == null || actions.size < 2) return

        val decline = actions.firstOrNull { a ->
            val t = a.title?.toString() ?: ""
            declineWords.any { w -> t.contains(w, ignoreCase = true) }
        } ?: return

        val now = System.currentTimeMillis()
        val it = handled.entries.iterator()
        while (it.hasNext()) if (now - it.next().value > 60_000) it.remove()
        if (handled.containsKey(sbn.key)) return

        val cands = listOf(title, text).filter { it.isNotEmpty() }
        val listed = Prefs.names(this).any { name -> cands.any { c -> c.equals(name, ignoreCase = true) } }
        val shouldDecline = if (Prefs.mode(this) == Prefs.MODE_BLOCK) listed else !listed
        if (!shouldDecline) { say("CG: call from [$title], not declining"); return }

        handled[sbn.key] = now
        try {
            decline.actionIntent.send()
            say("CG: declined call from [$title]")
        } catch (e: PendingIntent.CanceledException) {
            say("CG: decline button expired")
        }
    }
}
