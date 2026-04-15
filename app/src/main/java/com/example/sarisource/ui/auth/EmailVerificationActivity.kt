package com.example.sarisource.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.sarisource.data.AuthRepository
import com.example.sarisource.databinding.ActivityEmailVerificationBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class EmailVerificationActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEmailVerificationBinding
    private val auth = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmailVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val email = auth.currentEmail() ?: "your email"
        binding.tvEmailSent.text = "We sent a verification link to $email. Please click the link to verify your account."

        binding.btnResend.setOnClickListener {
            lifecycleScope.launch {
                runCatching { auth.sendEmailVerification() }
                    .onSuccess { Toast.makeText(this@EmailVerificationActivity, "Verification email sent!", Toast.LENGTH_SHORT).show() }
                    .onFailure { Toast.makeText(this@EmailVerificationActivity, it.message ?: "Failed to resend.", Toast.LENGTH_SHORT).show() }
            }
        }

        binding.btnBackToLogin.setOnClickListener {
            auth.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }

        startPolling()
    }

    private fun startPolling() {
        lifecycleScope.launch {
            while (isActive) {
                delay(3000)
                val verified = runCatching {
                    auth.reloadUser()
                    auth.isEmailVerified()
                }.getOrDefault(false)

                if (verified) {
                    binding.tvStatus.text = "Email verified!"
                    startActivity(Intent(this@EmailVerificationActivity, OnboardingActivity::class.java))
                    finish()
                    return@launch
                }
            }
        }
    }
}
