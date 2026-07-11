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
        binding = ActivityExamsBinding.inflate(layoutInflater)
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
            when (val r = repo.exams(TERM)) {
                is JwxtRepository.Result.Ok -> render(r.data, fromCache = false)
                is JwxtRepository.Result.LoggedOut -> showMessage(getString(R.string.state_logged_out))
                is JwxtRepository.Result.Error -> {
                    val cached = cache.loadExams()
                    if (cached != null) render(cached.items, fromCache = true)
                    else showMessage(getString(R.string.state_error, r.message))
                }
            }
        }
    }

    private fun render(exams: List<Exam>, fromCache: Boolean) {
        binding.loading.visibility = View.GONE
        binding.cacheBanner.root.visibility = if (fromCache) View.VISIBLE else View.GONE
        if (exams.isEmpty()) {
            showMessage(getString(R.string.exams_empty))
            return
        }
        binding.message.visibility = View.GONE
        binding.list.visibility = View.VISIBLE
        binding.list.adapter = ExamAdapter(exams)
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

    companion object {
        private const val TERM = "2025-2026-2"
    }
}
