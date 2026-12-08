package com.kiperku.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.kiperku.app.data.repository.AuthRepository
import com.kiperku.app.databinding.ActivityLoginBinding
import com.kiperku.app.ui.main.MainActivity
import com.kiperku.app.utils.AuthValidator
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.AuthUiState
import com.kiperku.app.viewmodel.AuthViewModel

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sesi tersimpan: langsung masuk ke halaman utama
        if (AuthRepository().isLoggedIn) {
            goToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }
        binding.btnGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        repeatOnStarted {
            viewModel.state.collect(::render)
        }
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        val emailError = AuthValidator.email(email)
        val passwordError = AuthValidator.loginPassword(password)
        binding.tilEmail.error = emailError?.asString(this)
        binding.tilPassword.error = passwordError?.asString(this)
        binding.tvAuthError.isVisible = false
        if (emailError != null || passwordError != null) return

        viewModel.login(email, password)
    }

    private fun render(state: AuthUiState) {
        val loading = state is AuthUiState.Loading
        binding.progressLogin.isVisible = loading
        binding.btnLogin.isEnabled = !loading
        binding.btnGoRegister.isEnabled = !loading

        when (state) {
            is AuthUiState.Success -> goToMain()
            is AuthUiState.Error -> {
                binding.tvAuthError.text = state.message.asString(this)
                binding.tvAuthError.isVisible = true
            }
            else -> Unit
        }
    }

    private fun goToMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
