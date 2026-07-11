package com.tika.acadhub.jwxt

import org.json.JSONArray
import org.json.JSONObject

/** 一门课程的成绩记录。 */
data class Grade(
    val term: String,          // 学年学期，如 2024-2025-1
    val courseName: String,
    val courseId: String,
    val credit: Double,        // 学分
    val score: String,         // 成绩，可能是数字也可能是"优/良/合格"
    val gradePoint: Double?,   // 绩点
    val courseType: String,    // 课程性质（必修/选修等）
    val examType: String,      // 考核方式（考试/考查等）
) {
    /** 成绩是否为数字型（用于统计加权平均）。 */
    val numericScore: Double? get() = score.toDoubleOrNull()

    fun toJson(): JSONObject = JSONObject().apply {
        put("term", term)
        put("courseName", courseName)
        put("courseId", courseId)
        put("credit", credit)
        put("score", score)
        put("gradePoint", gradePoint ?: JSONObject.NULL)
        put("courseType", courseType)
        put("examType", examType)
    }

    companion object {
        fun fromJson(j: JSONObject): Grade = Grade(
            term = j.getString("term"),
            courseName = j.getString("courseName"),
            courseId = j.getString("courseId"),
            credit = j.getDouble("credit"),
            score = j.getString("score"),
            gradePoint = if (j.isNull("gradePoint")) null else j.getDouble("gradePoint"),
            courseType = j.getString("courseType"),
            examType = j.getString("examType"),
        )
    }
}

/** 课表中的一节课。 */
data class Course(
    val name: String,
    val teacher: String,
    val room: String,
    val weekday: Int,        // 1-7，周一到周日
    val startSection: Int,   // 起始节次
    val endSection: Int,     // 结束节次
    val weeks: Set<Int>,     // 上课周次集合
) {
    fun inWeek(week: Int): Boolean = weeks.contains(week)
}

/** 一场考试的安排。 */
data class Exam(
    val courseName: String,
    val time: String,       // 考试时间
    val location: String,   // 考场
    val seat: String,       // 座位号
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("courseName", courseName)
        put("time", time)
        put("location", location)
        put("seat", seat)
    }

    companion object {
        fun fromJson(j: JSONObject): Exam = Exam(
            courseName = j.getString("courseName"),
            time = j.getString("time"),
            location = j.getString("location"),
            seat = j.getString("seat"),
        )
    }
}
