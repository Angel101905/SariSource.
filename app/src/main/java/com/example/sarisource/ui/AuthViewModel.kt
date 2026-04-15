package com.example.sarisource.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sarisource.core.UiState
import com.example.sarisource.data.AuthRepository
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.launch

enum class AuthAction { LOGIN, REGISTER, GOOGLE }

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {
    private val _state = MutableLiveData<UiState<AuthAction>>(UiState.Idle)
    val state: LiveData<UiState<AuthAction>> = _state

    private val _resetState = MutableLiveData<UiState<Unit>>(UiState.Idle)
    val resetState: LiveData<UiState<Unit>> = _resetState

    private val _verifyState = MutableLiveData<UiState<Boolean>>(UiState.Idle)
    val verifyState: LiveData<UiState<Boolean>> = _verifyState

    fun login(email: String, password: String) {
        val validation = validateCredentials(email, password)
        if (validation != null) {
            _state.value = UiState.Error(validation)
            return
        }
        viewModelScope.launch {
            _state.value = UiState.Loading
            runCatching { authRepository.login(email, password) }
                .onSuccess { _state.value = UiState.Success(AuthAction.LOGIN) }
                .onFailure { _state.value = UiState.Error(authErrorMessage(it, isLogin = true)) }
        }
    }

    fun register(email: String, password: String) {
        val validation = validateCredentials(email, password)
        if (validation != null) {
            _state.value = UiState.Error(validation)
            return
        }
        viewModelScope.launch {
            _state.value = UiState.Loading
            runCatching {
                authRepository.register(email, password)
                authRepository.sendEmailVerification()
            }
                .onSuccess { _state.value = UiState.Success(AuthAction.REGISTER) }
                .onFailure { _state.value = UiState.Error(authErrorMessage(it, isLogin = false)) }
        }
    }

    fun loginWithGoogleIdToken(idToken: String) {
        viewModelScope.launch {
            _state.value = UiState.Loading
            runCatching { authRepository.loginWithGoogle(idToken) }
                .onSuccess { _state.value = UiState.Success(AuthAction.GOOGLE) }
                .onFailure { _state.value = UiState.Error(authErrorMessage(it, isLogin = true)) }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _resetState.value = UiState.Error("Email is required.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _resetState.value = UiState.Error("Enter a valid email address.")
            return
        }
        viewModelScope.launch {
            _resetState.value = UiState.Loading
            runCatching { authRepository.sendPasswordResetEmail(email) }
                .onSuccess { _resetState.value = UiState.Success(Unit) }
                .onFailure { _resetState.value = UiState.Error(it.message ?: "Failed to send reset email.") }
        }
    }

    fun checkEmailVerified() {
        viewModelScope.launch {
            _verifyState.value = UiState.Loading
            runCatching {
                authRepository.reloadUser()
                authRepository.isEmailVerified()
            }
                .onSuccess { verified -> _verifyState.value = UiState.Success(verified) }
                .onFailure { _verifyState.value = UiState.Error(it.message ?: "Failed to check verification.") }
        }
    }

    fun resendVerificationEmail() {
        viewModelScope.launch {
            _verifyState.value = UiState.Loading
            runCatching { authRepository.sendEmailVerification() }
                .onSuccess { _verifyState.value = UiState.Idle }
                .onFailure { _verifyState.value = UiState.Error(it.message ?: "Failed to resend email.") }
        }
    }

    fun isEmailVerified(): Boolean = authRepository.isEmailVerified()

    private fun validateCredentials(email: String, password: String): String? {
        if (email.isBlank()) return "Email is required."
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) return "Enter a valid email address."
        if (password.isBlank()) return "Password is required."
        if (password.length < 6) return "Password must be at least 6 characters."
        return null
    }

    private fun authErrorMessage(error: Throwable, isLogin: Boolean): String {
        return when (error) {
            is FirebaseAuthInvalidCredentialsException -> "Invalid email or password."
            is FirebaseAuthInvalidUserException -> if (isLogin) "No account found for this email." else "Invalid user account."
            is FirebaseAuthUserCollisionException -> "This email is already registered. Please login."
            else -> error.message ?: if (isLogin) "Login failed." else "Registration failed."
        }
    }
}
