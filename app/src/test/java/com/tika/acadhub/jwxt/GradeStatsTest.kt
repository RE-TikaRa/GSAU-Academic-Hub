package com.tika.acadhub.jwxt

import org.junit.Assert.assertEquals
import org.junit.Test

class GradeStatsTest {

    private fun g(term: String, name: String, credit: Double, score: String, gp: Double?) =
        Grade(
            term = term,
            courseName = name,
            courseId = "",
            credit = credit,
            score = score,
            gradePoint = gp,
            courseType = "必修",
            examType = "考试",
            jx0404id = "",
            studentId = "",
        )

    @Test
    fun `加权平均分只算数字成绩，等级词不计入`() {
        val list = listOf(
            g("2025-2026-2", "英语", 3.0, "90", 4.0),
            g("2025-2026-2", "金工实习", 2.0, "优", 5.0), // 等级词
        )
        val s = GradeStats.of(list)
        // 均分只用英语：90；金工实习不计入均分
        assertEquals(90.0, s.avgScore, 0.001)
        assertEquals(3.0, s.scoredCredit, 0.001)
        // 总学分含全部
        assertEquals(5.0, s.totalCredit, 0.001)
        assertEquals(2, s.courseCount)
    }

    @Test
    fun `加权平均绩点按学分加权，含等级词课的绩点`() {
        val list = listOf(
            g("2025-2026-2", "英语", 3.0, "90", 4.0),
            g("2025-2026-2", "金工实习", 2.0, "优", 5.0),
        )
        val s = GradeStats.of(list)
        // (4.0*3 + 5.0*2) / (3+2) = 22/5 = 4.4
        assertEquals(4.4, s.avgGradePoint, 0.001)
    }

    @Test
    fun `无绩点的课不参与绩点加权`() {
        val list = listOf(
            g("2025-2026-2", "英语", 3.0, "90", 4.0),
            g("2025-2026-2", "体育", 1.0, "85", null), // 无绩点
        )
        val s = GradeStats.of(list)
        // 绩点只用英语：4.0
        assertEquals(4.0, s.avgGradePoint, 0.001)
        // 均分含体育：(90*3+85*1)/4 = 88.75
        assertEquals(88.75, s.avgScore, 0.001)
    }

    @Test
    fun `按学期分组，学期倒序`() {
        val list = listOf(
            g("2024-2025-1", "A", 2.0, "80", 3.0),
            g("2025-2026-2", "B", 3.0, "90", 4.0),
            g("2024-2025-1", "C", 1.0, "70", 2.0),
        )
        val terms = groupByTerm(list)
        assertEquals(2, terms.size)
        assertEquals("2025-2026-2", terms.first().term) // 最新在前
        assertEquals("2024-2025-1", terms.last().term)
        assertEquals(2, terms.last().grades.size) // A、C
    }
}
