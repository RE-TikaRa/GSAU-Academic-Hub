package com.tika.acadhub.jwxt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 用真实抓取的学工排名 JSON（tool/capture/resp_ranking.json）验证解析。
 * 工作目录由 build.gradle.kts 的 testOptions 设为项目根。
 */
class XgfwParserTest {

    private fun load(name: String): String = File("tool/capture/$name").readText()

    @Test
    fun `排名解析：4 学期，字段对齐`() {
        val list = XgfwParser.rankings(load("resp_ranking.json"))
        assertEquals(4, list.size)

        val first = list.first()
        assertEquals("2024", first.year)
        assertEquals("2024-2025学年", first.yearDisplay)
        assertEquals("1", first.term)
        assertEquals("第一学期", first.termDisplay)
        assertEquals("大一上", first.gradeLabel)
        assertEquals(96, first.majorRank)
        assertEquals(108, first.majorTotal)
        assertEquals(49, first.classRank)
        assertEquals(53, first.classTotal)

        val last = list.last()
        assertEquals("大二下", last.gradeLabel)
        assertEquals(17, last.majorRank)
        assertEquals(9, last.classRank)
    }

    @Test
    fun `排名解析：非成功或无 data 返回空`() {
        assertTrue(XgfwParser.rankings("""{"returnCode":"#E001","description":"失败"}""").isEmpty())
    }
}
