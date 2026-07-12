package com.tika.acadhub.core

import android.content.Context
import com.tika.acadhub.jwxt.Exam
import com.tika.acadhub.jwxt.Grade
import com.tika.acadhub.jwxt.Ranking
import org.json.JSONArray
import org.json.JSONObject

/**
 * 教务数据本地缓存。成绩/考试不敏感，用 SharedPreferences 存 JSON。
 * 每条缓存带抓取时间戳，断网时读旧值、打开秒显。
 */
class JwxtCache private constructor(ctx: Context) {

    private val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun saveGrades(list: List<Grade>) = save(KEY_GRADES, list.map { it.toJson() })

    fun saveExams(list: List<Exam>) = save(KEY_EXAMS, list.map { it.toJson() })

    fun saveRanking(list: List<Ranking>) = save(KEY_RANKING, list.map { it.toJson() })

    /** 读成绩缓存。无缓存返回 null。 */
    fun loadGrades(): Cached<Grade>? = load(KEY_GRADES) { Grade.fromJson(it) }

    /** 读考试缓存。无缓存返回 null。 */
    fun loadExams(): Cached<Exam>? = load(KEY_EXAMS) { Exam.fromJson(it) }

    /** 读排名缓存。无缓存返回 null。 */
    fun loadRanking(): Cached<Ranking>? = load(KEY_RANKING) { Ranking.fromJson(it) }

    fun clear() {
        prefs.edit().remove(KEY_GRADES).remove(KEY_EXAMS).remove(KEY_RANKING).apply()
    }

    private fun save(key: String, items: List<JSONObject>) {
        val arr = JSONArray()
        items.forEach(arr::put)
        val payload = JSONObject().apply {
            put("ts", System.currentTimeMillis())
            put("items", arr)
        }
        prefs.edit().putString(key, payload.toString()).apply()
    }

    private fun <T> load(key: String, of: (JSONObject) -> T): Cached<T>? {
        val raw = prefs.getString(key, null) ?: return null
        val map = JSONObject(raw)
        val arr = map.getJSONArray("items")
        val items = (0 until arr.length()).map { of(arr.getJSONObject(it)) }
        return Cached(items, map.getLong("ts"))
    }

    companion object {
        private const val PREFS = "jwxt_cache"
        private const val KEY_GRADES = "cache_grades"
        private const val KEY_EXAMS = "cache_exams"
        private const val KEY_RANKING = "cache_ranking"

        @Volatile
        private var instance: JwxtCache? = null

        fun get(context: Context): JwxtCache =
            instance ?: synchronized(this) {
                instance ?: JwxtCache(context.applicationContext).also { instance = it }
            }
    }
}

/** 缓存读回结果：数据项 + 抓取时间戳（毫秒）。 */
data class Cached<T>(val items: List<T>, val fetchedAt: Long)
