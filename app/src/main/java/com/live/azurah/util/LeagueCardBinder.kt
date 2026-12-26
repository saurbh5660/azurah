package com.live.azurah.util

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.LinearLayout
import com.live.azurah.databinding.LayoutLeagueCardBinding
import com.live.azurah.model.LeagueTier
import java.text.NumberFormat
import java.util.Locale

object LeagueCardBinder {
    fun bind(
        binding: LayoutLeagueCardBinding,
        league: LeagueTier,
        currentPoints: Int,
        daysLeft: Int,
        peopleCount: Int = 30,
        movingUp: Boolean = false,
        movingUpTo: String? = null,
        isTopLeague: Boolean = league.nextLeague() == null,
        pointsToNextOverride: Int? = null,
        progressPercentOverride: Int? = null,
        onHowLeaguesWorkClick: () -> Unit
    ) {
        val numberFormatter = NumberFormat.getNumberInstance(Locale.US)
        val accentColor = Color.parseColor(league.accentColorHex)
        val next = if (isTopLeague) null else league.nextLeague()

        with(binding) {
            ivLeagueBadge.setImageResource(league.iconRes)
            tvLeagueStep.text = "LEAGUE ${league.leagueNumber} OF 6"
            tvLeagueStep.setTextColor(accentColor)
            tvLeagueTitle.text = "${league.displayName} League"
            tvDaysLeft.text = "$daysLeft ${if (daysLeft == 1) "day" else "days"} left"
            tvPeopleCount.text = "$peopleCount ${if (peopleCount == 1) "person" else "people"}"

            if (next != null) {
                llNextLeague.visibility = View.VISIBLE
                ivNextLeagueBadge.setImageResource(next.iconRes)
                tvNextLeagueName.text = next.displayName
                tvNextLeagueName.setTextColor(Color.parseColor(next.accentColorHex))

                val targetPoints = if (pointsToNextOverride != null && pointsToNextOverride > 0) {
                    currentPoints + pointsToNextOverride
                } else {
                    league.nextTargetPoints
                }

                tvPointsTargetLabel.text = "Points to reach ${next.displayName} League"
                tvPointsProgress.text =
                    "${numberFormatter.format(currentPoints)} / ${numberFormatter.format(targetPoints)}"

                llProgressTrack.visibility = View.VISIBLE
                val percent = progressPercentOverride?.coerceIn(4, 100) ?: if (targetPoints > 0) {
                    ((currentPoints.toFloat() / targetPoints) * 100f).toInt().coerceIn(4, 100)
                } else {
                    100
                }
                (vProgressFill.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                    lp.weight = percent.toFloat()
                    vProgressFill.layoutParams = lp
                }
                val radius = 100f * root.resources.displayMetrics.density
                vProgressFill.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radius
                    setColor(accentColor)
                }

                if (movingUp || currentPoints >= targetPoints) {
                    val targetName = movingUpTo?.takeIf { it.isNotBlank() } ?: next.displayName
                    llMoveUpBanner.visibility = View.VISIBLE
                    tvMoveUpText.text = "You will move up to $targetName on Monday"
                    tvLeagueFooterHint.visibility = View.GONE
                } else {
                    llMoveUpBanner.visibility = View.GONE
                    tvLeagueFooterHint.visibility = View.VISIBLE
                    tvLeagueFooterHint.text = "Every Quest moves you closer."
                }
            } else {
                llNextLeague.visibility = View.GONE
                llProgressTrack.visibility = View.GONE
                llMoveUpBanner.visibility = View.GONE
                tvPointsTargetLabel.text = "You are in the top league"
                tvPointsProgress.text = "${numberFormatter.format(currentPoints)} points"
                tvLeagueFooterHint.visibility = View.VISIBLE
                tvLeagueFooterHint.text =
                    "You have reached the top. Keep climbing your weekly group for bonus points."
            }

            llHowLeaguesWork.setOnClickListener {
                onHowLeaguesWorkClick()
            }
        }
    }
}
