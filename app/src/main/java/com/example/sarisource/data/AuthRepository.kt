package com.example.sarisource.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

class AuthRepository {
    fun currentEmail(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.email }.getOrNull()

    fun currentUid(): String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    fun isLoggedIn(): Boolean = runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)

    fun isEmailVerified(): Boolean =
        runCatching { FirebaseAuth.getInstance().currentUser?.isEmailVerified == true }.getOrDefault(false)

    suspend fun reloadUser() {
        FirebaseAuth.getInstance().currentUser?.reload()?.await()
    }

    suspend fun sendEmailVerification() {
        FirebaseAuth.getInstance().currentUser?.sendEmailVerification()?.await()
    }

    suspend fun sendPasswordResetEmail(email: String) {
        authOrThrow().sendPasswordResetEmail(email).await()
    }

    suspend fun login(email: String, password: String) {
        authOrThrow().signInWithEmailAndPassword(email, password).await()
    }

    suspend fun register(email: String, password: String) {
        authOrThrow().createUserWithEmailAndPassword(email, password).await()
    }

    suspend fun loginWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        authOrThrow().signInWithCredential(credential).await()
    }

    fun logout() {
        runCatching { FirebaseAuth.getInstance().signOut() }
    }

    private fun authOrThrow(): FirebaseAuth =
        runCatching { FirebaseAuth.getInstance() }.getOrElse { error(firebaseNotConfiguredMessage()) }

    private fun firebaseNotConfiguredMessage(): String =
        "Firebase is not configured. Add app/google-services.json and rebuild."
}
