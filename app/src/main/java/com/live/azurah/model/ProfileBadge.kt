package com.live.azurah.model

import androidx.annotation.DrawableRes
import com.live.azurah.R
import java.io.Serializable

data class ProfileBadge(
    val title: String,
    val subtitle: String,
    @DrawableRes val iconRes: Int
) : Serializable

object ProfileBadgesData {
    val streakBadges: List<ProfileBadge> = listOf(
        ProfileBadge(title = "Seed", subtitle = "Day 1", iconRes = R.drawable.seed1),
        ProfileBadge(title = "Rooted", subtitle = "30 days", iconRes = R.drawable.rooted1),
        ProfileBadge(title = "Growing", subtitle = "60 days", iconRes = R.drawable.growing1),
        ProfileBadge(title = "Flourishing", subtitle = "90 days", iconRes = R.drawable.flourshing1),
        ProfileBadge(title = "Fruitful", subtitle = "180 days", iconRes = R.drawable.fruitful1),
        ProfileBadge(title = "Faithful", subtitle = "365 days", iconRes = R.drawable.faithful1)
    )

    val leagueBadges: List<ProfileBadge> = listOf(
        ProfileBadge(title = "Spark", subtitle = "League 1", iconRes = R.drawable.spark1),
        ProfileBadge(title = "Glow", subtitle = "League 2", iconRes = R.drawable.glow1),
        ProfileBadge(title = "Shine", subtitle = "League 3", iconRes = R.drawable.shine1),
        ProfileBadge(title = "Beam", subtitle = "League 4", iconRes = R.drawable.beam1),
        ProfileBadge(title = "Blaze", subtitle = "League 5", iconRes = R.drawable.blaze1),
        ProfileBadge(title = "Radiant", subtitle = "League 6", iconRes = R.drawable.radiant1)
    )

    @DrawableRes
    fun streakIconFor(key: String?, name: String?): Int {
        return when ((key ?: name).orEmpty().trim().lowercase()) {
            "seed" -> R.drawable.seed1
            "rooted" -> R.drawable.rooted1
            "growing" -> R.drawable.growing1
            "flourishing" -> R.drawable.flourshing1
            "fruitful" -> R.drawable.fruitful1
            "faithful" -> R.drawable.faithful1
            else -> R.drawable.seed1
        }
    }

    @DrawableRes
    fun leagueIconFor(key: String?, name: String?): Int {
        return when ((key ?: name).orEmpty().trim().lowercase()) {
            "spark" -> R.drawable.spark1
            "glow" -> R.drawable.glow1
            "shine" -> R.drawable.shine1
            "beam" -> R.drawable.beam1
            "blaze" -> R.drawable.blaze1
            "radiant" -> R.drawable.radiant1
            else -> R.drawable.spark1
        }
    }

    fun achievedStreakBadges(badges: ProfileResponse.Body.Badges?): ArrayList<ProfileBadge> {
        val items = badges?.streaks?.items.orEmpty()
            .filterNotNull()
            .filter { it.achieved == true }
            .map { item ->
                ProfileBadge(
                    title = item.name.orEmpty(),
                    subtitle = item.label.orEmpty(),
                    iconRes = streakIconFor(item.key, item.name)
                )
            }
        return ArrayList(items)
    }

    fun achievedLeagueBadges(badges: ProfileResponse.Body.Badges?): ArrayList<ProfileBadge> {
        val items = badges?.leagues?.items.orEmpty()
            .filterNotNull()
            .filter { it.achieved == true }
            .map { item ->
                ProfileBadge(
                    title = item.name.orEmpty(),
                    subtitle = item.label.orEmpty(),
                    iconRes = leagueIconFor(item.key, item.name)
                )
            }
        return ArrayList(items)
    }
}
