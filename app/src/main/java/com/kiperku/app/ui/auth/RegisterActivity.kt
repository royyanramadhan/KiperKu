package com.kiperku.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.kiperku.app.databinding.ActivityRegisterBinding
import com.kiperku.app.ui.main.MainActivity
import com.kiperku.app.utils.AuthValidator
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.AuthUiState
import com.kiperku.app.viewmodel.AuthViewModel

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.etConfirm.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister()
                true
            } else {
                false
            }
        }
        binding.btnGoLogin.setOnClickListener { finish() }

        repeatOnStarted {
            viewModel.state.collect(::render)
        }
    }

    private fun attemptRegister() {
        val email = binding.etEmail.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirm.text?.toString().orEmpty()

        val emailError = AuthValidator.email(email)
        val passwordError = AuthValidator.newPassword(password)
        val confirmError = AuthValidator.confirmPassword(password, confirm)
        binding.tilEmail.error = emailError?.asString(this)
        binding.tilPassword.error = passwordError?.asString(this)
        binding.tilConfirm.error = confirmError?.asString(this)
        binding.tvAuthError.isVisible = false
        if (emailError != null || passwordError != null || confirmError != null) return

        viewModel.register(email, password)
    }

    private fun render(state: AuthUiState) {
        val loading = state is AuthUiState.Loading
        binding.progressRegister.isVisible = loading
        binding.btnRegister.isEnabled = !loading
        binding.btnGoLogin.isEnabled = !loading

        when (state) {
            is AuthUiState.Success -> {
                // Akun baru otomatis sudah login, langsung ke halaman utama
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }
            is AuthUiState.Error -> {
                binding.tvAuthError.text = state.message.asString(this)
                binding.tvAuthError.isVisible = true
            }
            else -> Unit
        }
    }
}
