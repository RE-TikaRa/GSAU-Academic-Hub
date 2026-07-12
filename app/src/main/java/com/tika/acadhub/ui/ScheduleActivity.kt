package com.tika.acadhub.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.datepicker.MaterialDatePicker
import com.tika.acadhub.R
import com.tika.acadhub.core.AppSettings
import com.tika.acadhub.core.Session
import com.tika.acadhub.databinding.ActivityScheduleBinding
import com.tika.acadhub.databinding.SheetCourseBinding
import com.tika.acadhub.jwxt.Course
import com.tika.acadhub.jwxt.JwxtRepository
import kotlinx.coroutines.launch

/**
 * 课表页：周视图网格 + 周次切换 + 开学日设置。
 * 教务课表接口不含"今天第几周"，开学日由用户手动设，存本地据此定位当前周。
 */
class ScheduleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScheduleBinding
    private val repo: JwxtRepository by lazy { repositoryOf(this) }
    private val settings: AppSettings by lazy { AppSettings.get(this) }
    private val session: Session by lazy { Session.get(this) }

    private val loginLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { if (it.resultCode == RESULT_OK) load() }

    private var courses: List<Course> = emptyList()
    private var week = 1
    private var maxWeek = 20

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityScheduleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.applyTopInset()
        binding.weekBar.applyBottomInset()

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.inflateMenu(R.menu.schedule)
        binding.toolbar.setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.action_term_start -> { pickTermStart(); true }
                R.id.action_refresh -> { load(); true }
                else -> false
            }
        }
        binding.grid.onCourseClick = { showDetail(it) }
        binding.weekBar.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        settings.currentWeek()?.let { week = it.coerceIn(1, maxWeek) }
        updateTitle()
        load()
    }

    private fun load() {
        showLoading()
        lifecycleScope.launch {
            when (val r = repo.schedule()) {
                is JwxtRepository.Result.Ok -> onLoaded(r.data)
                is JwxtRepository.Result.LoggedOut -> showLoggedOut()
                is JwxtRepository.Result.Error -> showError(getString(R.string.state_error, r.message))
            }
        }
    }

    private fun onLoaded(list: List<Course>) {
        courses = list
        if (list.isEmpty()) {
            binding.gridScroll.visibility = View.GONE
            binding.weekBar.visibility = View.GONE
            binding.state.showEmpty(R.drawable.ic_schedule, getString(R.string.schedule_empty_all))
            return
        }
        maxWeek = list.flatMap { it.weeks }.maxOrNull()?.takeIf { it >= 1 } ?: 20
        week = week.coerceIn(1, maxWeek)
        binding.state.hide()
        binding.gridScroll.visibility = View.VISIBLE
        binding.weekBar.visibility = View.VISIBLE
        binding.weekBar.adapter = WeekBarAdapter(maxWeek, week) { selectWeek(it) }
        binding.weekBar.scrollToPosition((week - 1).coerceAtLeast(0))
        renderWeek()
        updateTitle()
    }

    private fun selectWeek(w: Int) {
        if (w == week) return
        week = w
        (binding.weekBar.adapter as? WeekBarAdapter)?.select(w)
        renderWeek()
        updateTitle()
    }

    private fun renderWeek() {
        binding.grid.submit(courses.filter { it.inWeek(week) })
    }

    private fun updateTitle() {
        binding.toolbar.title = getString(R.string.schedule_week_format, week)
    }

    private fun pickTermStart() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.schedule_pick_hint)
            .setSelection(settings.termStart() ?: MaterialDatePicker.todayInUtcMilliseconds())
            .build()
        picker.addOnPositiveButtonClickListener { millis ->
            settings.setTermStart(millis)
            settings.currentWeek()?.let { selectWeek(it.coerceIn(1, maxWeek)) }
        }
        picker.show(supportFragmentManager, "term_start")
    }

    private fun showDetail(c: Course) {
        val sheet = BottomSheetDialog(this)
        val view = SheetCourseBinding.inflate(layoutInflater)
        view.name.text = c.name
        bindRow(view.teacher, c.teacher)
        bindRow(view.room, c.room)
        view.section.text = getString(R.string.schedule_detail_section, c.startSection, c.endSection)
        bindRow(view.weeks, weeksLabel(c.weeks))
        sheet.setContentView(view.root)
        sheet.show()
    }

    private fun bindRow(tv: TextView, value: String) {
        if (value.isNotEmpty()) {
            tv.visibility = View.VISIBLE
            tv.text = value
        } else {
            tv.visibility = View.GONE
        }
    }

    private fun showLoading() {
        binding.gridScroll.visibility = View.GONE
        binding.weekBar.visibility = View.GONE
        binding.state.showLoading()
    }

    private fun showError(text: String) {
        binding.gridScroll.visibility = View.GONE
        binding.weekBar.visibility = View.GONE
        binding.state.showError(text) { load() }
    }

    /** 服务端判失效：清废 cookie，给「去登录」，回来自动重载。 */
    private fun showLoggedOut() {
        session.clear()
        binding.gridScroll.visibility = View.GONE
        binding.weekBar.visibility = View.GONE
        binding.state.showLoggedOut(getString(R.string.state_logged_out)) {
            loginLauncher.launch(Intent(this, LoginActivity::class.java))
        }
    }

    /** 周次集合压成可读区间：{1,2,3,5,7,9} -> "1-3, 5, 7, 9 周"。 */
    private fun weeksLabel(weeks: Set<Int>): String {
        if (weeks.isEmpty()) return ""
        val sorted = weeks.sorted()
        val parts = mutableListOf<String>()
        var start = sorted.first()
        var prev = sorted.first()
        for (i in 1 until sorted.size) {
            if (sorted[i] == prev + 1) {
                prev = sorted[i]
            } else {
                parts.add(if (start == prev) "$start" else "$start-$prev")
                start = sorted[i]
                prev = sorted[i]
            }
        }
        parts.add(if (start == prev) "$start" else "$start-$prev")
        return "${parts.joinToString(", ")} 周"
    }
}
