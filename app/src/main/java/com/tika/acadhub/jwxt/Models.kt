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
    val jx0404id: String,      // 教学班 id，查成绩明细的关键参数；非数字成绩可能为空
    val studentId: String,     // 学号 xs0101id，查成绩明细用
) {
    /** 成绩是否为数字型（用于统计加权平均）。 */
    val numericScore: Double? get() = score.toDoubleOrNull()

    /** 有明细可查：教学班 id 非空。 */
    val hasDetail: Boolean get() = jx0404id.isNotEmpty()

    fun toJson(): JSONObject = JSONObject().apply {
        put("term", term)
        put("courseName", courseName)
        put("courseId", courseId)
        put("credit", credit)
        put("score", score)
        put("gradePoint", gradePoint ?: JSONObject.NULL)
        put("courseType", courseType)
        put("examType", examType)
        put("jx0404id", jx0404id)
        put("studentId", studentId)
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
            jx0404id = j.optString("jx0404id"),
            studentId = j.optString("studentId"),
        )
    }
}

/** 成绩明细的一个分项：期末/期中/平时/实验/其他。 */
data class ScoreComponent(
    val label: String,   // 分项名，如"期末"
    val score: String,   // 该项分数
    val ratio: String,   // 占比，如"40%"
)

/** 一门课的成绩明细：各分项 + 总成绩。 */
data class ScoreDetail(
    val components: List<ScoreComponent>,
    val total: String,
)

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

/** 一个学期的学业排名。来自学工系统 xgfw，与教务成绩不同源。 */
data class Ranking(
    val year: String,          // 学年，如 2024
    val yearDisplay: String,   // 学年展示，如 2024-2025学年
    val term: String,          // 学期，1/2
    val termDisplay: String,   // 学期展示，如 第一学期
    val gradeLabel: String,    // 成绩年级，如 大一上
    val majorRank: Int,        // 专业排名
    val majorTotal: Int,       // 专业总人数
    val classRank: Int,        // 班级排名
    val classTotal: Int,       // 班级人数
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("year", year)
        put("yearDisplay", yearDisplay)
        put("term", term)
        put("termDisplay", termDisplay)
        put("gradeLabel", gradeLabel)
        put("majorRank", majorRank)
        put("majorTotal", majorTotal)
        put("classRank", classRank)
        put("classTotal", classTotal)
    }

    companion object {
        fun fromJson(j: JSONObject): Ranking = Ranking(
            year = j.getString("year"),
            yearDisplay = j.getString("yearDisplay"),
            term = j.getString("term"),
            termDisplay = j.getString("termDisplay"),
            gradeLabel = j.getString("gradeLabel"),
            majorRank = j.getInt("majorRank"),
            majorTotal = j.getInt("majorTotal"),
            classRank = j.getInt("classRank"),
            classTotal = j.getInt("classTotal"),
        )
    }
}
