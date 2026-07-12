package com.tika.acadhub.jwxt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 用真实抓取的教务页面（tool/capture/）验证 Jsoup 解析，覆盖三条关键路径 + 周次。
 * 工作目录由 build.gradle.kts 的 testOptions 设为项目根，路径与 Flutter 版一致。
 */
class JwxtParserTest {

    private fun load(name: String): String = File("tool/capture/$name").readText()

    @Test
    fun `成绩解析：2 门课，字段对齐`() {
        val grades = JwxtParser.grades(load("resp_cj.html"))
        assertEquals(2, grades.size)

        val eng = grades.first()
        assertEquals("英语IV", eng.courseName)
        assertEquals("080980", eng.courseId)
        assertEquals("60", eng.score)
        assertEquals(3.0, eng.credit, 0.001)
        assertEquals(1.5, eng.gradePoint!!, 0.001)
        assertEquals("公共必修课", eng.courseType)

        assertEquals("英语听力III", grades[1].courseName)
        assertEquals(86.0, grades[1].numericScore!!, 0.001)
        assertEquals(4.1, grades[1].gradePoint!!, 0.001)
    }

    @Test
    fun `成绩解析：抠出明细参数 xs0101id jx0404id`() {
        val eng = JwxtParser.grades(load("resp_cj.html")).first()
        assertEquals("20242102034", eng.studentId)
        assertEquals("202520262005416", eng.jx0404id)
        assertTrue(eng.hasDetail)
    }

    @Test
    fun `成绩明细：隐掉零占比分项，留期末平时与总分`() {
        val detail = JwxtParser.scoreDetail(load("resp_pscj.html"))
        assertEquals("60", detail.total)
        assertEquals(2, detail.components.size)

        val fin = detail.components[0]
        assertEquals("期末", fin.label)
        assertEquals("64", fin.score)
        assertEquals("40%", fin.ratio)

        val usual = detail.components[1]
        assertEquals("平时", usual.label)
        assertEquals("57", usual.score)
        assertEquals("60%", usual.ratio)
    }

    @Test
    fun `成绩明细：4 组无实验其他，组数自适应`() {
        val detail = JwxtParser.scoreDetail(load("resp_pscj_ll3.html"))
        assertEquals("86", detail.total)
        assertEquals(2, detail.components.size)
        assertEquals("期末", detail.components[0].label)
        assertEquals("82", detail.components[0].score)
        assertEquals("平时", detail.components[1].label)
        assertEquals("88", detail.components[1].score)
    }

    @Test
    fun `考试解析：8 场，时间考场对齐`() {
        val exams = JwxtParser.exams(load("resp_ks.html"))
        assertEquals(8, exams.size)

        val first = exams.first()
        assertEquals("毛泽东思想和中国特色社会主义理论体系概论", first.courseName)
        assertEquals("2026-07-06 09:00~11:00", first.time)
        assertEquals("教学2号楼316", first.location)

        assertEquals("工程材料", exams.last().courseName)
    }

    @Test
    fun `课表解析：格子含周几节次老师教室`() {
        val courses = JwxtParser.schedule(load("resp_kb.html"))
        assertTrue(courses.isNotEmpty())

        val eng = courses.first { it.name == "英语IV" }
        assertTrue(eng.teacher.contains("陈俐澜"))
        assertEquals("教学4号楼502", eng.room)
        assertTrue(eng.weekday in 1..7)
        assertTrue(eng.weeks.contains(1))
        assertTrue(eng.weeks.contains(16))
    }

    @Test
    fun `周次解析：全周连续段`() {
        // 借真实数据：工程材料 1-8(周) 应含 1..8 连续
        val courses = JwxtParser.schedule(load("resp_kb.html"))
        val mat = courses.first { it.name == "工程材料" }
        assertTrue(mat.weeks.containsAll((1..8).toList()))
    }
}
