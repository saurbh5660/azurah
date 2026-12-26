package com.live.azurah.activity

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.live.azurah.R
import com.live.azurah.databinding.ActivityBibleLeaderboardBinding
import com.live.azurah.fragment.LeaderboardFollowingFragment
import com.live.azurah.fragment.LeaderboardHowItWorksFragment
import com.live.azurah.fragment.LeaderboardTop100Fragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BibleLeaderboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBibleLeaderboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBibleLeaderboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = ContextCompat.getColor(this, R.color.dashboard_primary)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.headerContainer.updatePadding(top = bars.top + (10 * resources.displayMetrics.density).toInt())
            binding.leaderboardContainer.updatePadding(bottom = bars.bottom)
            insets
        }

        binding.tvStar.setOnClickListener {
            startActivity(Intent(this, BibleBadgesActivity::class.java))
        }

        binding.ivBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.tvFollowing.setOnClickListener { selectTab(Tab.FOLLOWING) }
        binding.tvTop100.setOnClickListener { selectTab(Tab.TOP_100) }
        binding.tvHowItWorks.setOnClickListener { selectTab(Tab.HOW_IT_WORKS) }

        if (savedInstanceState == null) {
            selectTab(Tab.TOP_100)
        }
    }

    fun selectTab(tab: Tab) {
        binding.tvFollowing.background =
            if (tab == Tab.FOLLOWING) ContextCompat.getDrawable(this, R.drawable.leaderboard_tab_selected) else null
        binding.tvTop100.background =
            if (tab == Tab.TOP_100) ContextCompat.getDrawable(this, R.drawable.leaderboard_tab_selected) else null
        binding.tvHowItWorks.background =
            if (tab == Tab.HOW_IT_WORKS) ContextCompat.getDrawable(this, R.drawable.leaderboard_tab_selected) else null

        val bold = ResourcesCompat.getFont(this, R.font.source_sans_3_bold)
        val semibold = ResourcesCompat.getFont(this, R.font.source_sans_3_semibold)
        val selectedColor = Color.WHITE
        val unselectedColor = Color.parseColor("#88B2D8")

        binding.tvFollowing.typeface = if (tab == Tab.FOLLOWING) bold else semibold
        binding.tvTop100.typeface = if (tab == Tab.TOP_100) bold else semibold
        binding.tvHowItWorks.typeface = if (tab == Tab.HOW_IT_WORKS) bold else semibold

        binding.tvFollowing.setTextColor(if (tab == Tab.FOLLOWING) selectedColor else unselectedColor)
        binding.tvTop100.setTextColor(if (tab == Tab.TOP_100) selectedColor else unselectedColor)
        binding.tvHowItWorks.setTextColor(if (tab == Tab.HOW_IT_WORKS) selectedColor else unselectedColor)

        val fragment: Fragment = when (tab) {
            Tab.FOLLOWING -> LeaderboardFollowingFragment()
            Tab.TOP_100 -> LeaderboardTop100Fragment()
            Tab.HOW_IT_WORKS -> LeaderboardHowItWorksFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.leaderboardContainer, fragment)
            .commit()
    }

    enum class Tab {
        FOLLOWING,
        TOP_100,
        HOW_IT_WORKS
    }
}
