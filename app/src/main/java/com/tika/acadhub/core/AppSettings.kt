package com.tika.acadhub.core

import android.content.Context
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * 本地设置：存学期开学日，用于课表推算当前第几周。
 * 教务课表只给课程与周次，不含"今天是第几周"，开学日由用户手动设。
 */
class AppSettings private constructor(ctx: Context) {

    private val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 读开学日毫秒（当天零点）。未设过返回 null。 */
    fun termStart(): Long? =
        if (prefs.contains(KEY_TERM_START)) prefs.getLong(KEY_TERM_START, 0) else null

    /** 存开学日，归一化到当天零点。 */
    fun setTermStart(millis: Long) {
        prefs.edit().putLong(KEY_TERM_START, atStartOfDay(millis)).apply()
    }

    /** 依已存开学日推算今天第几周。未设开学日返回 null。 */
    fun currentWeek(now: Long = System.currentTimeMillis()): Int? {
        val start = termStart() ?: return null
        return weekOf(start, now)
    }

    companion object {
        private const val PREFS = "jwxt_settings"
        private const val KEY_TERM_START = "term_start_date"

        /** 归一化到本地时区当天零点。 */
        fun atStartOfDay(millis: Long): Long = Calendar.getInstance().run {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            timeInMillis
        }

        /** 依开学日推算某天属于第几教学周（第一周=1）。day 在开学日前返回 null。 */
        fun weekOf(start: Long, day: Long): Int? {
            val s = atStartOfDay(start)
            val d = atStartOfDay(day)
            val diffDays = TimeUnit.MILLISECONDS.toDays(d - s)
            if (diffDays < 0) return null
            return (diffDays / 7 + 1).toInt()
        }

        @Volatile
        private var instance: AppSettings? = null

        fun get(context: Context): AppSettings =
            instance ?: synchronized(this) {
                instance ?: AppSettings(context.applicationContext).also { instance = it }
            }
    }
}
