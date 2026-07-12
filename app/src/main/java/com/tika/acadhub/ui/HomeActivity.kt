package com.tika.acadhub.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.tika.acadhub.R
import com.tika.acadhub.databinding.ActivityHomeBinding

/**
 * 三功能宫格 + 账户入口。登录/退出都在账户页；各功能页自处理登录失效。
 */
class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.applyTopInset()
        binding.dashboard.applyBottomInset()

        binding.toolbar.inflateMenu(R.menu.home)
        binding.toolbar.setOnMenuItemClickListener {
            if (it.itemId == R.id.action_account) {
                startActivity(Intent(this, AccountActivity::class.java))
                true
            } else false
        }

        binding.cardGrades.setOnClickListener { open(GradesActivity::class.java) }
        binding.cardSchedule.setOnClickListener { open(ScheduleActivity::class.java) }
        binding.cardExams.setOnClickListener { open(ExamsActivity::class.java) }
        binding.cardRanking.setOnClickListener { open(RankingActivity::class.java) }
    }

    private fun open(target: Class<*>) {
        startActivity(Intent(this, target))
    }
}
