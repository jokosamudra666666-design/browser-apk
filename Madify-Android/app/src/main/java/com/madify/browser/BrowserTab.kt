package com.madify.browser

import android.webkit.WebView

data class BrowserTab(
    val id: Long,
    var title: String = "Beranda",
    var url: String = "",
    val isBara: Boolean = false,
    val baraExpireAtMs: Long = 0L,
    var isSleeping: Boolean = false,
    var webView: WebView? = null
) {
    fun remainingBaraMinutes(nowMs: Long = System.currentTimeMillis()): Int {
        if (!isBara) return 0
        val diff = baraExpireAtMs - nowMs
        return if (diff <= 0L) 0 else ((diff + 59_999L) / 60_000L).toInt()
    }
}
