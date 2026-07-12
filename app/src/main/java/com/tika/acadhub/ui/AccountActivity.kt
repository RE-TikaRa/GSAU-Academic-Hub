package com.tika.acadhub.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.tika.acadhub.R
import com.tika.acadhub.core.Session
import com.tika.acadhub.databinding.ActivityAccountBinding

/**
 * 账户页：登录/退出的唯一入口。已登录显示退出，未登录显示登录。
 * 登录成功回到本页刷新状态；三功能页自己处理失效重登，不经这里。
 */
class AccountActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAccountBinding
    private val session: Session by lazy { Session.get(this) }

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
        binding = ActivityAccountBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.applyTopInset()
        binding.body.applyBottomInset()

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnLogin.setOnClickListener {
            loginLauncher.launch(Intent(this, LoginActivity::class.java))
        }
        binding.btnLogout.setOnClickListener {
            session.clear()
            render()
        }
        render()
    }

    private fun render() {
        val loggedIn = session.isLoggedIn
        binding.status.setText(
            if (loggedIn) R.string.account_logged_in else R.string.home_not_logged_in
        )
        binding.btnLogin.visibility = if (loggedIn) View.GONE else View.VISIBLE
        binding.btnLogout.visibility = if (loggedIn) View.VISIBLE else View.GONE
    }
}
