package app.callgate

import android.app.ActivityOptions
import android.app.PendingIntent
import android.os.Build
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

    private fun tap(pi: PendingIntent): String {
        return try {
            if (Build.VERSION.SDK_INT >= 34) {
                val opts = ActivityOptions.makeBasic()
                opts.setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                pi.send(applicationContext, 0, null, null, null, null, opts.toBundle())
            } else {
                pi.send()
            }
            "sent"
        } catch (e: PendingIntent.CanceledException) {
            "expired"
        } catch (e: Exception) {
            "error " + e.javaClass.simpleName
        }
    }

    private fun stillRinging(key: String): Boolean =
        try { activeNotifications?.any { it.key == key } == true } catch (e: Exception) { false }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp" && sbn.packageName != "com.whatsapp.w4b") return

        val n = sbn.notification
        val title = n.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()?.trim() ?: ""
        val text = n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString()?.trim() ?: ""
        val actions = n.actions
        val labels = actions?.joinToString(" / ") { it.title?.toString() ?: "?" } ?: "none"

        if (n.category == "call") say("CG saw: [$title] [$text] actions=$labels")

        if (!Prefs.enabled(this)) return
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
        if (!shouldDecline) { say("CG: [$title] not on the decline list"); return }

        handled[sbn.key] = now
        val pi = decline.actionIntent
        say("CG: tapped Decline for [$title]: " + tap(pi))

        val key = sbn.key
        ui.postDelayed({
            if (stillRinging(key)) say("CG: still ringing, retry 1: " + tap(pi))
        }, 800)
        ui.postDelayed({
            if (stillRinging(key)) say("CG: still ringing, retry 2: " + tap(pi))
        }, 2500)
    }
}
