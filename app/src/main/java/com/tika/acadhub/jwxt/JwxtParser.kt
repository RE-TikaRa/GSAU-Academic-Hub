package com.tika.acadhub.jwxt

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/**
 * 把强智教务返回的 HTML 页面解析成模型。
 * 成绩/考试基于 table#dataList，课表基于 div.kbcontent 网格。
 */
object JwxtParser {

    /** 成绩列表：table#dataList，列序
     * 序号 开课学期 课程编号 课程名称 成绩 通选课类别 学分 总学时 绩点 考核方式 课程属性 课程性质
     * 成绩单元格的 <a href> 里带 xs0101id/jx0404id，供查成绩明细。 */
    fun grades(html: String): List<Grade> {
        val rows = Jsoup.parse(html).select("#dataList tr")
        val out = mutableListOf<Grade>()
        for (tr in rows) {
            val tds = tr.select("td")
            if (tds.size < 12) continue // 跳过表头行（只有 th）
            val href = tds[4].selectFirst("a")?.attr("href").orEmpty()
            out.add(
                Grade(
                    term = text(tds[1]),
                    courseId = text(tds[2]),
                    courseName = text(tds[3]),
                    score = text(tds[4]),
                    credit = text(tds[6]).toDoubleOrNull() ?: 0.0,
                    gradePoint = text(tds[8]).toDoubleOrNull(),
                    examType = text(tds[9]),
                    courseType = text(tds[11]),
                    jx0404id = param(href, "jx0404id"),
                    studentId = param(href, "xs0101id"),
                )
            )
        }
        return out
    }

    /** 成绩明细：table#dataList 数据行为 序号 + N 组(分数,比例) + 总成绩。
     * 分项组数随课程而变（英语类 4 组无"实验/其他"，其它可到 5 组），
     * 按 (列数-2)/2 定组数，标签依 [DETAIL_LABELS] 顺序取。占比 0% 的分项不计入。 */
    fun scoreDetail(html: String): ScoreDetail {
        val row = Jsoup.parse(html).select("#dataList tr")
            .map { it.select("td") }
            .firstOrNull { it.size >= 4 && it.size % 2 == 0 && text(it[0]) == "1" }
            ?: return ScoreDetail(emptyList(), "")
        val groups = (row.size - 2) / 2
        val components = mutableListOf<ScoreComponent>()
        for (i in 0 until minOf(groups, DETAIL_LABELS.size)) {
            val score = text(row[1 + i * 2])
            val ratio = text(row[2 + i * 2])
            if (ratio.removeSuffix("%").trim().toDoubleOrNull() == 0.0) continue
            components.add(ScoreComponent(DETAIL_LABELS[i], score, ratio))
        }
        return ScoreDetail(components, text(row[row.size - 1]))
    }

    /** 从 URL 或 javascript:openWindow('...') 里取查询参数值。 */
    private fun param(url: String, key: String): String =
        Regex("""$key=([^&'")]+)""").find(url)?.groupValues?.get(1).orEmpty()


    /** 考试安排：table#dataList，列序
     * 序号 考试场次 课程编号 课程名称 考试时间 考场 座位号 准考证号 操作
     * 教务的"考试场次"是全校排考批次（跳号），不取；页面按考试顺序自编号。 */
    fun exams(html: String): List<Exam> {
        val rows = Jsoup.parse(html).select("#dataList tr")
        val out = mutableListOf<Exam>()
        for (tr in rows) {
            val tds = tr.select("td")
            if (tds.size < 8) continue
            out.add(
                Exam(
                    courseName = text(tds[3]),
                    time = text(tds[4]),
                    location = text(tds[5]),
                    seat = text(tds[6]),
                )
            )
        }
        return out
    }

    /** 课表：5 大节 × 7 天网格。每格有简版 div.kbcontent1 和含老师的完整版
     * div.kbcontent（默认隐藏），取完整版。div id 形如 `HASH-周几-序号`，
     * 周几取 1-7；大节按所在行序定位。 */
    fun schedule(html: String): List<Course> {
        val out = mutableListOf<Course>()
        var section = 0 // 已遇到的大节计数（第一大节=1）
        for (tr in Jsoup.parse(html).select("tr")) {
            val cells = tr.select("div.kbcontent")
            if (cells.isEmpty()) continue // 表头/集中实践备注行没有课程格
            section++
            val start = section * 2 - 1
            val end = section * 2
            for (div in cells) {
                parseCell(div, start, end)?.let(out::add)
            }
        }
        return out
    }

    private fun parseCell(div: Element, start: Int, end: Int): Course? {
        val parts = div.id().split("-") // HASH-周几-序号
        if (parts.size < 2) return null
        val weekday = parts[parts.size - 2].toIntOrNull() ?: 0
        if (weekday < 1 || weekday > 7) return null

        // 课程名是首个文本节点；老师/周次/教室在带 title 的 font 里
        val name = firstText(div)
        if (name.isEmpty()) return null
        var teacher = ""
        var room = ""
        var weekStr = ""
        for (font in div.select("font")) {
            val title = font.attr("title")
            val value = font.text().trim()
            when {
                title.contains("老师") || title.contains("教师") -> teacher = value
                title.contains("教室") -> room = value
                title.contains("周次") -> weekStr = value
            }
        }
        return Course(
            name = name,
            teacher = teacher,
            room = room,
            weekday = weekday,
            startSection = start,
            endSection = end,
            weeks = parseWeeks(weekStr),
        )
    }

    /** 周次字符串：`1-16(周)`=全周，`1-12(双周)/(双)`=偶，
     * `1-8(单周)/(单)`=奇；逗号分隔多段。 */
    private fun parseWeeks(s: String): Set<Int> {
        val weeks = sortedSetOf<Int>()
        for (seg in s.split(",")) {
            val range = RANGE_RE.find(seg)
            if (range == null) {
                SINGLE_RE.find(seg)?.let { weeks.add(it.groupValues[1].toInt()) }
                continue
            }
            val a = range.groupValues[1].toInt()
            val b = range.groupValues[2].toInt()
            val odd = seg.contains("单")
            val even = seg.contains("双")
            for (w in a..b) {
                if (odd && w % 2 == 0) continue
                if (even && w % 2 != 0) continue
                weeks.add(w)
            }
        }
        return weeks
    }

    /** div 里第一个 <br/> 之前的文本，即课程名。 */
    private fun firstText(div: Element): String {
        for (node in div.childNodes()) {
            if (node is org.jsoup.nodes.TextNode) {
                val t = node.text().trim()
                if (t.isNotEmpty()) return t
            }
            if (node is Element && node.tagName() == "br") break
        }
        return ""
    }

    private fun text(e: Element): String = e.text().trim()

    private val RANGE_RE = Regex("""(\d+)-(\d+)""")
    private val SINGLE_RE = Regex("""(\d+)""")

    private val DETAIL_LABELS = listOf("期末", "期中", "平时", "实验", "其他")
}
