package com.live.azurah.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.GridLayoutManager
import com.live.azurah.R
import com.live.azurah.adapter.ProfileBadgeAdapter
import com.live.azurah.databinding.ActivityMyBadgesBinding
import com.live.azurah.model.ProfileBadge
import com.live.azurah.util.gone
import com.live.azurah.util.visible

class MyBadgesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyBadgesBinding

    companion object {
        const val EXTRA_SCROLL_SECTION = "extra_scroll_section"
        const val EXTRA_STREAK_BADGES = "extra_streak_badges"
        const val EXTRA_LEAGUE_BADGES = "extra_league_badges"
        const val EXTRA_TOTAL_STREAKS = "extra_total_streaks"
        const val EXTRA_TOTAL_LEAGUES = "extra_total_leagues"
        const val EXTRA_TOTAL_EARNED = "extra_total_earned"
        const val EXTRA_IS_OTHER_USER = "extra_is_other_user"
        const val SECTION_STREAKS = "streaks"
        const val SECTION_LEAGUES = "leagues"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyBadgesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = ContextCompat.getColor(this, R.color.white)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.white)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        val baseTopPadding = (8 * resources.displayMetrics.density).toInt()
        val baseBottomPadding = (24 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.myBadgesRoot) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.headerContainer.updatePadding(top = bars.top + baseTopPadding)
            binding.llContent.updatePadding(bottom = bars.bottom + baseBottomPadding)
            insets
        }

        binding.ivBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        setupBadges()
    }

    @Suppress("DEPRECATION", "UNCHECKED_CAST")
    private fun setupBadges() {
        val isOtherUser = intent.getBooleanExtra(EXTRA_IS_OTHER_USER, false)
        binding.tvTitle.text = if (isOtherUser) "Badges" else "My Badges"

        val streakBadges =
            (intent.getSerializableExtra(EXTRA_STREAK_BADGES) as? ArrayList<ProfileBadge>).orEmpty()
        val leagueBadges =
            (intent.getSerializableExtra(EXTRA_LEAGUE_BADGES) as? ArrayList<ProfileBadge>).orEmpty()

        val totalStreaks = intent.getIntExtra(EXTRA_TOTAL_STREAKS, 6)
        val totalLeagues = intent.getIntExtra(EXTRA_TOTAL_LEAGUES, 6)
        val totalEarned = intent.getIntExtra(
            EXTRA_TOTAL_EARNED,
            streakBadges.size + leagueBadges.size
        )

        binding.tvBadgesEarned.text =
            if (totalEarned == 1) "1 badge earned" else "$totalEarned badges earned"

        binding.llStreaksSection.visible()
        binding.tvStreaksCount.text = "${streakBadges.size} of $totalStreaks"
        if (streakBadges.isEmpty()) {
            binding.rvAllStreaks.gone()
            binding.tvNoStreaks.visible()
        } else {
            binding.tvNoStreaks.gone()
            binding.rvAllStreaks.visible()
            binding.rvAllStreaks.layoutManager = GridLayoutManager(this, 3)
            binding.rvAllStreaks.adapter = ProfileBadgeAdapter(streakBadges)
        }

        binding.llLeaguesSection.visible()
        binding.tvLeaguesCount.text = "${leagueBadges.size} of $totalLeagues"
        if (leagueBadges.isEmpty()) {
            binding.rvAllLeagues.gone()
            binding.tvNoLeagues.visible()
        } else {
            binding.tvNoLeagues.gone()
            binding.rvAllLeagues.visible()
            binding.rvAllLeagues.layoutManager = GridLayoutManager(this, 3)
            binding.rvAllLeagues.adapter = ProfileBadgeAdapter(leagueBadges)
        }

        if (intent.getStringExtra(EXTRA_SCROLL_SECTION) == SECTION_LEAGUES && leagueBadges.isNotEmpty()) {
            binding.nsvBadges.post {
                binding.nsvBadges.smoothScrollTo(0, binding.llLeaguesSection.top)
            }
        }
    }
}
