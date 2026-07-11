package com.tika.acadhub.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.tika.acadhub.R
import com.tika.acadhub.core.JwxtCache
import com.tika.acadhub.databinding.ActivityExamsBinding
import com.tika.acadhub.jwxt.Exam
import com.tika.acadhub.jwxt.JwxtRepository
import kotlinx.coroutines.launch

/**
 * 考试安排页：列出本学期考试的课程、时间、考场、座位。
 * 学期取当前 [TERM]；抓取失败回退缓存并顶部提示。
 */
class ExamsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExamsBinding
    private val repo: JwxtRepository by lazy { repositoryOf(this) }
    private val cache: JwxtCache by lazy { JwxtCache.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityExamsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.applyTopInset()
        binding.list.applyBottomInset()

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
            when (val r = repo.exams(TERM)) {
                is JwxtRepository.Result.Ok -> render(r.data, fromCache = false)
                is JwxtRepository.Result.LoggedOut -> showError(getString(R.string.state_logged_out))
                is JwxtRepository.Result.Error -> {
                    val cached = cache.loadExams()
                    if (cached != null) render(cached.items, fromCache = true)
                    else showError(getString(R.string.state_error, r.message))
                }
            }
        }
    }

    private fun render(exams: List<Exam>, fromCache: Boolean) {
        binding.cacheBanner.root.visibility = if (fromCache) View.VISIBLE else View.GONE
        if (exams.isEmpty()) {
            binding.list.visibility = View.GONE
            binding.state.showEmpty(R.drawable.ic_exams, getString(R.string.exams_empty))
            return
        }
        binding.state.hide()
        binding.list.visibility = View.VISIBLE
        binding.list.adapter = ExamAdapter(exams)
    }

    private fun showLoading() {
        binding.list.visibility = View.GONE
        binding.cacheBanner.root.visibility = View.GONE
        binding.state.showLoading()
    }

    private fun showError(text: String) {
        binding.list.visibility = View.GONE
        binding.state.showError(text) { load() }
    }

    companion object {
        private const val TERM = "2025-2026-2"
    }
}
