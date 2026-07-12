package com.tika.acadhub.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.google.android.material.R as MaterialR
import com.google.android.material.color.MaterialColors
import com.tika.acadhub.jwxt.Course
import kotlin.math.max

/**
 * 课表周视图网格：左侧节次栏 + 顶部星期栏 + 课程块。
 * 10 节（5 大节×2）、周一到周日 7 列。课程按起止节次跨行摆放，同名课取同一主题色。
 * 点击课程块回调 [onCourseClick]。
 */
class ScheduleGridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var onCourseClick: ((Course) -> Unit)? = null

    init {
        isClickable = true
    }

    private var courses: List<Course> = emptyList()
    private val hitRects = mutableListOf<Pair<RectF, Course>>()

    private val density = resources.displayMetrics.density
    private val timeColW = 26f * density
    private val headerH = 34f * density
    private val rowH = 58f * density

    private fun themeColor(attr: Int) = MaterialColors.getColor(this, attr)

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themeColor(MaterialR.attr.colorOutlineVariant)
        strokeWidth = 1f * density
    }
    private val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themeColor(MaterialR.attr.colorSurfaceVariant)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themeColor(MaterialR.attr.colorOnSurfaceVariant)
        textAlign = Paint.Align.CENTER
        textSize = 11f * density
    }
    private val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themeColor(MaterialR.attr.colorOnSurface)
        textAlign = Paint.Align.CENTER
        textSize = 13f * density
        isFakeBoldText = true
    }
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f * density
    }
    private val cellRoomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10f * density
    }

    /** 课程块配色：M3 三组 container 角色轮转，底色 + 文字均随主题/动态色。 */
    private val palette = listOf(
        MaterialR.attr.colorPrimaryContainer to MaterialR.attr.colorOnPrimaryContainer,
        MaterialR.attr.colorSecondaryContainer to MaterialR.attr.colorOnSecondaryContainer,
        MaterialR.attr.colorTertiaryContainer to MaterialR.attr.colorOnTertiaryContainer,
    ).map { (bg, on) -> themeColor(bg) to themeColor(on) }

    fun submit(list: List<Course>) {
        courses = list
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (headerH + rowH * SECTIONS).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        hitRects.clear()
        val dayW = (width - timeColW) / 7f

        canvas.drawRect(0f, 0f, width.toFloat(), headerH, headerBgPaint)
        val headerY = headerH / 2 - (headerPaint.descent() + headerPaint.ascent()) / 2
        for (d in 0 until 7) {
            val cx = timeColW + dayW * (d + 0.5f)
            canvas.drawText("周${WEEKDAYS[d]}", cx, headerY, headerPaint)
        }

        for (s in 0 until SECTIONS) {
            val top = headerH + rowH * s
            canvas.drawLine(0f, top, width.toFloat(), top, gridPaint)
            val cy = top + rowH / 2 - (labelPaint.descent() + labelPaint.ascent()) / 2
            canvas.drawText("${s + 1}", timeColW / 2, cy, labelPaint)
        }
        for (d in 0..7) {
            val x = timeColW + dayW * d
            canvas.drawLine(x, headerH, x, height.toFloat(), gridPaint)
        }

        for (c in courses) {
            val left = timeColW + dayW * (c.weekday - 1) + 1f * density
            val right = timeColW + dayW * c.weekday - 1f * density
            val top = headerH + rowH * (c.startSection - 1) + 1f * density
            val span = max(1, c.endSection - c.startSection + 1)
            val bottom = headerH + rowH * (c.startSection - 1 + span) - 1f * density
            val rect = RectF(left, top, right, bottom)
            val (bg, onBg) = colorOf(c.name)
            cellPaint.color = bg
            cellTextPaint.color = onBg
            cellRoomPaint.color = MaterialColors.compositeARGBWithAlpha(onBg, 178)
            canvas.drawRoundRect(rect, 6f * density, 6f * density, cellPaint)
            drawCourseText(canvas, c, rect)
            hitRects.add(rect to c)
        }
    }

    private fun drawCourseText(canvas: Canvas, c: Course, rect: RectF) {
        val pad = 4f * density
        val maxW = rect.width() - pad * 2
        var y = rect.top + pad - cellTextPaint.ascent()
        for (line in wrap(c.name, cellTextPaint, maxW)) {
            if (y > rect.bottom - pad) break
            canvas.drawText(line, rect.left + pad, y, cellTextPaint)
            y += cellTextPaint.descent() - cellTextPaint.ascent()
        }
        if (c.room.isNotEmpty() && y <= rect.bottom - pad) {
            y += 2f * density
            for (line in wrap(c.room, cellRoomPaint, maxW)) {
                if (y > rect.bottom - pad) break
                canvas.drawText(line, rect.left + pad, y, cellRoomPaint)
                y += cellRoomPaint.descent() - cellRoomPaint.ascent()
            }
        }
    }

    /** 按可用宽度逐字断行。 */
    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        val sb = StringBuilder()
        for (ch in text) {
            if (paint.measureText(sb.toString() + ch) > maxWidth && sb.isNotEmpty()) {
                lines.add(sb.toString())
                sb.setLength(0)
            }
            sb.append(ch)
        }
        if (sb.isNotEmpty()) lines.add(sb.toString())
        return lines
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val x = event.x
            val y = event.y
            for ((rect, course) in hitRects) {
                if (rect.contains(x, y)) {
                    onCourseClick?.invoke(course)
                    performClick()
                    return true
                }
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    /** 同名课固定同色：按课名哈希从 container 色板取底色 + 文字色。 */
    private fun colorOf(name: String): Pair<Int, Int> {
        var hash = 0
        for (r in name) hash = (hash * 31 + r.code) and 0x7fffffff
        return palette[hash % palette.size]
    }

    companion object {
        private const val SECTIONS = 10
        private val WEEKDAYS = arrayOf("一", "二", "三", "四", "五", "六", "日")
    }
}
