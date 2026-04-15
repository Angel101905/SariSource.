package com.example.sarisource.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.sarisource.R
import com.example.sarisource.data.AuthRepository
import com.example.sarisource.databinding.ActivityOnboardingBinding
import com.example.sarisource.databinding.ItemOnboardingPageBinding

data class OnboardingPage(val iconRes: Int, val title: String, val description: String)

class OnboardingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOnboardingBinding
    private val auth = AuthRepository()

    private val pages = listOf(
        OnboardingPage(
            android.R.drawable.ic_menu_search,
            "Source Smarter",
            "Browse verified suppliers and compare prices to get the best deals for your sari-sari store."
        ),
        OnboardingPage(
            android.R.drawable.ic_menu_add,
            "Order Easily",
            "Add to cart and place bulk orders in one tap. Manage everything from a single dashboard."
        ),
        OnboardingPage(
            android.R.drawable.ic_menu_directions,
            "Track Everything",
            "Real-time order tracking from supplier to your store. Stay updated every step of the way."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.viewPager.adapter = OnboardingAdapter(pages)
        setupDots()

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateDots(position)
                binding.btnNext.text = if (position == pages.lastIndex) "Get Started" else "Next"
            }
        })

        binding.btnBackToLogin.setOnClickListener {
            auth.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        binding.btnNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < pages.lastIndex) {
                binding.viewPager.currentItem = current + 1
            } else {
                navigateToProfileSetup()
            }
        }

        binding.btnSkip.setOnClickListener { navigateToProfileSetup() }
    }

    private fun navigateToProfileSetup() {
        startActivity(Intent(this, ProfileSetupActivity::class.java))
        finish()
    }

    private fun setupDots() {
        binding.dotsContainer.removeAllViews()
        repeat(pages.size) { i ->
            val dot = ImageView(this).apply {
                val size = resources.getDimensionPixelSize(android.R.dimen.app_icon_size) / 6
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = if (i == 0) 0 else 12
                }
                setImageDrawable(
                    ContextCompat.getDrawable(this@OnboardingActivity, R.drawable.dot_inactive)
                )
            }
            binding.dotsContainer.addView(dot)
        }
        updateDots(0)
    }

    private fun updateDots(activeIndex: Int) {
        for (i in 0 until binding.dotsContainer.childCount) {
            val dot = binding.dotsContainer.getChildAt(i) as ImageView
            dot.setImageDrawable(
                ContextCompat.getDrawable(
                    this,
                    if (i == activeIndex) R.drawable.dot_active else R.drawable.dot_inactive
                )
            )
        }
    }
}

class OnboardingAdapter(private val pages: List<OnboardingPage>) :
    RecyclerView.Adapter<OnboardingAdapter.VH>() {

    inner class VH(val binding: ItemOnboardingPageBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemOnboardingPageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val page = pages[position]
        holder.binding.ivIcon.setImageResource(page.iconRes)
        holder.binding.tvTitle.text = page.title
        holder.binding.tvDescription.text = page.description
    }

    override fun getItemCount() = pages.size
}
