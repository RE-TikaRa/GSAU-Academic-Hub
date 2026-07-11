package com.tika.acadhub.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.tika.acadhub.core.Http
import com.tika.acadhub.core.Session
import com.tika.acadhub.databinding.ActivityLoginBinding

/**
 * WebView 登录页。学校只开放扫码/短信，把认证页交给用户操作。
 *
 * CAS 链路会多次进出 jwgl（ticket 交换、WAF 人机挑战），只有落到
 * /jsxsd/framework/ 主页框架时才算登录成功，此时抽 cookie。
 * 教务会话 JSESSIONID 种在 /jsxsd/ 路径，和根路径同名不同值；Android
 * CookieManager.getCookie(url) 按路径返回，对 xsMain.jsp 取正好拿到 /jsxsd/ 的。
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var session: Session
    private var finishing = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        session = Session.get(this)

        binding.root.applyTopInset()
        binding.root.applyBottomInset()

        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(binding.webView, true)

        with(binding.webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            userAgentString = Http.UA
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                binding.progress.visibility = View.GONE
                if (reachedMainPage(url)) captureAndFinish()
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                binding.progress.visibility = View.VISIBLE
                if (reachedMainPage(url)) captureAndFinish()
            }
        }

        // 从教务入口发起，触发带 service 的 CAS 重定向链，登录后自动跳回教务过 WAF。
        binding.webView.loadUrl(Session.JWGL_BASE)
    }

    /** 是否已落到教务主页框架。ticket/WAF 中间页会经过 jwgl 但 path 不是 framework。 */
    private fun reachedMainPage(url: String?): Boolean {
        url ?: return false
        return url.contains("jwgl.gsau.edu.cn") && url.contains("/jsxsd/framework/")
    }

    private fun captureAndFinish() {
        if (finishing) return
        val cm = CookieManager.getInstance()
        val jwglJar = parseCookie(cm.getCookie("$JWGL/jsxsd/framework/xsMain.jsp"))
        if (jwglJar.isEmpty()) return
        finishing = true

        session.saveCookies("jwgl.gsau.edu.cn", jwglJar)
        cm.flush()
        setResult(RESULT_OK)
        finish()
    }

    /**
     * "a=1; b=2" 拆成 map。cookie 值里可能含 =，只按首个 = 分割。
     * 教务 JSESSIONID 在 / 和 /jsxsd/ 两个 path 下同名不同值，会话是 /jsxsd/ 那个。
     * getCookie 按 RFC 6265 长 path 在前排序，同名保留首个即取到 /jsxsd/ 的。
     */
    private fun parseCookie(raw: String?): Map<String, String> {
        raw ?: return emptyMap()
        val jar = linkedMapOf<String, String>()
        for (pair in raw.split(";")) {
            val i = pair.indexOf("=")
            if (i <= 0) continue
            val name = pair.substring(0, i).trim()
            if (jar.containsKey(name)) continue
            jar[name] = pair.substring(i + 1).trim()
        }
        return jar
    }

    override fun onDestroy() {
        binding.webView.destroy()
        super.onDestroy()
    }

    companion object {
        private const val JWGL = Session.JWGL_BASE
    }
}
