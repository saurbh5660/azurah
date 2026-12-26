package com.live.azurah.util

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import com.live.azurah.databinding.DialogWeekResultBinding
import com.live.azurah.model.LeagueTier
import com.live.azurah.model.WeekResultResponse
import java.text.NumberFormat
import java.util.Locale

object WeekResultDialog {

    fun show(
        context: Context,
        result: WeekResultResponse.Body,
        onActionClick: (isMissed: Boolean) -> Unit
    ) {
        val dialog = Dialog(context, android.R.style.Theme_DeviceDefault_Light_NoActionBar_Fullscreen)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val binding = DialogWeekResultBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        val numberFormatter = NumberFormat.getNumberInstance(Locale.US)
        val leagueInfo = result.league
        val leagueTier = LeagueTier.fromKey(leagueInfo?.key)
            .takeIf { !leagueInfo?.key.isNullOrBlank() }
            ?: LeagueTier.fromNumber(leagueInfo?.level ?: 1)

        val accentColor = Color.parseColor(leagueTier.accentColorHex)
        val gradient = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(accentColor, Color.parseColor("#F4F7FA"))
        )
        binding.llHeroHeader.background = gradient
        binding.ivLeagueBadge.setImageResource(leagueTier.iconRes)
        binding.tvLeagueStep.text = "LEAGUE ${leagueTier.leagueNumber} OF ${leagueInfo?.totalLeagues ?: 6}"
        binding.tvLeagueStep.setTextColor(accentColor)

        val type = result.type.orEmpty()
        val isMissed = type.equals("missed", ignoreCase = true)

        when (type.lowercase(Locale.US)) {
            "moved_up" -> {
                binding.tvResultPill.text = "NEW LEAGUE REACHED"
                binding.tvResultTitle.text = "${leagueTier.displayName} League"
                binding.tvResultSubtitle.text = leagueTier.thresholdSubtitle.let {
                    if (leagueTier == LeagueTier.SPARK) "Your new group starts on Monday."
                    else "You ${it.replaceFirstChar { c -> c.lowercase() }}. Your new group starts on Monday."
                }
                binding.btnPrimaryCta.text = "See my new league"
            }

            "champion" -> {
                binding.tvResultPill.text = "WEEKLY CHAMPION"
                binding.tvResultTitle.text = "You're the Champion"
                binding.tvResultSubtitle.text =
                    "You finished 1st in ${leagueTier.displayName}. Your crown shows next to your name until next Monday."
                binding.btnPrimaryCta.text = "See this week's group"
            }

            "second" -> {
                binding.tvResultPill.text = "WEEK COMPLETE"
                binding.tvResultTitle.text = "You finished 2nd in ${leagueTier.displayName}"
                val bonus = result.bonusPoints ?: 300
                binding.tvResultSubtitle.text = "+${numberFormatter.format(bonus)} bonus points added to your total."
                binding.btnPrimaryCta.text = "See this week's group"
            }

            "third" -> {
                binding.tvResultPill.text = "WEEK COMPLETE"
                binding.tvResultTitle.text = "You finished 3rd in ${leagueTier.displayName}"
                val bonus = result.bonusPoints ?: 200
                binding.tvResultSubtitle.text = "+${numberFormatter.format(bonus)} bonus points added to your total."
                binding.btnPrimaryCta.text = "See this week's group"
            }

            "missed" -> {
                binding.tvResultPill.text = "WELCOME BACK"
                binding.tvResultTitle.text = "We missed you last week"
                binding.tvResultSubtitle.text =
                    "Complete today's Quest to join this week's race and keep climbing."
                binding.btnPrimaryCta.text = "Start today's Quest"
            }

            else -> { // stayed
                binding.tvResultPill.text = "WEEK COMPLETE"
                val rank = result.finishedRank ?: 1
                binding.tvResultTitle.text = "You finished ${ordinal(rank)} in ${leagueTier.displayName}"
                binding.tvResultSubtitle.text = "Finish top 3 next week to win a bonus."
                binding.btnPrimaryCta.text = "See this week's group"
            }
        }

