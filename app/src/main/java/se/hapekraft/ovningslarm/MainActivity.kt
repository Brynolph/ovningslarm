package se.hapekraft.ovningslarm

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : AppCompatActivity() {
    private lateinit var web: WebView

    companion object {
        /** Satt medan appen syns på skärmen. */
        @Volatile var visible: MainActivity? = null
    }

    fun openLarm(id: String) {
        if (::web.isInitialized) web.evaluateJavascript("window.ovnOpenLarm&&window.ovnOpenLarm(" + org.json.JSONObject.quote(id) + ")", null)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.settings.userAgentString = web.settings.userAgentString + " OvningslarmApp/1"
        web.setBackgroundColor(0xFF0F1316.toInt())
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                val host = req.url.host ?: return false
                if (Uri.parse(Config.BASE_URL).host == host) return false
                startActivity(Intent(Intent.ACTION_VIEW, req.url))
                return true
            }
        }
        web.addJavascriptInterface(Bridge(), "AndroidApp")
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (web.canGoBack()) web.goBack() else finish()
            }
        })
        fetchToken()
        web.loadUrl(urlFor(intent))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val id = intent.getStringExtra("larm")
        if (id != null) openLarm(id)
    }

    override fun onResume() {
        super.onResume()
        visible = this
        if (::web.isInitialized) web.evaluateJavascript("window.ovnResume&&window.ovnResume()", null)
    }

    override fun onPause() {
        if (visible === this) visible = null
        super.onPause()
    }

    private fun urlFor(i: Intent?): String {
        val id = i?.getStringExtra("larm")
        return Config.BASE_URL + "?app=android" + (if (id != null) "&larm=" + Uri.encode(id) else "")
    }

    private fun fetchToken() {
        try {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { t ->
                LarmService.saveToken(this, t)
            }
        } catch (e: Exception) { /* Firebase ej konfigurerat */ }
    }

    inner class Bridge {
        @JavascriptInterface
        fun getToken(): String =
            getSharedPreferences("ovn", Context.MODE_PRIVATE).getString("fcm", "") ?: ""

        @JavascriptInterface
        fun notifOk(): Boolean = NotificationManagerCompat.from(this@MainActivity).areNotificationsEnabled()

        @JavascriptInterface
        fun requestPermission() {
            runOnUiThread {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                } else if (!NotificationManagerCompat.from(this@MainActivity).areNotificationsEnabled()) {
                    openSettings()
                }
                fetchToken()
            }
        }

        @JavascriptInterface
        fun fullScreenOk(): Boolean =
            if (Build.VERSION.SDK_INT >= 34) getSystemService(NotificationManager::class.java).canUseFullScreenIntent() else true

        @JavascriptInterface
        fun openFullScreenSettings() {
            runOnUiThread {
                if (Build.VERSION.SDK_INT >= 34) {
                    startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
                }
            }
        }

        @JavascriptInterface
        fun openSettings() {
            runOnUiThread {
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            }
        }

        /** Stänger larmnotisen (och dess signal) när larmet kvitterats i appen. */
        @JavascriptInterface
        fun dismiss(id: String) {
            LarmService.dismiss(this@MainActivity, id)
        }
    }
}
