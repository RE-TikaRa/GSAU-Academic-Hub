package com.tika.acadhub.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.tika.acadhub.R
import com.tika.acadhub.core.JwxtCache
import com.tika.acadhub.core.Session
import com.tika.acadhub.databinding.ActivityRankingBinding
import com.tika.acadhub.jwxt.Ranking
import com.tika.acadhub.jwxt.XgfwRepository
import kotlinx.coroutines.launch

/**
 * 学业排名页：列出各学期的专业/班级排名。数据源是学工系统 xgfw。
 * 抓取失败回退缓存并顶部提示。
 */
class RankingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRankingBinding
    private val cache: JwxtCache by lazy { JwxtCache.get(this) }
    private val session: Session by lazy { Session.get(this) }
    private val repo: XgfwRepository by lazy { XgfwRepository(session, cache) }

    private val loginLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { if (it.resultCode == RESULT_OK) load() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRankingBinding.inflate(layoutInflater)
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
            when (val r = repo.rankings()) {
                is XgfwRepository.Result.Ok -> render(r.data, fromCache = false)
                is XgfwRepository.Result.LoggedOut -> showLoggedOut()
                is XgfwRepository.Result.Error -> {
                    val cached = cache.loadRanking()
                    if (cached != null) render(cached.items, fromCache = true)
                    else showError(getString(R.string.state_error, r.message))
                }
            }
        }
    }

    private fun render(rankings: List<Ranking>, fromCache: Boolean) {
        binding.cacheBanner.root.visibility = if (fromCache) View.VISIBLE else View.GONE
        if (rankings.isEmpty()) {
            binding.list.visibility = View.GONE
            binding.state.showEmpty(R.drawable.ic_person, getString(R.string.ranking_empty))
            return
        }
        binding.state.hide()
        binding.list.visibility = View.VISIBLE
        binding.list.adapter = RankingAdapter(rankings)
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
