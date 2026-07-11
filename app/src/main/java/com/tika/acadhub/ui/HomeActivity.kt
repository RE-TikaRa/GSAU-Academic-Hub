package com.tika.acadhub.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.tika.acadhub.R
import com.tika.acadhub.core.Session
import com.tika.acadhub.databinding.ActivityHomeBinding

/**
 * 登录入口 + 三功能宫格。未登录显示登录提示，已登录显示成绩/课表/考试宫格。
 */
class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var session: Session

    private val loginLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, R.string.login_success, Toast.LENGTH_SHORT).show()
            render()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        session = Session.get(this)

        binding.toolbar.applyTopInset()
        binding.dashboard.applyBottomInset()
        binding.loginPrompt.applyBottomInset()

        binding.toolbar.inflateMenu(R.menu.home)
        binding.toolbar.setOnMenuItemClickListener {
            if (it.itemId == R.id.action_logout) {
                session.clear()
                render()
                true
            } else false
        }

        binding.btnLogin.setOnClickListener {
            loginLauncher.launch(Intent(this, LoginActivity::class.java))
        }
        binding.cardGrades.setOnClickListener { open(GradesActivity::class.java) }
        binding.cardSchedule.setOnClickListener { open(ScheduleActivity::class.java) }
        binding.cardExams.setOnClickListener { open(ExamsActivity::class.java) }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val loggedIn = session.isLoggedIn
        binding.dashboard.visibility = if (loggedIn) View.VISIBLE else View.GONE
        binding.loginPrompt.visibility = if (loggedIn) View.GONE else View.VISIBLE
        binding.toolbar.menu.findItem(R.id.action_logout)?.isVisible = loggedIn
    }

    private fun open(target: Class<*>) {
        startActivity(Intent(this, target))
    }
}
