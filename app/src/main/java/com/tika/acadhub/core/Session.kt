package com.tika.acadhub.core

import android.content.Context
import org.json.JSONObject

/**
 * 教务登录会话：按域名持有 cookie，SharedPreferences 持久化。
 *
 * 登录走 WebView（扫码/短信），成功后从 WebView 抽出 cookie 交给这里。
 * 之后原生 HTTP 请求带上这些 cookie 直接调教务接口。
 * 成绩/课表 cookie 非高敏，与甘农卡一致用 SharedPreferences。
 */
class Session private constructor(ctx: Context) {

    private val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 域名 -> (cookie 名 -> cookie 值) */
    private val cookies = mutableMapOf<String, MutableMap<String, String>>()

    init {
        restore()
    }

    val isLoggedIn: Boolean get() = cookies.isNotEmpty()

    /** 用 WebView 抽出的 cookie 覆盖某个域并持久化。 */
    fun saveCookies(domain: String, jar: Map<String, String>) {
        if (jar.isEmpty()) return
        cookies[domain] = jar.toMutableMap()
        persist()
    }

    /**
     * 拼请求头用的 Cookie 字符串，合并多个域。
     * 教务请求要同时带 jwgl 会话 cookie 和 web 域 WAF 票据，少一个都被当未登录。
     */
    fun cookieHeaderFor(domains: List<String>): String {
        val merged = linkedMapOf<String, String>()
        for (d in domains) cookies[d]?.let(merged::putAll)
        return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    fun clear() {
        cookies.clear()
        prefs.edit().remove(KEY_COOKIES).apply()
    }

    private fun restore() {
        val raw = prefs.getString(KEY_COOKIES, null) ?: return
        val root = JSONObject(raw)
        cookies.clear()
        for (domain in root.keys()) {
            val jar = root.getJSONObject(domain)
            val map = mutableMapOf<String, String>()
            for (name in jar.keys()) map[name] = jar.getString(name)
            cookies[domain] = map
        }
    }

    private fun persist() {
        val root = JSONObject()
        for ((domain, jar) in cookies) root.put(domain, JSONObject(jar as Map<*, *>))
        prefs.edit().putString(KEY_COOKIES, root.toString()).apply()
    }

    companion object {
        private const val PREFS = "jwxt_session"
        private const val KEY_COOKIES = "cookies"

        const val JWGL_BASE = "http://jwgl.gsau.edu.cn"
        const val XGFW_BASE = "https://xgfw.gsau.edu.cn"

        @Volatile
        private var instance: Session? = null

        fun get(context: Context): Session =
            instance ?: synchronized(this) {
                instance ?: Session(context.applicationContext).also { instance = it }
            }
    }
}
