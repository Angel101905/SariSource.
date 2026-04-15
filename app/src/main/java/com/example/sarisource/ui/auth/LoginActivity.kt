package com.example.sarisource.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.sarisource.MainActivity
import com.example.sarisource.core.UiState
import com.example.sarisource.data.AuthRepository
import com.example.sarisource.data.FirestoreRepository
import com.example.sarisource.data.UserProfile
import com.example.sarisource.databinding.ActivityLoginBinding
import com.example.sarisource.ui.AuthAction
import com.example.sarisource.ui.AuthViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private val vm: AuthViewModel by viewModels()
    private val auth = AuthRepository()
    private val firestore = FirestoreRepository()

    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        runCatching { task.getResult(ApiException::class.java) }
            .onSuccess { account ->
                val token = account.idToken
                if (token.isNullOrBlank()) {
                    Toast.makeText(this, "Google sign-in failed: missing ID token.", Toast.LENGTH_LONG).show()
                    return@onSuccess
                }
                vm.loginWithGoogleIdToken(token)
            }
            .onFailure {
                Toast.makeText(this, "Google sign-in cancelled or failed.", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error = null }

        binding.btnLogin.setOnClickListener {
            clearFieldErrors()
            vm.login(
                binding.etEmail.text?.toString().orEmpty().trim(),
                binding.etPassword.text?.toString().orEmpty().trim()
            )
        }
        binding.btnRegister.setOnClickListener {
            clearFieldErrors()
            vm.register(
                binding.etEmail.text?.toString().orEmpty().trim(),
                binding.etPassword.text?.toString().orEmpty().trim()
            )
        }
        binding.btnGoogleLogin.setOnClickListener {
            clearFieldErrors()
            val serverClientId = getWebClientId()
            if (serverClientId.isNullOrBlank()) {
                Toast.makeText(
                    this,
                    "Google auth is not fully configured. Add Web client ID in Firebase.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(serverClientId)
                .requestEmail()
                .build()
            val signInClient = GoogleSignIn.getClient(this, gso)
            signInClient.signOut().addOnCompleteListener {
                googleSignInLauncher.launch(signInClient.signInIntent)
            }
        }

        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        vm.state.observe(this) {
            val isLoading = it is UiState.Loading
            binding.progress.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.btnLogin.isEnabled = !isLoading
            binding.btnRegister.isEnabled = !isLoading
            binding.btnGoogleLogin.isEnabled = !isLoading
            when (it) {
                is UiState.Success -> handleAuthSuccess(it.data)
                is UiState.Error -> {
                    val isEmailError = it.message.contains("email", true)
                    val isPasswordError = it.message.contains("password", true)
                    if (isEmailError) binding.tilEmail.error = it.message
                    if (isPasswordError) binding.tilPassword.error = it.message
                    if (!isEmailError && !isPasswordError) {
                        Toast.makeText(this, it.message, Toast.LENGTH_SHORT).show()
                    }
                }
                else -> Unit
            }
        }
    }

    private fun handleAuthSuccess(action: AuthAction) {
        when (action) {
            AuthAction.REGISTER -> {
                startActivity(Intent(this, EmailVerificationActivity::class.java))
                finish()
            }
            AuthAction.GOOGLE -> {
                checkProfileAndNavigate(autoCreateIfMissing = true)
            }
            AuthAction.LOGIN -> {
                if (!auth.isEmailVerified()) {
                    startActivity(Intent(this, EmailVerificationActivity::class.java))
                    finish()
                } else {
                    checkProfileAndNavigate(autoCreateIfMissing = false)
                }
            }
        }
    }

    private fun checkProfileAndNavigate(autoCreateIfMissing: Boolean) {
        val email = auth.currentEmail()
        val uid = auth.currentUid()
        if (email.isNullOrBlank() || uid.isNullOrBlank()) {
            launchMain()
            return
        }
        lifecycleScope.launch {
            val result = runCatching { firestore.getUserProfile(email, uid) }
            if (result.isFailure) {
                launchMain()
                return@launch
            }
            val profile = result.getOrNull()
            val isComplete = profile != null &&
                    (profile.onboarding_completed || profile.full_name.isNotBlank())
            if (isComplete) {
                if (!profile!!.onboarding_completed) {
                    runCatching { firestore.markOnboardingCompleted(email, uid) }
                }
                launchMain()
            } else if (profile == null && autoCreateIfMissing) {
                val displayName = FirebaseAuth.getInstance().currentUser?.displayName.orEmpty()
                runCatching {
                    firestore.saveUserProfile(
                        UserProfile(
                            uid = uid,
                            email = email,
                            full_name = displayName,
                            onboarding_completed = true
                        )
                    )
                }
                launchMain()
            } else {
                startActivity(Intent(this@LoginActivity, OnboardingActivity::class.java))
                finish()
            }
        }
    }

    private fun launchMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun clearFieldErrors() {
        binding.tilEmail.error = null
        binding.tilPassword.error = null
    }

    private fun getWebClientId(): String? {
        val resId = resources.getIdentifier("default_web_client_id", "string", packageName)
        if (resId == 0) return null
        return getString(resId)
    }
}
