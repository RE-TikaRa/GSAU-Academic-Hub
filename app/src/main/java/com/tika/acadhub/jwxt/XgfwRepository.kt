package com.tika.acadhub.jwxt

import com.tika.acadhub.core.Http
import com.tika.acadhub.core.JwxtCache
import com.tika.acadhub.core.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import java.io.IOException

/**
 * 学工系统（xgfw）数据仓库：带 xgfw 域 cookie 调金智今日校园接口，解析学业排名。
 * xgfw 是 https，会话独立于 jwgl；接口返回 JSON（UTF-8）。抓取失败时上层可回退到 JwxtCache。
 */
class XgfwRepository(
    private val session: Session,
    private val cache: JwxtCache,
) {
    private val client = Http.client

    sealed class Result<out T> {
        data class Ok<T>(val data: T) : Result<T>()
        /** cookie 失效，接口把请求打回了 CAS 登录页 */
        object LoggedOut : Result<Nothing>()
        data class Error(val message: String) : Result<Nothing>()
    }

    /** 学业排名。返回各学期专业/班级排名。抓到后写缓存。 */
    suspend fun rankings(): Result<List<Ranking>> = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("requestParamStr", "{}")
            .build()
        val req = Request.Builder()
            .url("$BASE/xsfw/sys/jbxxapp/modules/infoStudent/getStuAcademicRankings.do")
            .header("User-Agent", Http.UA)
            .header("Cookie", session.cookieHeaderFor(COOKIE_DOMAINS))
            .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", "$BASE/xsfw/sys/jbxxapp/*default/index.do")
            .post(body)
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                // xgfw 挂长亭 WAF，无有效票据时 WAF 层直接 403，此时按未登录处理。
                if (resp.code == 401 || resp.code == 403) return@withContext Result.LoggedOut
                if (!resp.isSuccessful) return@withContext Result.Error("HTTP ${resp.code}")
                val text = resp.body?.string().orEmpty()
                if (isLoginPage(text)) return@withContext Result.LoggedOut
                Result.Ok(XgfwParser.rankings(text).also(cache::saveRanking))
            }
        } catch (e: IOException) {
            Result.Error(e.message ?: "网络错误")
        }
    }

    /** cookie 失效时 xgfw 返回 CAS 登录页 HTML（非 JSON），用页面特征判定。 */
    private fun isLoginPage(text: String): Boolean =
        text.contains("authserver") ||
            text.contains("用户登录") ||
            text.contains("wengine")

    companion object {
        private const val BASE = Session.XGFW_BASE
        private val COOKIE_DOMAINS = listOf("xgfw.gsau.edu.cn")
    }
}
