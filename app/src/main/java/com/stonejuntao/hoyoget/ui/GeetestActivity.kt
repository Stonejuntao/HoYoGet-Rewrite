package com.stonejuntao.hoyoget.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * 极验 v4 人机验证页（assets/gt4，来自原版 APK）：
 * 页面加载后调用 startGt4Verify(captchaId, riskType, sessionId)，
 * 成功后由 JS 桥 HoYoGet.onVerifySuccess(JSON.stringify(validate)) 回传。
 */
class GeetestActivity : ComponentActivity() {

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val captchaId = intent.getStringExtra(EXTRA_CAPTCHA_ID).orEmpty()
        val riskType = intent.getStringExtra(EXTRA_RISK_TYPE).orEmpty()
        val sessionId = intent.getStringExtra(EXTRA_SESSION_ID).orEmpty()
        setContent {
            GeetestScreen(captchaId, riskType, sessionId) { validate ->
                setResult(RESULT_OK, Intent().putExtra(EXTRA_VALIDATE, validate))
                finish()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun GeetestScreen(captchaId: String, riskType: String, sessionId: String, onSuccess: (String) -> Unit) {
        Scaffold(
            topBar = { TopAppBar(title = { Text("人机验证") }) }
        ) { padding ->
            AndroidView(
                modifier = Modifier.fillMaxSize().padding(padding),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = true
                        setBackgroundColor(0x00000000)
                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun onVerifySuccess(validateJson: String?) {
                                runOnUiThread {
                                    if (!validateJson.isNullOrBlank()) onSuccess(validateJson)
                                    else finish()
                                }
                            }

                            @JavascriptInterface
                            fun onVerifyError(msg: String?) {
                                runOnUiThread { finish() }
                            }

                            @JavascriptInterface
                            fun onVerifyClose() {
                                runOnUiThread { finish() }
                            }
                        }, "HoYoGet")
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val cid = jsEscape(captchaId)
                                val rt = jsEscape(riskType)
                                val sid = jsEscape(sessionId)
                                view?.evaluateJavascript(
                                    "startGt4Verify('$cid','$rt','$sid')",
                                    null
                                )
                            }
                        }
                        loadUrl("file:///android_asset/gt4/index.html")
                    }
                },
            )
        }
    }

    private fun jsEscape(s: String): String =
        s.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "").replace("\r", "")

    companion object {
        const val EXTRA_CAPTCHA_ID = "captcha_id"
        const val EXTRA_RISK_TYPE = "risk_type"
        const val EXTRA_SESSION_ID = "session_id"
        const val EXTRA_VALIDATE = "validate"

        const val REQ_GEETEST = 1001

        fun intent(context: Context, captchaId: String, riskType: String, sessionId: String): Intent =
            Intent(context, GeetestActivity::class.java)
                .putExtra(EXTRA_CAPTCHA_ID, captchaId)
                .putExtra(EXTRA_RISK_TYPE, riskType)
                .putExtra(EXTRA_SESSION_ID, sessionId)
    }
}