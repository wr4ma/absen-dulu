package com.i3arc.absen.ui.webview

import android.net.Uri

sealed interface UrlNavigationDecision {
    /** Load directly inside the app's WebView. */
    data object AllowInWebView : UrlNavigationDecision

    /** Non-HTTP(S) or insecure scheme requiring explicit user confirmation or blocking. */
    data class BlockedOrExternalScheme(
        val url: String,
        val scheme: String,
        val reason: String
    ) : UrlNavigationDecision
}

object WebViewPolicy {

    /**
     * Evaluates whether a URL should stay inside the WebView or be blocked/handled explicitly.
     * - All valid https:// URLs (including MyRobin and Google Apps Script redirects) stay in WebView.
     * - Plain http:// is blocked to prevent insecure cleartext downgrade.
     * - Risky schemes (javascript:, file:, content:, intent:, tel:, mailto:, etc.) are never silently
     *   dispatched to external browsers; they return [UrlNavigationDecision.BlockedOrExternalScheme].
     */
    fun evaluateUrl(rawUrl: String?): UrlNavigationDecision {
        if (rawUrl.isNullOrBlank()) {
            return UrlNavigationDecision.BlockedOrExternalScheme(
                url = rawUrl.orEmpty(),
                scheme = "",
                reason = "URL kosong tidak valid."
            )
        }

        val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
        val scheme = uri?.scheme?.lowercase().orEmpty()

        return when (scheme) {
            "https" -> UrlNavigationDecision.AllowInWebView
            "http" -> UrlNavigationDecision.BlockedOrExternalScheme(
                url = rawUrl,
                scheme = scheme,
                reason = "Koneksi HTTP tidak terenkripsi diblokir demi keamanan."
            )
            else -> UrlNavigationDecision.BlockedOrExternalScheme(
                url = rawUrl,
                scheme = scheme.ifEmpty { "unknown" },
                reason = "Skema tautan '$scheme' tidak dibuka otomatis di luar aplikasi."
            )
        }
    }
}
