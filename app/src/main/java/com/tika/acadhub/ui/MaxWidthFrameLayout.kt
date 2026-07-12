package com.tika.acadhub.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import com.tika.acadhub.R

/**
 * 大屏下把子 View 的宽度收到上限，自身仍占满父容器，
 * 子 View 借 layout_gravity 居中。上限取 [R.dimen.content_max_width]，为 0 表示不限制。
 */
class MaxWidthFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    private val maxWidth = resources.getDimensionPixelSize(R.dimen.content_max_width)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        if (maxWidth in 1 until width) {
            val childSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.getMode(widthMeasureSpec))
            super.onMeasure(childSpec, heightMeasureSpec)
            setMeasuredDimension(width, measuredHeight)
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }
}
