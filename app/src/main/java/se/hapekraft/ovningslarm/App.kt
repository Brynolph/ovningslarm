package se.hapekraft.ovningslarm

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.media.AudioAttributes
import android.net.Uri
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        initFirebase(this)
        createChannels()
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        // Ta bort den gamla gemensamma kanalen från första versionen
        nm.deleteNotificationChannel("larm_v1")
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        for ((ljud, namn) in LJUD) {
            val res = resources.getIdentifier("ljud_$ljud", "raw", packageName)
            val uri = Uri.parse(ContentResolver.SCHEME_ANDROID_RESOURCE + "://" + packageName + "/" + res)
            val ch = NotificationChannel(channelId(ljud), namn, NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Larmsignal: $namn"
                setSound(uri, attrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 300, 800, 300, 800, 300, 1500)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            nm.createNotificationChannel(ch)
        }
    }

    companion object {
        /** Ljud-id och kanalnamn som visas i telefonens inställningar. */
        val LJUD = listOf(
            "flyglarm" to "Flyglarm och beredskapslarm",
            "viktigt" to "Viktigt meddelande",
            "faran" to "Faran över",
            "evakuera" to "Evakuera och lämna platsen",
            "skadad" to "Skadad",
            "zon" to "Zonbyte",
            "pip" to "Övriga larm och meddelanden"
        )

        fun channelId(ljud: String) = "larm_${ljud}_v2"

        /** Vilken signal varje larmtyp får. */
        fun ljudFor(typ: String): String = when {
            typ == "flyglarm" || typ == "beredskap" -> "flyglarm"
            typ == "viktigt" -> "viktigt"
            typ == "faran" -> "faran"
            typ == "evakuera" || typ == "lamna" -> "evakuera"
            typ == "skadad" || typ == "duskadad" -> "skadad"
            typ.startsWith("zon_") -> "zon"
            else -> "pip"
        }

        fun initFirebase(app: Application) {
            if (FirebaseApp.getApps(app).isNotEmpty()) return
            val opts = FirebaseOptions.Builder()
                .setApplicationId(Config.FB_APP_ID)
                .setApiKey(Config.FB_API_KEY)
                .setProjectId(Config.FB_PROJECT_ID)
                .setGcmSenderId(Config.FB_SENDER_ID)
                .build()
            FirebaseApp.initializeApp(app, opts)
        }
    }
}
