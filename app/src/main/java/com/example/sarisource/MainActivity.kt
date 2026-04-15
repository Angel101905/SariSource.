package com.example.sarisource

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.sarisource.data.AuthRepository
import com.example.sarisource.data.FirestoreRepository
import com.example.sarisource.databinding.ActivityMainBinding
import com.example.sarisource.ui.auth.EmailVerificationActivity
import com.example.sarisource.ui.auth.LoginActivity
import com.example.sarisource.ui.auth.OnboardingActivity
import com.example.sarisource.ui.retailer.BrowseFragment
import com.example.sarisource.ui.retailer.CartFragment
import com.example.sarisource.ui.retailer.HomeFragment
import com.example.sarisource.ui.retailer.OrdersFragment
import com.example.sarisource.ui.retailer.ProductDetailFragment
import com.example.sarisource.ui.retailer.OrderTrackingFragment
import com.example.sarisource.ui.retailer.SupplierDetailFragment
import com.example.sarisource.ui.retailer.SuppliersFragment
import com.example.sarisource.ui.supplier.SupplierDashboardFragment
import com.example.sarisource.ui.supplier.SupplierInventoryFragment
import com.example.sarisource.ui.supplier.SupplierOrdersFragment
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val auth = AuthRepository()
    private val firestoreRepository = FirestoreRepository()
    private val prefs by lazy { getSharedPreferences("sari_source", MODE_PRIVATE) }
    private var portal: String
        get() = prefs.getString("portal", "retailer") ?: "retailer"
        set(value) = prefs.edit { putString("portal", value) }
    private var isSupplier = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!auth.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        if (!auth.isEmailVerified()) {
            startActivity(Intent(this, EmailVerificationActivity::class.java))
            finish()
            return
        }
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        checkOnboardingStatus()

        binding.drawerSupplierPortal.visibility = View.GONE

        binding.btnHeaderMenu.setOnClickListener { binding.drawerLayout.openDrawer(GravityCompat.START) }
        binding.btnCloseDrawer.setOnClickListener { binding.drawerLayout.closeDrawer(GravityCompat.START) }
        binding.tvAvatar.setOnClickListener { selectRetailerNav(R.id.nav_orders) }

        binding.drawerHome.setOnClickListener { selectRetailerNav(R.id.nav_home) }
        binding.drawerBrowse.setOnClickListener { selectRetailerNav(R.id.nav_browse) }
        binding.drawerSuppliers.setOnClickListener { selectRetailerNav(R.id.nav_suppliers) }
        binding.drawerOrders.setOnClickListener { selectRetailerNav(R.id.nav_orders) }
        binding.drawerCart.setOnClickListener { selectRetailerNav(R.id.nav_cart) }
        binding.drawerSupplierPortal.setOnClickListener {
            if (!isSupplier) return@setOnClickListener
            portal = "supplier"
            setupPortalUi()
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }
        binding.drawerLogout.setOnClickListener { handleTopMenu(R.id.action_logout) }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showFragment(HomeFragment())
                R.id.nav_browse -> showFragment(BrowseFragment())
                R.id.nav_suppliers -> showFragment(SuppliersFragment())
                R.id.nav_orders -> showFragment(OrdersFragment())
                R.id.nav_cart -> showFragment(CartFragment())
                R.id.nav_dashboard -> showFragment(SupplierDashboardFragment())
                R.id.nav_inventory -> showFragment(SupplierInventoryFragment())
                R.id.nav_supplier_orders -> showFragment(SupplierOrdersFragment())
            }
            updateDrawerSelection(item.itemId)
            true
        }

        checkSupplierStatus()
        setupPortalUi()
    }

    private fun checkOnboardingStatus() {
        val email = auth.currentEmail() ?: return
        val uid = auth.currentUid()
        lifecycleScope.launch {
            val result = runCatching { firestoreRepository.getUserProfile(email, uid) }
            if (result.isFailure) return@launch
            val profile = result.getOrNull()
            val isComplete = profile != null &&
                    (profile.onboarding_completed || profile.full_name.isNotBlank())
            if (!isComplete) {
                startActivity(Intent(this@MainActivity, OnboardingActivity::class.java))
                finish()
            }
        }
    }

    private fun checkSupplierStatus() {
        val email = auth.currentEmail() ?: return
        lifecycleScope.launch {
            isSupplier = runCatching {
                firestoreRepository.getSupplierByOwner(email) != null
            }.getOrDefault(false)
            binding.drawerSupplierPortal.visibility = if (isSupplier) View.VISIBLE else View.GONE
            if (!isSupplier && portal == "supplier") {
                portal = "retailer"
                setupPortalUi()
            }
        }
    }

    private fun setupPortalUi() {
        val isRetailer = portal == "retailer"
        val avatarLetter = (auth.currentEmail()?.firstOrNull() ?: 'S').uppercaseChar().toString()
        binding.tvAvatar.text = avatarLetter
        binding.bottomNav.menu.clear()
        if (isRetailer) {
            binding.bottomNav.inflateMenu(R.menu.menu_retailer_bottom)
            binding.bottomNav.selectedItemId = R.id.nav_home
        } else {
            binding.bottomNav.inflateMenu(R.menu.menu_supplier_bottom)
            binding.bottomNav.selectedItemId = R.id.nav_dashboard
        }
        updateDrawerSelection(binding.bottomNav.selectedItemId)
    }

    private fun selectRetailerNav(itemId: Int) {
        portal = "retailer"
        setupPortalUi()
        binding.bottomNav.selectedItemId = itemId
        binding.drawerLayout.closeDrawer(GravityCompat.START)
    }

    private fun updateDrawerSelection(selectedItemId: Int) {
        val activeBg = ContextCompat.getDrawable(this, R.drawable.bg_drawer_active)
        val transparentBg = ContextCompat.getDrawable(this, android.R.color.transparent)
        val activeColor = ContextCompat.getColor(this, R.color.ss_primary)
        val normalColor = ContextCompat.getColor(this, R.color.ss_drawer_text)

        fun resetRow(tv: TextView) {
            tv.background = transparentBg
            tv.setTextColor(normalColor)
        }

        resetRow(binding.drawerHome)
        resetRow(binding.drawerBrowse)
        resetRow(binding.drawerSuppliers)
        resetRow(binding.drawerOrders)
        resetRow(binding.tvDrawerCartLabel)
        resetRow(binding.drawerSupplierPortal)
        binding.drawerCart.background = transparentBg

        if (portal == "supplier") {
            binding.drawerSupplierPortal.background = activeBg
            binding.drawerSupplierPortal.setTextColor(activeColor)
            return
        }

        when (selectedItemId) {
            R.id.nav_home -> {
                binding.drawerHome.background = activeBg
                binding.drawerHome.setTextColor(activeColor)
            }
            R.id.nav_browse -> {
                binding.drawerBrowse.background = activeBg
                binding.drawerBrowse.setTextColor(activeColor)
            }
            R.id.nav_suppliers -> {
                binding.drawerSuppliers.background = activeBg
                binding.drawerSuppliers.setTextColor(activeColor)
            }
            R.id.nav_orders -> {
                binding.drawerOrders.background = activeBg
                binding.drawerOrders.setTextColor(activeColor)
            }
            R.id.nav_cart -> {
                binding.drawerCart.background = activeBg
                binding.tvDrawerCartLabel.setTextColor(activeColor)
            }
        }
    }

    private fun handleTopMenu(itemId: Int): Boolean {
        when (itemId) {
            R.id.action_my_orders -> {
                portal = "retailer"
                setupPortalUi()
                binding.bottomNav.selectedItemId = R.id.nav_orders
            }
            R.id.action_my_cart -> {
                portal = "retailer"
                setupPortalUi()
                binding.bottomNav.selectedItemId = R.id.nav_cart
            }
            R.id.action_logout -> {
                auth.logout()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }
        return true
    }

    private fun showFragment(fragment: Fragment, addToBackStack: Boolean = false) {
        supportFragmentManager.beginTransaction().replace(R.id.fragmentContainer, fragment).apply {
            if (addToBackStack) addToBackStack(fragment::class.java.simpleName)
        }.commit()
    }

    fun openProductDetail(productId: String) {
        showFragment(ProductDetailFragment.newInstance(productId), true)
    }

    fun openSupplierDetail(supplierId: String, name: String) {
        showFragment(SupplierDetailFragment.newInstance(supplierId, name), true)
    }

    fun openOrderTracking(orderId: String) {
        showFragment(OrderTrackingFragment.newInstance(orderId), true)
    }
}