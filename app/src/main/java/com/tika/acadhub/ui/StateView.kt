package com.tika.acadhub.ui

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.DrawableRes
import com.tika.acadhub.databinding.ViewStateBinding

/**
 * 列表页的加载/空/错误三态占位。加载转圈，空态显示图标与文案，
 * 错误态额外给一个重试按钮。有数据时整体隐藏。
 */
class StateView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    private val binding = ViewStateBinding.inflate(LayoutInflater.from(context), this)

    fun showLoading() {
        visibility = View.VISIBLE
        binding.progress.visibility = View.VISIBLE
        binding.content.visibility = View.GONE
    }

    fun showEmpty(@DrawableRes icon: Int, message: String) {
        bindContent(icon, message)
        binding.retry.visibility = View.GONE
    }

    fun showError(message: String, onRetry: () -> Unit) {
        bindContent(com.tika.acadhub.R.drawable.ic_error_state, message)
        binding.retry.visibility = View.VISIBLE
        binding.retry.setText(com.tika.acadhub.R.string.action_retry)
        binding.retry.setIconResource(com.tika.acadhub.R.drawable.ic_refresh)
        binding.retry.setOnClickListener { onRetry() }
    }

    /** 登录失效态：错误图标 + 「去登录」按钮，点击拉起登录页。 */
    fun showLoggedOut(message: String, onLogin: () -> Unit) {
        bindContent(com.tika.acadhub.R.drawable.ic_error_state, message)
        binding.retry.visibility = View.VISIBLE
        binding.retry.setText(com.tika.acadhub.R.string.action_login)
        binding.retry.setIconResource(com.tika.acadhub.R.drawable.ic_school)
        binding.retry.setOnClickListener { onLogin() }
    }

    fun hide() {
        visibility = View.GONE
    }

    private fun bindContent(@DrawableRes icon: Int, message: String) {
        visibility = View.VISIBLE
        binding.progress.visibility = View.GONE
        binding.content.visibility = View.VISIBLE
        binding.icon.setImageResource(icon)
        binding.message.text = message
    }
}
