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
 * 教务数据仓库：带 cookie 调强智 /jsxsd/ 接口，解析成模型，成绩/考试写缓存。
 * 接口响应为 UTF-8 的 HTML。抓取失败时上层可回退到 JwxtCache。
 */
class JwxtRepository(
    private val session: Session,
    private val cache: JwxtCache,
) {
    private val client = Http.client

    sealed class Result<out T> {
        data class Ok<T>(val data: T) : Result<T>()
        /** cookie 失效，接口把请求打回了登录页 */
        object LoggedOut : Result<Nothing>()
        data class Error(val message: String) : Result<Nothing>()
    }

    /** 成绩查询。[term] 学期如 2025-2026-2；留空查全部。抓到后写缓存。 */
    suspend fun grades(term: String = ""): Result<List<Grade>> = withContext(Dispatchers.IO) {
        request(
            get("/jsxsd/kscj/cjcx_list?kksj=$term", "$BASE/jsxsd/kscj/cjcx_frm")
        ) { html ->
            JwxtParser.grades(html).also(cache::saveGrades)
        }
    }

    /** 成绩明细。[grade] 需带 jx0404id/studentId，从成绩列表页抠出。不写缓存。 */
    suspend fun scoreDetail(grade: Grade): Result<ScoreDetail> = withContext(Dispatchers.IO) {
        val path = "/jsxsd/kscj/pscj_list.do?xs0101id=${grade.studentId}" +
            "&jx0404id=${grade.jx0404id}&zcj=${grade.score}"
        request(get(path, "$BASE/jsxsd/kscj/cjcx_list")) { html ->
            JwxtParser.scoreDetail(html)
        }
    }

    /** 考试安排。[term] 学年学期如 2025-2026-2。抓到后写缓存。 */
    suspend fun exams(term: String): Result<List<Exam>> = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("xqlbmc", "")
            .add("xnxqid", term)
            .add("xqlb", "")
            .build()
        request(
            post("/jsxsd/xsks/xsksap_list", body, "$BASE/jsxsd/xsks/xsksap_query")
        ) { html ->
            JwxtParser.exams(html).also(cache::saveExams)
        }
    }

    /** 我的课表（当前学期）。 */
    suspend fun schedule(): Result<List<Course>> = withContext(Dispatchers.IO) {
        request(get("/jsxsd/xskb/xskb_list.do", null)) { html ->
            JwxtParser.schedule(html)
        }
    }

    private fun get(path: String, referer: String?): Request =
        baseRequest(referer).url("$BASE$path").get().build()

    private fun post(path: String, body: FormBody, referer: String): Request =
        baseRequest(referer).url("$BASE$path").post(body).build()

    private fun baseRequest(referer: String?): Request.Builder {
        val b = Request.Builder()
            .header("User-Agent", Http.UA)
            .header("Cookie", session.cookieHeaderFor(COOKIE_DOMAINS))
        if (referer != null) b.header("Referer", referer)
        return b
    }

    private fun <T> request(req: Request, parse: (String) -> T): Result<T> = try {
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return Result.Error("HTTP ${resp.code}")
            val html = resp.body?.string().orEmpty()
            if (isLoginPage(html)) Result.LoggedOut else Result.Ok(parse(html))
        }
    } catch (e: IOException) {
        Result.Error(e.message ?: "网络错误")
    }

    /** cookie 失效时教务返回登录页（HTTP 200），用页面特征判定。
     * 无 cookie 会先撞长亭 WAF 的人机检测中间页（/wengine-auth/），
     * 它顶格 location.href="/" 跳转，同样按未登录处理。 */
    private fun isLoginPage(html: String): Boolean =
        html.contains("authserver") ||
            html.contains("用户登录") ||
            html.contains("wengine")

    companion object {
        private const val BASE = Session.JWGL_BASE
        private val COOKIE_DOMAINS = listOf("jwgl.gsau.edu.cn")
    }
}
