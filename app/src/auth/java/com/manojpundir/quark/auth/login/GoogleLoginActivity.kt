package com.manojpundir.quark.auth.login

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import com.manojpundir.quark.R
import com.manojpundir.quark.auth.account.CapturedLogin
import com.manojpundir.quark.auth.account.SignInOutcome
import com.manojpundir.quark.auth.account.YouTubeAccounts
import com.manojpundir.quark.auth.cookies.CookieJar
import com.manojpundir.quark.auth.ui.AccountWindow
import com.manojpundir.quark.auth.ui.edgeToEdgeLikeMain
import com.manojpundir.quark.data.local.AppFontPreferences
import com.manojpundir.quark.data.local.LocalDataManager
import com.manojpundir.quark.ui.startup.QuarkTheme
import com.manojpundir.quark.ui.startup.themeSettings
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Google's own sign-in page in a WebView. Once the account lands on YouTube, the session is read once, confirmed with
 * YouTube, stored encrypted, and wiped from the WebView.
 */
@AndroidEntryPoint
class GoogleLoginActivity : ComponentActivity() {
    @Inject lateinit var accounts: YouTubeAccounts

    @Inject lateinit var appFontPreferences: AppFontPreferences

    private var capturing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        edgeToEdgeLikeMain()
        val theme = LocalDataManager(applicationContext).themeSettings(appFontPreferences)
        setContent {
            val settings = theme.collectAsState(initial = null).value ?: return@setContent
            QuarkTheme(settings) {
                AccountWindow {
                    var accepted by rememberSaveable { mutableStateOf(false) }
                    if (accepted) {
                        AndroidView(
                            factory = { context -> loginWebView(context) },
                            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                        )
                    } else {
                        SignInRiskDialog(onContinue = { accepted = true }, onCancel = ::finish)
                    }
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun loginWebView(context: android.content.Context) =
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient =
                object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean = !LoginCapture.mayOpen(request.url.scheme, request.url.host)

                    override fun onPageFinished(
                        view: WebView,
                        url: String,
                    ) {
                        if (LoginCapture.isYouTubePage(Uri.parse(url).host)) capture(view)
                    }
                }
            loadUrl(LoginCapture.START_URL)
        }

    private fun capture(view: WebView) {
        if (capturing) return
        view.evaluateJavascript(LoginCapture.READ_IDENTITY_JS) { result ->
            val identity = LoginCapture.parseIdentity(result) ?: return@evaluateJavascript
            if (!identity.loggedIn || capturing) return@evaluateJavascript
            val cookies = CookieManager.getInstance().getCookie(LoginCapture.COOKIE_URL)?.let(CookieJar::parse)
            val visitorData = identity.visitorData
            if (cookies == null || visitorData == null) return@evaluateJavascript
            capturing = true
            lifecycleScope.launch {
                val outcome = accounts.signIn(CapturedLogin(cookies, identity.sessionIndex, visitorData, identity.dataSyncId))
                accounts.clearLoginWebView()
                if (outcome != SignInOutcome.SIGNED_IN) {
                    val message = if (outcome == SignInOutcome.REJECTED) R.string.auth_login_not_supported else R.string.auth_login_failed
                    Toast.makeText(this@GoogleLoginActivity, message, Toast.LENGTH_LONG).show()
                }
                finish()
            }
        }
    }
}