        if (isMissed) {
            val totalPts = result.totalPoints ?: leagueInfo?.totalPoints ?: 0
            val ptsToNext = leagueInfo?.pointsToNext ?: 0
            val nextName = leagueInfo?.resolvedNextLeagueName() ?: leagueTier.nextLeague()?.displayName ?: "Next"
            val questsToNext = result.questsToNext ?: 0

            binding.tvStat1Label.text = "Total"
            binding.tvStat1Value.text = numberFormatter.format(totalPts)
            binding.tvStat1Sub.text = "points"

            binding.tvStat2Label.text = "To $nextName"
            binding.tvStat2Value.text = numberFormatter.format(ptsToNext)
            binding.tvStat2Sub.text = "points"

            binding.tvStat3Label.text = "About"
            binding.tvStat3Value.text = questsToNext.toString()
            binding.tvStat3Value.setTextColor(Color.parseColor("#0F172A"))
            binding.tvStat3Sub.text = if (questsToNext == 1) "Quest" else "Quests"
        } else {
            val rank = result.finishedRank ?: 1
            val groupSize = result.groupSize ?: 30
            val earned = result.earnedPoints ?: 0
            val bonus = result.bonusPoints ?: 0

            binding.tvStat1Label.text = "Finished"
            binding.tvStat1Value.text = ordinal(rank)
            binding.tvStat1Sub.text = "of $groupSize"

            binding.tvStat2Label.text = "Earned"
            binding.tvStat2Value.text = numberFormatter.format(earned)
            binding.tvStat2Sub.text = "points"

            if (bonus > 0) {
                binding.tvStat3Label.text = "Bonus"
                binding.tvStat3Value.text = "+${numberFormatter.format(bonus)}"
                binding.tvStat3Value.setTextColor(Color.parseColor("#16A34A"))
                binding.tvStat3Sub.text = "points"
            } else {
                binding.tvStat3Label.text = "Total"
                binding.tvStat3Value.text = numberFormatter.format(result.totalPoints ?: leagueInfo?.totalPoints ?: 0)
                binding.tvStat3Value.setTextColor(Color.parseColor("#0F172A"))
                binding.tvStat3Sub.text = "points"
            }
        }

        val totalPoints = leagueInfo?.totalPoints ?: result.totalPoints ?: 0
        val isTop = leagueInfo?.isTopLeague == true || leagueTier.nextLeague() == null
        if (isTop) {
            binding.tvProgressTargetLabel.text = "You are in the top league"
            binding.tvProgressNumbers.text = "${numberFormatter.format(totalPoints)} points"
            binding.llProgressTrack.visibility = View.GONE
            binding.tvTopLeagueNote.visibility = View.VISIBLE
        } else {
            val nextTier = leagueTier.nextLeague()!!
            val nextName = leagueInfo?.resolvedNextLeagueName() ?: nextTier.displayName
            val targetPoints = if ((leagueInfo?.pointsToNext ?: 0) > 0) {
                totalPoints + (leagueInfo?.pointsToNext ?: 0)
            } else {
                leagueTier.nextTargetPoints
            }
            binding.tvProgressTargetLabel.text = "Points to reach $nextName League"
            binding.tvProgressNumbers.text =
                "${numberFormatter.format(totalPoints)} / ${numberFormatter.format(targetPoints)}"
            binding.llProgressTrack.visibility = View.VISIBLE
            binding.tvTopLeagueNote.visibility = View.GONE

            val percent = leagueInfo?.progressPercent?.coerceIn(4, 100)
                ?: ((totalPoints.toFloat() / targetPoints.coerceAtLeast(1)) * 100f).toInt().coerceIn(4, 100)
            (binding.vProgressFill.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.weight = percent.toFloat()
                binding.vProgressFill.layoutParams = lp
            }
            val radius = 100f * context.resources.displayMetrics.density
            binding.vProgressFill.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(accentColor)
            }
        }

        binding.btnPrimaryCta.setOnClickListener {
            dialog.dismiss()
            onActionClick(isMissed)
        }

        dialog.show()
    }

    private fun ordinal(n: Int): String {
        val mod100 = n % 100
        val suffix = if (mod100 in 11..13) "th" else when (n % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
        return "$n$suffix"
    }
}
