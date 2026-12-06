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
        val sound = Uri.parse(ContentResolver.SCHEME_ANDROID_RESOURCE + "://" + packageName + "/" + R.raw.larm)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val larm = NotificationChannel(CHANNEL_LARM, "Larm", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Larm under övningen. Spelar larmsignal även när telefonen är låst."
            setSound(sound, attrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 800, 300, 800, 300, 800, 300, 1500)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        nm.createNotificationChannel(larm)
    }

    companion object {
        const val CHANNEL_LARM = "larm_v1"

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
