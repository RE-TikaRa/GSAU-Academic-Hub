package com.tika.acadhub.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.tika.acadhub.R
import com.tika.acadhub.core.JwxtCache
import com.tika.acadhub.databinding.ActivityGradesBinding
import com.tika.acadhub.jwxt.Grade
import com.tika.acadhub.jwxt.JwxtRepository
import kotlinx.coroutines.launch

/**
 * 成绩页：顶部总体统计卡，下面按学期分组列出成绩。
 * 进入即抓一次；抓取失败回退本地缓存并提示。
 */
class GradesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGradesBinding
    private val repo: JwxtRepository by lazy { repositoryOf(this) }
    private val cache: JwxtCache by lazy { JwxtCache.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGradesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.inflateMenu(R.menu.refresh)
        binding.toolbar.setOnMenuItemClickListener {
            if (it.itemId == R.id.action_refresh) { load(); true } else false
        }
        binding.list.layoutManager = LinearLayoutManager(this)
        load()
    }

    private fun load() {
        showLoading()
        lifecycleScope.launch {
            when (val r = repo.grades()) {
                is JwxtRepository.Result.Ok -> render(r.data, fromCache = false)
                is JwxtRepository.Result.LoggedOut -> showMessage(getString(R.string.state_logged_out))
                is JwxtRepository.Result.Error -> {
                    val cached = cache.loadGrades()
                    if (cached != null) render(cached.items, fromCache = true)
                    else showMessage(getString(R.string.state_error, r.message))
                }
            }
        }
    }

    private fun render(grades: List<Grade>, fromCache: Boolean) {
        binding.loading.visibility = View.GONE
        binding.cacheBanner.root.visibility = if (fromCache) View.VISIBLE else View.GONE
        if (grades.isEmpty()) {
            showMessage(getString(R.string.grades_empty))
            return
        }
        binding.message.visibility = View.GONE
        binding.list.visibility = View.VISIBLE
        binding.list.adapter = GradeAdapter(grades)
    }

    private fun showLoading() {
        binding.loading.visibility = View.VISIBLE
        binding.list.visibility = View.GONE
        binding.message.visibility = View.GONE
        binding.cacheBanner.root.visibility = View.GONE
    }

    private fun showMessage(text: String) {
        binding.loading.visibility = View.GONE
        binding.list.visibility = View.GONE
        binding.message.visibility = View.VISIBLE
        binding.message.text = text
    }
}
