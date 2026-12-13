package com.ambientclock.tv

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.window.OnBackInvokedDispatcher
import com.amazon.device.iap.PurchasingListener
import com.amazon.device.iap.PurchasingService
import com.amazon.device.iap.model.FulfillmentResult
import com.amazon.device.iap.model.ProductDataResponse
import com.amazon.device.iap.model.PurchaseResponse
import com.amazon.device.iap.model.PurchaseUpdatesResponse
import com.amazon.device.iap.model.Receipt
import com.amazon.device.iap.model.UserDataResponse
import org.json.JSONObject

class MainActivity : Activity() {

    companion object {
        // Must match the SKU of the Entitlement item you create in the Amazon Developer Console
        const val PREMIUM_SKU = "com.chingfo777.bigclock.premium"
        private const val PREFS = "bigclock"
        private const val KEY_PREMIUM = "premium"
    }

    private lateinit var web: WebView
    private var pageReady = false
    private var price = ""

    private val prefs by lazy { getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private var premium: Boolean
        get() = prefs.getBoolean(KEY_PREMIUM, false)
        set(v) { prefs.edit().putBoolean(KEY_PREMIUM, v).apply() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep the TV screen on while the app is open
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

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
                pushPremium()
                pushPrice()
            }
        }
        web.webChromeClient = WebChromeClient()
        web.isFocusable = true
        web.isFocusableInTouchMode = true

        setContentView(web)
        hideSystemBars()

        try {
            PurchasingService.registerListener(applicationContext, iapListener)
        } catch (e: Throwable) {
            // IAP not available (for example a sideloaded test build): the free version still works
        }

        // Back button on Android 13+ / Fire OS 14 and 16 (new back system)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT
            ) { handleBack() }
        }

        web.loadUrl("file:///android_asset/index.html")
        web.requestFocus()
    }

    // Back: closes the unlock box or the menu first; if nothing is open, exits the app
    private fun handleBack() {
        web.evaluateJavascript("window.appBack ? appBack() : false") { result ->
            if (result != "true") finish()
        }
    }

    /* ---------- Amazon In-App Purchasing ---------- */

    private val iapListener = object : PurchasingListener {
        override fun onUserDataResponse(response: UserDataResponse) {}

        override fun onProductDataResponse(response: ProductDataResponse) {
            if (response.requestStatus == ProductDataResponse.RequestStatus.SUCCESSFUL) {
                response.productData[PREMIUM_SKU]?.price?.let {
                    price = it
                    pushPrice()
                }
            }
        }

        override fun onPurchaseResponse(response: PurchaseResponse) {
            when (response.requestStatus) {
                PurchaseResponse.RequestStatus.SUCCESSFUL -> grant(response.receipt)
                PurchaseResponse.RequestStatus.ALREADY_PURCHASED -> {
                    premium = true
                    pushPremium()
                }
                else -> js("window.purchaseFailed && purchaseFailed()")
            }
        }

        override fun onPurchaseUpdatesResponse(response: PurchaseUpdatesResponse) {
            if (response.requestStatus == PurchaseUpdatesResponse.RequestStatus.SUCCESSFUL) {
                for (receipt in response.receipts) {
                    if (receipt.sku != PREMIUM_SKU) continue
                    if (receipt.isCanceled) {
                        premium = false
                        pushPremium()
                    } else {
                        grant(receipt)
                    }
                }
                if (response.hasMore()) safeIap { PurchasingService.getPurchaseUpdates(false) }
            }
        }
    }

    private fun grant(receipt: Receipt?) {
        premium = true
        pushPremium()
        if (receipt != null) {
            safeIap { PurchasingService.notifyFulfillment(receipt.receiptId, FulfillmentResult.FULFILLED) }
        }
    }

    private fun safeIap(block: () -> Unit) {
        try { block() } catch (e: Throwable) { }
    }

    private fun pushPremium() = js("window.setPremium && setPremium(${premium})")

    private fun pushPrice() {
        if (price.isNotEmpty()) js("window.setPrice && setPrice(${JSONObject.quote(price)})")
    }

    private fun js(code: String) {
        runOnUiThread { if (pageReady) web.evaluateJavascript(code, null) }
    }

    /** Called from the page as window.BigClockApp */
    inner class Bridge {
        @JavascriptInterface
        fun isPremium(): Boolean = premium

        @JavascriptInterface
        fun buy() {
            runOnUiThread {
                try {
                    PurchasingService.purchase(PREMIUM_SKU)
                } catch (e: Throwable) {
                    js("window.purchaseFailed && purchaseFailed()")
                }
            }
        }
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

    // Back button on older Fire TVs (Fire OS 5, 6, 7, 8)
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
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
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
        web.evaluateJavascript("window.appResume && appResume()", null)
        safeIap {
            PurchasingService.getUserData()
            PurchasingService.getPurchaseUpdates(false)
            PurchasingService.getProductData(setOf(PREMIUM_SKU))
        }
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
