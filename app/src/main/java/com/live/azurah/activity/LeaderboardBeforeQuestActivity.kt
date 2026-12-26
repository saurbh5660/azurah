package com.live.azurah.activity

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.live.azurah.R
import com.live.azurah.databinding.ActivityLeaderboardBeforeQuestBinding
import com.live.azurah.model.LeagueTier
import com.live.azurah.util.LeagueCardBinder

class LeaderboardBeforeQuestActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLeaderboardBeforeQuestBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLeaderboardBeforeQuestBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = ContextCompat.getColor(this, R.color.dashboard_primary)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.dashboard_background)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = true
        }

        val baseBottomPadding = (24 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.beforeQuestRoot) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.toolbar.updatePadding(top = bars.top)
            binding.llContent.updatePadding(bottom = bars.bottom + baseBottomPadding)
            insets
        }

        val currentLeague = LeagueTier.GLOW
        LeagueCardBinder.bind(
            binding = binding.leagueCard,
            league = currentLeague,
            currentPoints = 9160,
            daysLeft = 7,
            peopleCount = 30
        ) {
            val intent = Intent(this, HowLeaguesWorkActivity::class.java).apply {
                putExtra(HowLeaguesWorkActivity.EXTRA_CURRENT_LEAGUE, currentLeague.leagueNumber)
            }
            startActivity(intent)
        }

        binding.backIcon.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.tvGoPremium.setOnClickListener {
            startActivity(Intent(this, SubscriptionActivity::class.java))
        }
        binding.btnStartTodaysQuest.setOnClickListener {
            finish()
        }
    }
}
