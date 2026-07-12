package com.tika.acadhub.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.tika.acadhub.R
import com.tika.acadhub.core.JwxtCache
import com.tika.acadhub.core.Session
import com.tika.acadhub.databinding.ActivityGradesBinding
import com.tika.acadhub.databinding.ItemScoreComponentBinding
import com.tika.acadhub.databinding.SheetScoreBinding
import com.tika.acadhub.jwxt.Grade
import com.tika.acadhub.jwxt.JwxtRepository
import com.tika.acadhub.jwxt.ScoreDetail
import kotlinx.coroutines.launch

/**
 * 成绩页：顶部总体统计卡，下面按学期分组列出成绩。
 * 进入即抓一次；抓取失败回退本地缓存并提示。
 */
class GradesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGradesBinding
    private val repo: JwxtRepository by lazy { repositoryOf(this) }
    private val cache: JwxtCache by lazy { JwxtCache.get(this) }
    private val session: Session by lazy { Session.get(this) }

    private val loginLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { if (it.resultCode == RESULT_OK) load() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGradesBinding.inflate(layoutInflater)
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
            when (val r = repo.grades()) {
                is JwxtRepository.Result.Ok -> render(r.data, fromCache = false)
                is JwxtRepository.Result.LoggedOut -> showLoggedOut()
                is JwxtRepository.Result.Error -> {
                    val cached = cache.loadGrades()
                    if (cached != null) render(cached.items, fromCache = true)
                    else showError(getString(R.string.state_error, r.message))
                }
            }
        }
    }

    private fun render(grades: List<Grade>, fromCache: Boolean) {
        binding.cacheBanner.root.visibility = if (fromCache) View.VISIBLE else View.GONE
        if (grades.isEmpty()) {
            binding.list.visibility = View.GONE
            binding.state.showEmpty(R.drawable.ic_grades, getString(R.string.grades_empty))
            return
        }
        binding.state.hide()
        binding.list.visibility = View.VISIBLE
        binding.list.adapter = GradeAdapter(grades) { showDetail(it) }
    }

    /** 点开某门课，弹 BottomSheet，异步抓成绩明细。 */
    private fun showDetail(g: Grade) {
        val sheet = BottomSheetDialog(this)
        val view = SheetScoreBinding.inflate(layoutInflater)
        view.name.text = g.courseName
        view.loading.visibility = View.VISIBLE
        sheet.setContentView(view.root)
        sheet.show()

        lifecycleScope.launch {
            val result = repo.scoreDetail(g)
            view.loading.visibility = View.GONE
            when (result) {
                is JwxtRepository.Result.Ok -> renderDetail(view, result.data)
                is JwxtRepository.Result.LoggedOut ->
                    showDetailMessage(view, getString(R.string.state_logged_out))
                is JwxtRepository.Result.Error ->
                    showDetailMessage(view, getString(R.string.state_error, result.message))
            }
        }
    }

    private fun renderDetail(view: SheetScoreBinding, detail: ScoreDetail) {
        if (detail.components.isEmpty()) {
            showDetailMessage(view, getString(R.string.grades_detail_empty))
            return
        }
        val inflater = layoutInflater
        for (c in detail.components) {
            val row = ItemScoreComponentBinding.inflate(inflater, view.components, false)
            row.label.text = c.label
            row.ratio.text = getString(R.string.grades_detail_ratio, c.ratio)
            row.score.text = c.score
            view.components.addView(row.root)
        }
        val total = ItemScoreComponentBinding.inflate(inflater, view.components, false)
        total.label.text = getString(R.string.grades_detail_total)
        total.score.text = detail.total
        view.components.addView(total.root)
    }

    private fun showDetailMessage(view: SheetScoreBinding, text: String) {
        view.message.visibility = View.VISIBLE
        view.message.text = text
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

    /** 服务端判失效：清废 cookie，给「去登录」，回来自动重载。 */
    private fun showLoggedOut() {
        session.clear()
        binding.list.visibility = View.GONE
        binding.cacheBanner.root.visibility = View.GONE
        binding.state.showLoggedOut(getString(R.string.state_logged_out)) {
            loginLauncher.launch(Intent(this, LoginActivity::class.java))
        }
    }
}
