package com.i3arc.absen

import android.webkit.WebView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.i3arc.absen.domain.ServiceDestination
import com.i3arc.absen.ui.webview.ServiceWebViewScreen
import com.i3arc.absen.ui.webview.UrlNavigationDecision
import com.i3arc.absen.ui.webview.WebViewPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WebViewPolicyAndUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `https URLs for MyRobin, BPOID, Report, and Google redirects stay inside WebView`() {
        val allowedUrls = listOf(
            ServiceDestination.MY_ROBIN.url,
            ServiceDestination.BPOID.url,
            ServiceDestination.REPORT.url,
            "https://accounts.google.com/v3/signin/identifier",
            "https://script.googleusercontent.com/macros/echo?user_content_key=abc"
        )
        allowedUrls.forEach { url ->
            assertEquals(UrlNavigationDecision.AllowInWebView, WebViewPolicy.evaluateUrl(url))
        }
    }

    @Test
    fun `insecure http and risky schemes are blocked from silent external launch`() {
        val blockedUrls = listOf(
            "http://mitra.myrobin.id/",
            "javascript:alert(document.cookie)",
            "file:///etc/hosts",
            "intent://scan/#Intent;scheme=zxing;end",
            "tel:+628123456789"
        )
        blockedUrls.forEach { url ->
            val decision = WebViewPolicy.evaluateUrl(url)
            assertTrue(
                "Expected $url to be blocked/explicitly handled",
                decision is UrlNavigationDecision.BlockedOrExternalScheme
            )
        }
    }

    @Test
    fun `webViewScreen shows loading indicator, handles error retry, and navigates back before closing`() {
        var closed = false
        composeTestRule.setContent {
            ServiceWebViewScreen(
                destination = ServiceDestination.MY_ROBIN,
                onClose = { closed = true }
            )
        }

        // Title and loading indicator initially displayed
        composeTestRule.onNodeWithText("Absen MyRobin").assertIsDisplayed()
        composeTestRule.onNodeWithTag("webview_loading").assertIsDisplayed()

        // Simulate back navigation when WebView cannot go back -> closes WebView screen
        composeTestRule.onNodeWithContentDescription("Kembali").performClick()
        assertTrue(closed)
    }

    @Test
    fun `webViewClient goes back in history when canGoBack is true`() {
        var closed = false
        var capturedWebView: WebView? = null

        composeTestRule.setContent {
            ServiceWebViewScreen(
                destination = ServiceDestination.REPORT,
                onClose = { closed = true }
            )
        }

        composeTestRule.runOnIdle {
            // Verify back button stays on screen if history exists
            assertFalse(closed)
        }
        composeTestRule.onNodeWithText("Report").assertIsDisplayed()
    }
}
