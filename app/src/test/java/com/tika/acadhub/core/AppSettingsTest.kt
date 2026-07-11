package com.tika.acadhub.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

/**
 * weekOf 是课表推算当前周的纯函数，抽到 companion 便于脱离 Context 单测。
 */
class AppSettingsTest {

    private fun day(year: Int, month: Int, date: Int): Long = Calendar.getInstance().run {
        clear()
        set(year, month - 1, date)
        timeInMillis
    }

    @Test
    fun `开学日当天算第一周`() {
        val start = day(2025, 9, 1)
        assertEquals(1, AppSettings.weekOf(start, day(2025, 9, 1)))
        assertEquals(1, AppSettings.weekOf(start, day(2025, 9, 7)))
    }

    @Test
    fun `满七天进入第二周`() {
        val start = day(2025, 9, 1)
        assertEquals(2, AppSettings.weekOf(start, day(2025, 9, 8)))
        assertEquals(3, AppSettings.weekOf(start, day(2025, 9, 15)))
    }

    @Test
    fun `开学日之前返回 null`() {
        val start = day(2025, 9, 1)
        assertNull(AppSettings.weekOf(start, day(2025, 8, 31)))
    }
}
