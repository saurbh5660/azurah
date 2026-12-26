package com.live.azurah.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager2.widget.ViewPager2
import com.live.azurah.R
import com.live.azurah.adapter.ViewPagerAdapter
import com.live.azurah.databinding.ActivityWalkthroughBinding
import com.live.azurah.fragment.IntroFragment1
import com.live.azurah.fragment.IntroFragment2
import com.live.azurah.fragment.IntroFragment3
import com.live.azurah.util.savePreference1
import com.live.azurah.viewmodel.SharedViewModel

class WalkthroughActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWalkthroughBinding
    private lateinit var fragmentList: MutableList<Fragment>
    private lateinit var viewpagerAdapter: ViewPagerAdapter
    private lateinit var sharedViewModel: SharedViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWalkthroughBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupStatusBar()
        initData()
        initFragment()
        setupListeners()
    }

    private fun setupStatusBar() {
        window.statusBarColor = ContextCompat.getColor(this, R.color.dashboard_background)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.dashboard_background)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightNavigationBars = true

        ViewCompat.setOnApplyWindowInsetsListener(binding.clTopBar) { view, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.updatePadding(top = statusBarInset + resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._8sdp))
            insets
        }
    }

    private fun initData() {
        fragmentList = ArrayList()
        fragmentList.add(IntroFragment1())
        fragmentList.add(IntroFragment2())
        fragmentList.add(IntroFragment3())
    }

    private fun initFragment() {
        viewpagerAdapter = ViewPagerAdapter(fragmentList, this)
        binding.viewPager.adapter = viewpagerAdapter
        binding.dotsIndicator.attachTo(binding.viewPager)
    }

    private fun setupListeners() {
        sharedViewModel = ViewModelProvider(this)[SharedViewModel::class.java]
        sharedViewModel.walkThrough.observe(this) {
            if (it != null) {
                when (it) {
                    0 -> finishWalkthrough()
                    1 -> binding.viewPager.setCurrentItem(1, true)
                    2 -> binding.viewPager.setCurrentItem(2, true)
                }
            }
        }

        binding.tvSkip.setOnClickListener {
            finishWalkthrough()
        }

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                when (position) {
                    0 -> {
                        binding.tvNext.text = getString(R.string.next)
                        binding.tvSkip.visibility = View.VISIBLE
                    }
                    1 -> {
                        binding.tvNext.text = getString(R.string.next)
                        binding.tvSkip.visibility = View.VISIBLE
                    }
                    2 -> {
                        binding.tvNext.text = "Get Started!"
                        binding.tvSkip.visibility = View.INVISIBLE
                    }
                }
            }
        })

        binding.tvNext.setOnClickListener {
            when (binding.viewPager.currentItem) {
                0 -> binding.viewPager.setCurrentItem(1, true)
                1 -> binding.viewPager.setCurrentItem(2, true)
                2 -> finishWalkthrough()
            }
        }
    }

    private fun finishWalkthrough() {
        savePreference1("isAlreadyVisited", true)
        startActivity(Intent(this, SignUpActivity::class.java))
        finish()
    }
}
