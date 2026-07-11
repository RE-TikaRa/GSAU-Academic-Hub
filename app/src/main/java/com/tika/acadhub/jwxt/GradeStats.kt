package com.tika.acadhub.jwxt

/**
 * 一组成绩的统计结果：加权平均分、加权平均绩点、总学分、门数。
 *
 * 加权平均分只统计数字型成绩（"优/良/合格"等等级词不计入）；
 * 绩点用教务下发的原值，按学分加权，等级词课程若有绩点也一并参与。
 */
data class GradeStats(
    val avgScore: Double,       // 加权平均分（仅数字成绩）
    val avgGradePoint: Double,  // 加权平均绩点
    val totalCredit: Double,    // 总学分（全部课程）
    val scoredCredit: Double,   // 计入平均分的学分（仅数字成绩）
    val courseCount: Int,       // 门数
) {
    companion object {
        fun of(grades: List<Grade>): GradeStats {
            var scoreWeighted = 0.0
            var scoredCredit = 0.0
            var gpWeighted = 0.0
            var gpCredit = 0.0
            var totalCredit = 0.0
            for (g in grades) {
                totalCredit += g.credit
                g.numericScore?.let {
                    scoreWeighted += it * g.credit
                    scoredCredit += g.credit
                }
                g.gradePoint?.let {
                    gpWeighted += it * g.credit
                    gpCredit += g.credit
                }
            }
            return GradeStats(
                avgScore = if (scoredCredit > 0) scoreWeighted / scoredCredit else 0.0,
                avgGradePoint = if (gpCredit > 0) gpWeighted / gpCredit else 0.0,
                totalCredit = totalCredit,
                scoredCredit = scoredCredit,
                courseCount = grades.size,
            )
        }
    }
}

/** 一个学期的成绩分组。 */
data class TermGrades(val term: String, val grades: List<Grade>) {
    val stats: GradeStats = GradeStats.of(grades)
}

/** 按学期分组，学期倒序（最新在前）；每组内保持原顺序。 */
fun groupByTerm(grades: List<Grade>): List<TermGrades> {
    val byTerm = LinkedHashMap<String, MutableList<Grade>>()
    for (g in grades) byTerm.getOrPut(g.term) { mutableListOf() }.add(g)
    return byTerm.keys.sortedDescending().map { TermGrades(it, byTerm.getValue(it)) }
}
