package com.live.azurah.activity

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.live.azurah.R
import com.live.azurah.databinding.ActivityHowLeaguesWorkBinding
import com.live.azurah.databinding.ItemLeagueTierRowBinding
import com.live.azurah.model.HowItWorksResponse
import com.live.azurah.model.LeagueTier
import com.live.azurah.retrofit.Status
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.text.NumberFormat
import java.util.Locale

@AndroidEntryPoint
class HowLeaguesWorkActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHowLeaguesWorkBinding
    private val viewModel by viewModels<CommonViewModel>()
    private val numberFormatter = NumberFormat.getNumberInstance(Locale.US)

    companion object {
        const val EXTRA_CURRENT_LEAGUE = "extra_current_league"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHowLeaguesWorkBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = ContextCompat.getColor(this, R.color.dashboard_primary)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.dashboard_background)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = true
        }

        val baseBottomPadding = (24 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.howLeaguesRoot) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.toolbar.updatePadding(top = bars.top)
            binding.llContent.updatePadding(bottom = bars.bottom + baseBottomPadding)
            insets
        }

        binding.backIcon.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.btnLetsGo.setOnClickListener {
            finish()
        }

        val currentLeagueNumber = intent.getIntExtra(EXTRA_CURRENT_LEAGUE, LeagueTier.SPARK.leagueNumber)
        val currentLeague = LeagueTier.fromNumber(currentLeagueNumber)

        binding.ivHeroLeagueBadge.setImageResource(currentLeague.iconRes)
        populateSixLeagues(currentLeague)
        fetchHowItWorks(currentLeague)
    }

    private fun fetchHowItWorks(fallbackLeague: LeagueTier) {
        viewModel.getLeagueHowItWorks(this).observe(this) { resource ->
            if (resource.status == Status.SUCCESS && resource.data is HowItWorksResponse) {
                val body = resource.data.body ?: return@observe
                body.dailyQuestPoints?.let { pts ->
                    binding.tvDailyQuestPoints.text = "+${numberFormatter.format(pts)}"
                }
                body.weeklyBonus?.forEach { prize ->
                    when (prize.rank) {
                        1 -> binding.tvWeeklyBonus1.text = "+${numberFormatter.format(prize.points ?: 500)}"
                        2 -> binding.tvWeeklyBonus2.text = "+${numberFormatter.format(prize.points ?: 300)}"
                        3 -> binding.tvWeeklyBonus3.text = "+${numberFormatter.format(prize.points ?: 200)}"
                    }
                }
                val apiLeagues = body.leagues
                if (!apiLeagues.isNullOrEmpty()) {
                    populateSixLeaguesFromApi(apiLeagues, fallbackLeague)
                }
            }
        }
    }

    private fun populateSixLeaguesFromApi(
        leagues: List<HowItWorksResponse.HowItWorksLeague>,
        fallbackLeague: LeagueTier
    ) {
        val container = binding.llSixLeaguesContainer
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)

        val currentItem = leagues.firstOrNull { it.isCurrent == true }
        val heroTier = if (currentItem != null) {
            LeagueTier.fromKey(currentItem.key).takeIf { !currentItem.key.isNullOrBlank() }
                ?: LeagueTier.fromNumber(currentItem.level ?: fallbackLeague.leagueNumber)
        } else {
            fallbackLeague
        }
        binding.ivHeroLeagueBadge.setImageResource(heroTier.iconRes)

        leagues.forEachIndexed { index, item ->
            val tier = LeagueTier.fromKey(item.key).takeIf { !item.key.isNullOrBlank() }
                ?: LeagueTier.fromNumber(item.level ?: (index + 1))
            val rowBinding = ItemLeagueTierRowBinding.inflate(inflater, container, false)
            val isCurrent = item.isCurrent == true || (currentItem == null && tier == fallbackLeague)

            rowBinding.ivLeagueIcon.setImageResource(tier.iconRes)
            rowBinding.tvLeagueName.text = item.name ?: tier.displayName
            val minPts = item.minPoints ?: 0
            rowBinding.tvLeagueSubtitle.text = if (minPts <= 0) {
                "Everyone starts here"
            } else {
                "Reach ${numberFormatter.format(minPts)} points"
            }
            rowBinding.tvLeagueNumber.text = (item.level ?: tier.leagueNumber).toString()
            rowBinding.tvYouAreHere.visibility = if (isCurrent) View.VISIBLE else View.GONE
            rowBinding.rowRoot.setBackgroundColor(
                if (isCurrent) Color.parseColor("#EBF6FF") else Color.TRANSPARENT
            )
            rowBinding.divider.visibility = if (index == leagues.lastIndex) View.GONE else View.VISIBLE

            container.addView(rowBinding.root)
        }
    }

    private fun populateSixLeagues(currentLeague: LeagueTier) {
        val container = binding.llSixLeaguesContainer
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val tiers = LeagueTier.entries

        tiers.forEachIndexed { index, tier ->
            val rowBinding = ItemLeagueTierRowBinding.inflate(inflater, container, false)
            val isCurrent = tier == currentLeague

            rowBinding.ivLeagueIcon.setImageResource(tier.iconRes)
            rowBinding.tvLeagueName.text = tier.displayName
            rowBinding.tvLeagueSubtitle.text = tier.thresholdSubtitle
            rowBinding.tvLeagueNumber.text = tier.leagueNumber.toString()
            rowBinding.tvYouAreHere.visibility = if (isCurrent) View.VISIBLE else View.GONE
            rowBinding.rowRoot.setBackgroundColor(
                if (isCurrent) Color.parseColor("#EBF6FF") else Color.TRANSPARENT
            )
            rowBinding.divider.visibility = if (index == tiers.lastIndex) View.GONE else View.VISIBLE

            container.addView(rowBinding.root)
        }
    }
}
