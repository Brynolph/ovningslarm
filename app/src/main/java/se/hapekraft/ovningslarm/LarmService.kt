package se.hapekraft.ovningslarm

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Tar emot larm från servern och visar dem som larmnotis med signal, även när telefonen är låst. */
class LarmService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        saveToken(this, token)
    }

    override fun onMessageReceived(msg: RemoteMessage) {
        val d = msg.data
        val title = d["title"] ?: "ÖVNING"
        val body = d["body"] ?: ""
        val id = d["id"] ?: "larm"
        showLarm(this, id, title, body)
    }

    companion object {
        fun saveToken(ctx: Context, token: String) {
            ctx.getSharedPreferences("ovn", Context.MODE_PRIVATE).edit().putString("fcm", token).apply()
        }

        fun showLarm(ctx: Context, id: String, title: String, body: String) {
            val open = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("larm", id)
            }
            val pi = PendingIntent.getActivity(
                ctx, id.hashCode(), open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(ctx, App.CHANNEL_LARM)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setColor(0xFFF2C230.toInt())
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setFullScreenIntent(pi, true)
                .build()
            // Signalen upprepas tills larmet öppnas eller sveps bort
            n.flags = n.flags or Notification.FLAG_INSISTENT
            try {
                NotificationManagerCompat.from(ctx).notify(id.hashCode(), n)
            } catch (e: SecurityException) {
                // Notisbehörighet saknas – appen visar larmet när den öppnas
            }
        }
    }
}
