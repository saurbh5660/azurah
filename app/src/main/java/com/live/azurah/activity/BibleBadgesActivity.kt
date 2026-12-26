package com.live.azurah.activity

import android.os.Bundle
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.GridLayoutManager
import com.live.azurah.R
import com.live.azurah.adapter.BadgeAdapter
import com.live.azurah.databinding.ActivityBibleBadgesBinding
import com.live.azurah.fragment.BadgeDetailBottomSheet
import com.live.azurah.model.GrowthLevelsResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BibleBadgesActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBibleBadgesBinding
    private val viewModel by viewModels<CommonViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBibleBadgesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = ContextCompat.getColor(this, R.color.badges_navy)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.badgesRoot) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.headerSection.updatePadding(top = bars.top + (8 * resources.displayMetrics.density).toInt())
            binding.badgesRoot.updatePadding(bottom = bars.bottom)
            insets
        }

        binding.tvBack.setOnClickListener { finish() }

        binding.tvHowOne.text = "Complete your Devotional and Prayer each day to build your streak."
        binding.tvHowTwo.text = "You'll earn the Seed badge on your very first day. Every other badge unlocks when you reach its streak milestone."
        binding.tvHowThree.text = "Your badge appears on your profile. Your streak number stays private."

        fetchGrowthLevels()
    }

    private fun fetchGrowthLevels() {
        viewModel.getGrowthLevels(this).observe(this) { resource ->
            when (resource.status) {
                Status.SUCCESS -> {
                    LoaderDialog.dismiss()
                    if (resource.data is GrowthLevelsResponse) {
                        val body = resource.data.body
                        if (body != null) {
                            setupUI(body)
                        }
                    }
                }
                Status.LOADING -> {
                    LoaderDialog.show(this)
                }
                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    showCustomSnackbar(this, binding.root, resource.message ?: "Failed to load growth levels")
                }
            }
        }
    }

    private fun buildDisplayLevels(rawLevels: List<GrowthLevelsResponse.GrowthLevel>): List<GrowthLevelsResponse.GrowthLevel> {
        if (rawLevels.size >= 6) return rawLevels
        val defaults = listOf(
            GrowthLevelsResponse.GrowthLevel(level = "Seed", minStreak = 1, unlocked = true, current = rawLevels.isEmpty()),
            GrowthLevelsResponse.GrowthLevel(level = "Rooted", minStreak = 30, unlocked = false, current = false),
            GrowthLevelsResponse.GrowthLevel(level = "Growing", minStreak = 60, unlocked = false, current = false),
            GrowthLevelsResponse.GrowthLevel(level = "Flourishing", minStreak = 90, unlocked = false, current = false),
            GrowthLevelsResponse.GrowthLevel(level = "Fruitful", minStreak = 180, unlocked = false, current = false),
            GrowthLevelsResponse.GrowthLevel(level = "Faithful", minStreak = 365, unlocked = false, current = false)
        )
        if (rawLevels.isEmpty()) return defaults
        return defaults.mapIndexed { index, fallback ->
            rawLevels.getOrNull(index) ?: fallback
        }
    }

    private fun setupUI(body: GrowthLevelsResponse.Body) {
        val levels = buildDisplayLevels(body.levels ?: emptyList())
        val currentStreak = body.currentStreak ?: 0
        val daysToNextLevel = body.daysToNextLevel ?: 0

        val currentLevelIndex = levels.indexOfFirst { it.current == true }
            .let { idx ->
                if (idx != -1) idx
                else levels.indexOfLast { it.unlocked == true }.let { if (it == -1) 0 else it }
            }
        val currentLevel = levels.getOrNull(currentLevelIndex)
            ?: GrowthLevelsResponse.GrowthLevel(level = "Seed", minStreak = 1, unlocked = true, current = true)
        val nextLevel = levels.getOrNull(currentLevelIndex + 1)

        val currentMeta = BadgeAdapter.resolveMeta(currentLevel.level, currentLevelIndex)
        val currentDisplayTitle = if (!currentLevel.level.isNullOrBlank() && !currentLevel.level.equals("Beginner", ignoreCase = true)) {
            currentLevel.level
        } else {
            currentMeta.displayTitle
        }

        binding.ivHeaderBadge.setImageResource(currentMeta.iconRes)
        binding.tvCurrentBadgeTitle.text = currentDisplayTitle

        if (nextLevel != null) {
            val nextMeta = BadgeAdapter.resolveMeta(nextLevel.level, currentLevelIndex + 1)
            val nextTitle = if (!nextLevel.level.isNullOrBlank() && !nextLevel.level.equals("Beginner", ignoreCase = true)) {
                nextLevel.level
            } else {
                nextMeta.displayTitle
            }
            val remainingDays = if (daysToNextLevel > 0) {
                daysToNextLevel
            } else {
                ((nextLevel.minStreak ?: nextMeta.defaultDays) - currentStreak.coerceAtLeast(1)).coerceAtLeast(1)
            }
            binding.tvCurrentBadgeSubtitle.text = "$remainingDays more days to unlock $nextTitle"
            binding.tvProgressStart.text = "${currentDisplayTitle?.uppercase()} — ${currentLevel.minStreak ?: 0} DAYS"
            binding.tvProgressEnd.text = "${nextTitle?.uppercase()} — ${nextLevel.minStreak ?: 0} DAYS"

            val minS = currentLevel.minStreak ?: 0
            val maxS = nextLevel.minStreak ?: (minS + 1)
            val diff = (maxS - minS).coerceAtLeast(1)
            val currentDiff = (currentStreak - minS).coerceAtLeast(0)
            val progressPercent = ((currentDiff.toFloat() / diff) * 100).toInt().coerceIn(5, 100)

            (binding.vProgressActive.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.weight = progressPercent.toFloat()
                binding.vProgressActive.layoutParams = lp
            }
        } else {
            binding.tvCurrentBadgeSubtitle.text = "All growth levels unlocked!"
            binding.tvProgressStart.text = "${currentDisplayTitle?.uppercase()} — ${currentLevel.minStreak ?: 0} DAYS"
            binding.tvProgressEnd.text = "MAX LEVEL"
            (binding.vProgressActive.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.weight = 100f
                binding.vProgressActive.layoutParams = lp
            }
        }

        binding.rvBadges.layoutManager = GridLayoutManager(this, 2)
        binding.rvBadges.adapter = BadgeAdapter(levels) { selectedLevel ->
            val badgeType = BadgeDetailBottomSheet.BadgeType.fromLevelName(selectedLevel.level)
            BadgeDetailBottomSheet.newInstance(badgeType)
                .show(supportFragmentManager, "BadgeDetailBottomSheet")
        }
    }
}
