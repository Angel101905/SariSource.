package com.example.sarisource.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.example.sarisource.core.UiState
import com.example.sarisource.databinding.ActivityForgotPasswordBinding
import com.example.sarisource.ui.AuthViewModel

class ForgotPasswordActivity : AppCompatActivity() {
    private lateinit var binding: ActivityForgotPasswordBinding
    private val vm: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }

        binding.btnSendReset.setOnClickListener {
            binding.tilEmail.error = null
            vm.sendPasswordReset(binding.etEmail.text?.toString().orEmpty().trim())
        }

        binding.btnBackToLogin.setOnClickListener { finish() }

        vm.resetState.observe(this) { state ->
            val isLoading = state is UiState.Loading
            binding.progress.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.btnSendReset.isEnabled = !isLoading

            when (state) {
                is UiState.Success -> {
                    binding.successContainer.visibility = View.VISIBLE
                    binding.btnSendReset.text = "Resend Reset Link"
                    Toast.makeText(this, "Reset link sent to your email!", Toast.LENGTH_SHORT).show()
                }
                is UiState.Error -> {
                    if (state.message.contains("email", true)) {
                        binding.tilEmail.error = state.message
                    } else {
                        Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                    }
                }
                else -> Unit
            }
        }
    }
}
