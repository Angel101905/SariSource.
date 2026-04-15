package com.example.sarisource.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.sarisource.MainActivity
import com.example.sarisource.data.AuthRepository
import com.example.sarisource.data.FirestoreRepository
import com.example.sarisource.data.UserProfile
import com.example.sarisource.databinding.ActivityProfileSetupBinding
import com.example.sarisource.ui.retailer.MapPickerActivity
import kotlinx.coroutines.launch

class ProfileSetupActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileSetupBinding
    private val auth = AuthRepository()
    private val firestore = FirestoreRepository()
    private var selectedLocation = ""

    private val mapPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val address = result.data?.getStringExtra(MapPickerActivity.EXTRA_ADDRESS).orEmpty()
            if (address.isNotBlank()) {
                selectedLocation = address
                binding.tvLocation.text = address
                binding.tvLocation.setTextColor(getColor(com.example.sarisource.R.color.ss_text))
                binding.tvLocationError.visibility = View.GONE
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etFullName.doAfterTextChanged { binding.tilFullName.error = null }
        binding.etPhone.doAfterTextChanged { binding.tilPhone.error = null }

        binding.locationPicker.setOnClickListener {
            binding.tvLocationError.visibility = View.GONE
            mapPickerLauncher.launch(Intent(this, MapPickerActivity::class.java))
        }

        binding.btnComplete.setOnClickListener { saveProfile() }
    }

    private fun saveProfile() {
        val name = binding.etFullName.text?.toString().orEmpty().trim()
        val phone = binding.etPhone.text?.toString().orEmpty().trim()

        var hasError = false
        if (name.isBlank()) {
            binding.tilFullName.error = "Full name is required."
            hasError = true
        }
        if (phone.isBlank()) {
            binding.tilPhone.error = "Phone number is required."
            hasError = true
        }
        if (selectedLocation.isBlank()) {
            binding.tvLocationError.text = "Location is required. Tap to pick your location."
            binding.tvLocationError.visibility = View.VISIBLE
            hasError = true
        }
        if (hasError) return

        val email = auth.currentEmail() ?: run {
            Toast.makeText(this, "Not logged in.", Toast.LENGTH_SHORT).show()
            return
        }
        val uid = auth.currentUid() ?: run {
            Toast.makeText(this, "Not logged in.", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            runCatching {
                firestore.saveUserProfile(
                    UserProfile(
                        uid = uid,
                        email = email,
                        full_name = name,
                        phone = phone,
                        location = selectedLocation,
                        onboarding_completed = true
                    )
                )
            }
                .onSuccess {
                    startActivity(Intent(this@ProfileSetupActivity, MainActivity::class.java))
                    finishAffinity()
                }
                .onFailure {
                    setLoading(false)
                    Toast.makeText(this@ProfileSetupActivity, it.message ?: "Failed to save profile.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnComplete.isEnabled = !loading
    }
}
