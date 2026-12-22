package com.ambientclock.tv

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.window.OnBackInvokedDispatcher

class MainActivity : Activity() {

    private lateinit var web: WebView
    private var pageReady = false

    private val audio by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    private var focusRequest: AudioFocusRequest? = null
    private var hasFocus = false
    private var hdmiReceiver: BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep the TV screen on while the app is open
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Back button on Android 13+ / Fire OS 14 and 16 (new back system)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT
            ) { handleBack() }
        }

        buildWebView()
        hideSystemBars()
    }

    /** Creates the page. Called again if the page's process ever stops, so the app never closes. */
    private fun buildWebView() {
        pageReady = false
        web = WebView(this)
        web.setBackgroundColor(Color.BLACK)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true                 // remembers theme, style, volume
            mediaPlaybackRequiresUserGesture = false // sound starts without pressing Start
            allowFileAccess = true
        }
        web.addJavascriptInterface(Bridge(), "BigClockApp")
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                pageReady = true
            }

            // If the page's process stops (for example low memory), reload the page instead of crashing
            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                if (view == null || view !== web) return true
                (view.parent as? ViewGroup)?.removeView(view)
                view.destroy()
                if (!isFinishing) buildWebView()
                return true
            }
        }
        web.webChromeClient = WebChromeClient()
        web.isFocusable = true
        web.isFocusableInTouchMode = true

        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
        web.requestFocus()
    }

    /** Called from the page as window.BigClockApp. Version 3: every theme and style is free. */
    inner class Bridge {
        @JavascriptInterface
        fun isPremium(): Boolean = true

        @JavascriptInterface
        fun buy() {}
    }

    private fun js(code: String) {
        runOnUiThread { if (pageReady) web.evaluateJavascript(code, null) }
    }

    private fun pauseSound() = js("window.appPause && appPause()")
    private fun resumeSound() = js("window.appResume && appResume()")

    /* ---------- Audio focus: stop when another app plays sound ---------- */

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> { hasFocus = true; resumeSound() }
            AudioManager.AUDIOFOCUS_LOSS -> { hasFocus = false; pauseSound() }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> pauseSound()
        }
    }

    private fun requestFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= 26) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusListener)
                .build()
            focusRequest = req
            audio.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audio.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest?.let { audio.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audio.abandonAudioFocus(focusListener)
        }
        hasFocus = false
    }

    /* ---------- HDMI disconnected (TV off / input changed): pause sound ---------- */

    private fun registerHdmi() {
        if (hdmiReceiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (isInitialStickyBroadcast) return
                val state = intent?.getIntExtra(AudioManager.EXTRA_AUDIO_PLUG_STATE, 1) ?: 1
                if (state == 0) pauseSound()
            }
        }
        val filter = IntentFilter(AudioManager.ACTION_HDMI_AUDIO_PLUG)
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(r, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(r, filter)
            }
            hdmiReceiver = r
        } catch (e: Throwable) {
            // Not available on this device: nothing to do
        }
    }

    private fun unregisterHdmi() {
        hdmiReceiver?.let { try { unregisterReceiver(it) } catch (e: Throwable) {} }
        hdmiReceiver = null
    }

    /* ---------- TV behaviour ---------- */

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    // Back: closes the menu first; if nothing is open, exits the app
    private fun handleBack() {
        web.evaluateJavascript("window.appBack ? appBack() : false") { result ->
            if (result != "true") finish()
        }
    }

    private fun isMediaKey(code: Int) = when (code) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE,
        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_MEDIA_REWIND,
        KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_STOP -> true
        else -> false
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Media buttons are left to the system (Amazon rule 4.6: non-media apps must not use them)
        if (isMediaKey(event.keyCode)) return false
        // Back button on older Fire TVs (Fire OS 5, 6, 7, 8)
        if (Build.VERSION.SDK_INT < 33 && event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP) handleBack()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    // Amazon requires sound to stop when the user presses Home or leaves the app
    override fun onPause() {
        web.evaluateJavascript("window.appPause && appPause()", null)
        web.onPause()
        abandonFocus()
        unregisterHdmi()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
        registerHdmi()
        if (requestFocus()) {
            web.evaluateJavascript("window.appResume && appResume()", null)
        }
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
