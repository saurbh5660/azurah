package com.live.azurah.model

import androidx.annotation.DrawableRes
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import com.live.azurah.R

enum class LeagueTier(
    val leagueNumber: Int,
    val displayName: String,
    @DrawableRes val iconRes: Int,
    val accentColorHex: String,
    val nextTargetPoints: Int,
    val thresholdSubtitle: String
) {
    SPARK(
        leagueNumber = 1,
        displayName = "Spark",
        iconRes = R.drawable.spark1,
        accentColorHex = "#1E3A5F",
        nextTargetPoints = 5000,
        thresholdSubtitle = "Everyone starts here"
    ),
    GLOW(
        leagueNumber = 2,
        displayName = "Glow",
        iconRes = R.drawable.glow1,
        accentColorHex = "#0779B8",
        nextTargetPoints = 15000,
        thresholdSubtitle = "Reach 5,000 points"
    ),
    SHINE(
        leagueNumber = 3,
        displayName = "Shine",
        iconRes = R.drawable.shine1,
        accentColorHex = "#0D9488",
        nextTargetPoints = 30000,
        thresholdSubtitle = "Reach 15,000 points"
    ),
    BEAM(
        leagueNumber = 4,
        displayName = "Beam",
        iconRes = R.drawable.beam1,
        accentColorHex = "#16A34A",
        nextTargetPoints = 50000,
        thresholdSubtitle = "Reach 30,000 points"
    ),
    BLAZE(
        leagueNumber = 5,
        displayName = "Blaze",
        iconRes = R.drawable.blaze1,
        accentColorHex = "#D97706",
        nextTargetPoints = 80000,
        thresholdSubtitle = "Reach 50,000 points"
    ),
    RADIANT(
        leagueNumber = 6,
        displayName = "Radiant",
        iconRes = R.drawable.radiant1,
        accentColorHex = "#B45309",
        nextTargetPoints = 0,
        thresholdSubtitle = "Reach 80,000 points"
    );

    fun nextLeague(): LeagueTier? = entries.getOrNull(ordinal + 1)

    companion object {
        fun fromNumber(number: Int): LeagueTier =
            entries.firstOrNull { it.leagueNumber == number } ?: SPARK

        fun fromKey(key: String?): LeagueTier =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: SPARK
    }
}

sealed class GroupLeaderboardRow {
    data class Member(
        val rank: Int,
        val username: String,
        val points: Int,
        val avatarColorHex: String,
        val isCurrentUser: Boolean = false,
        val isChampion: Boolean = false,
        val isTied: Boolean = false,
        val imageUrl: String? = null
    ) : GroupLeaderboardRow()

    data class TiedGroup(
        val rank: Int,
        val title: String,
        val subtitle: String,
        val points: Int,
        val avatarColorHexes: List<String>
    ) : GroupLeaderboardRow()
}

data class LeagueLeaderboardResponse(
    @SerializedName("code") val code: Int? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("body") val body: Body? = null
) {
    data class Body(
        @SerializedName("state") val state: String? = null,
        @SerializedName("is_premium") val isPremium: Boolean? = null,
        @SerializedName("week") val week: WeekInfo? = null,
        @SerializedName("league") val league: LeagueInfo? = null,
        @SerializedName("moving_up") val movingUp: Boolean? = null,
        @SerializedName("moving_up_to") val movingUpTo: JsonElement? = null,
        @SerializedName("my_week") val myWeek: MyWeek? = null,
        @SerializedName("bonus_prizes") val bonusPrizes: List<BonusPrize>? = null,
        @SerializedName("group") val group: GroupInfo? = null,
        @SerializedName("rankings") val rankings: List<RankingItem>? = null,
        @SerializedName("my_rank") val myRank: Int? = null,
        @SerializedName("my_is_tied") val myIsTied: Boolean? = null
    ) {
        fun resolvedMovingUpTo(): String? = extractLeagueName(movingUpTo)
    }

    data class WeekInfo(
        @SerializedName("week_start_date") val weekStartDate: String? = null,
        @SerializedName("week_end_date") val weekEndDate: String? = null,
        @SerializedName("days_left") val daysLeft: Int? = null
    )

    data class LeagueInfo(
        @SerializedName("level") val level: Int? = null,
        @SerializedName("key") val key: String? = null,
        @SerializedName("name") val name: String? = null,
        @SerializedName("total_leagues") val totalLeagues: Int? = null,
        @SerializedName("total_points") val totalPoints: Int? = null,
        @SerializedName("next_league") val nextLeague: JsonElement? = null,
        @SerializedName("points_to_next") val pointsToNext: Int? = null,
        @SerializedName("progress_percent") val progressPercent: Int? = null,
        @SerializedName("is_top_league") val isTopLeague: Boolean? = null,
        @SerializedName("moving_up") val movingUp: Boolean? = null,
        @SerializedName("moving_up_to") val movingUpTo: JsonElement? = null
    ) {
        fun resolvedNextLeagueName(): String? = extractLeagueName(nextLeague)
        fun resolvedMovingUpTo(): String? = extractLeagueName(movingUpTo)
    }

    data class MyWeek(
        @SerializedName("total_points") val totalPoints: Int? = null,
        @SerializedName("days") val days: List<DayItem>? = null,
        @SerializedName("quests") val quests: QuestStats? = null,
        @SerializedName("quiz") val quiz: QuizStats? = null,
        @SerializedName("consistency_bonus") val consistencyBonus: Int? = null
    )

    data class DayItem(
        @SerializedName("date") val date: String? = null,
        @SerializedName("label") val label: String? = null,
        @SerializedName("is_completed") val isCompleted: Boolean? = null,
        @SerializedName("is_today") val isToday: Boolean? = null
    )

    data class QuestStats(
        @SerializedName("days") val days: Int? = null,
        @SerializedName("points_per_day") val pointsPerDay: Int? = null,
        @SerializedName("points") val points: Int? = null
    )

    data class QuizStats(
        @SerializedName("is_locked") val isLocked: Boolean? = null,
        @SerializedName("points") val points: Int? = null,
        @SerializedName("correct_answers") val correctAnswers: Int? = null,
        @SerializedName("perfect_days") val perfectDays: Int? = null
    )

    data class BonusPrize(
        @SerializedName("rank") val rank: Int? = null,
        @SerializedName("points") val points: Int? = null
    )

    data class GroupInfo(
        @SerializedName("id") val id: Int? = null,
        @SerializedName("member_count") val memberCount: Int? = null
    )

    data class RankingItem(
        @SerializedName("rank") val rank: Int? = null,
        @SerializedName("is_tied") val isTied: Boolean? = null,
        @SerializedName("user_id") val userId: Int? = null,
        @SerializedName("user_name", alternate = ["username"]) val userName: String? = null,
        @SerializedName("first_name") val firstName: String? = null,
        @SerializedName("last_name") val lastName: String? = null,
        @SerializedName("user_image", alternate = ["image", "profile_image"]) val userImage: String? = null,
        @SerializedName("total_points") val totalPoints: Int? = null,
        @SerializedName("is_champion") val isChampion: Boolean? = null,
        @SerializedName("is_me") val isMe: Boolean? = null
    )
}

data class WeekResultResponse(
    @SerializedName("code") val code: Int? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("body") val body: Body? = null
) {
    data class Body(
        @SerializedName("has_result") val hasResult: Boolean? = null,
        @SerializedName("type") val type: String? = null,
        @SerializedName("is_premium") val isPremium: Boolean? = null,
        @SerializedName("finished_rank") val finishedRank: Int? = null,
        @SerializedName("group_size") val groupSize: Int? = null,
        @SerializedName("earned_points") val earnedPoints: Int? = null,
        @SerializedName("bonus_points") val bonusPoints: Int? = null,
        @SerializedName("total_points") val totalPoints: Int? = null,
        @SerializedName("quests_to_next") val questsToNext: Int? = null,
        @SerializedName("league") val league: LeagueLeaderboardResponse.LeagueInfo? = null,
        @SerializedName("previous_league") val previousLeague: LeagueLeaderboardResponse.LeagueInfo? = null
    )
}

data class HowItWorksResponse(
    @SerializedName("code") val code: Int? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("body") val body: Body? = null
) {
    data class Body(
        @SerializedName("leagues") val leagues: List<HowItWorksLeague>? = null,
        @SerializedName("weekly_bonus") val weeklyBonus: List<LeagueLeaderboardResponse.BonusPrize>? = null,
        @SerializedName("daily_quest_points") val dailyQuestPoints: Int? = null
    )

    data class HowItWorksLeague(
        @SerializedName("level") val level: Int? = null,
        @SerializedName("key") val key: String? = null,
        @SerializedName("name") val name: String? = null,
        @SerializedName("min_points") val minPoints: Int? = null,
        @SerializedName("is_current") val isCurrent: Boolean? = null
    )
}

private fun extractLeagueName(element: JsonElement?): String? {
    if (element == null || element.isJsonNull) return null
    if (element.isJsonPrimitive) return element.asString
    if (element.isJsonObject) {
        val obj = element.asJsonObject
        return obj.get("name")?.takeIf { !it.isJsonNull }?.asString
            ?: obj.get("key")?.takeIf { !it.isJsonNull }?.asString
    }
    return null
}

fun buildLeagueRankingRows(
    rankings: List<LeagueLeaderboardResponse.RankingItem>
): List<GroupLeaderboardRow> {
    val colors = listOf(
        "#0779B8",
        "#10B981",
        "#F97316",
        "#CBD5E1",
        "#4F8A6B",
        "#B47B56",
        "#6482B4",
        "#8B5CF6"
    )

    val lastRank = rankings.lastOrNull()?.rank
    val bottomTiedItems = if (lastRank != null) {
        rankings.filter { it.rank == lastRank }
    } else {
        emptyList()
    }
    val shouldFoldBottomTies =
        bottomTiedItems.size >= 2 &&
            bottomTiedItems.none { it.isMe == true } &&
            rankings.size > bottomTiedItems.size

    val mainItems = if (shouldFoldBottomTies) {
        rankings.dropLast(bottomTiedItems.size)
    } else {
        rankings
    }

    val rows = ArrayList<GroupLeaderboardRow>(mainItems.size + 1)
    mainItems.forEachIndexed { index, item ->
        val isMe = item.isMe == true
        val rawUsername = item.userName?.takeIf { it.isNotBlank() }.orEmpty()
        val fullName = listOfNotNull(item.firstName, item.lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val displayName = when {
            isMe -> "You"
            rawUsername.isNotBlank() -> if (rawUsername.startsWith("@")) rawUsername else "@$rawUsername"
            fullName.isNotBlank() -> fullName
            else -> "User ${item.userId ?: (index + 1)}"
        }

        rows.add(
            GroupLeaderboardRow.Member(
                rank = item.rank ?: (index + 1),
                username = displayName,
                points = item.totalPoints ?: 0,
                avatarColorHex = colors[index % colors.size],
                isCurrentUser = isMe,
                isChampion = item.isChampion == true,
                isTied = item.isTied == true,
                imageUrl = item.userImage?.takeIf { it.isNotBlank() && it != "null" }
            )
        )
    }

    if (shouldFoldBottomTies) {
        val firstTwoNames = bottomTiedItems.take(2).map { item ->
            val raw = item.userName?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(item.firstName, item.lastName).filter { it.isNotBlank() }.joinToString(" ")
            raw.removePrefix("@").ifBlank { "user_${item.userId ?: 0}" }
        }
        val remaining = bottomTiedItems.size - firstTwoNames.size
        val subtitle = if (remaining > 0) {
            "${firstTwoNames.joinToString(", ")} and $remaining more"
        } else {
            firstTwoNames.joinToString(", ")
        }
        rows.add(
            GroupLeaderboardRow.TiedGroup(
                rank = lastRank ?: (mainItems.size + 1),
                title = "${bottomTiedItems.size} people tied",
                subtitle = subtitle,
                points = bottomTiedItems.firstOrNull()?.totalPoints ?: 0,
                avatarColorHexes = bottomTiedItems.take(5).mapIndexed { idx, _ ->
                    colors[idx % colors.size]
                }
            )
        )
    }

    return rows
}

object GroupLeaderboardSampleData {
    val groupRows: List<GroupLeaderboardRow> = listOf(
        GroupLeaderboardRow.Member(1, "@grace_w", 5200, "#0779B8"),
        GroupLeaderboardRow.Member(2, "@david_k", 4840, "#10B981", isChampion = true),
        GroupLeaderboardRow.Member(3, "@ruth_a", 4520, "#F97316"),
        GroupLeaderboardRow.Member(4, "@noah_b", 4100, "#CBD5E1"),
        GroupLeaderboardRow.Member(5, "@abena_c", 3780, "#4F8A6B"),
        GroupLeaderboardRow.Member(6, "@elijah_j", 3500, "#0779B8"),
        GroupLeaderboardRow.Member(7, "@mercy_o", 3360, "#B47B56"),
        GroupLeaderboardRow.Member(8, "@samuel_t", 3200, "#CBD5E1", isTied = true),
        GroupLeaderboardRow.Member(8, "You", 3200, "#0779B8", isCurrentUser = true, isTied = true),
        GroupLeaderboardRow.Member(10, "@hope_m", 3040, "#6482B4"),
        GroupLeaderboardRow.Member(11, "@daniel_f", 2900, "#0779B8"),
        GroupLeaderboardRow.Member(12, "@lydia_k", 2700, "#CBD5E1"),
        GroupLeaderboardRow.Member(13, "@peter_n", 2580, "#F97316"),
        GroupLeaderboardRow.Member(14, "@anna_b", 2400, "#8B5CF6", isTied = true),
        GroupLeaderboardRow.Member(14, "@josiah_r", 2400, "#4F8A6B", isTied = true),
        GroupLeaderboardRow.Member(16, "@faith_e", 2240, "#CBD5E1"),
        GroupLeaderboardRow.Member(17, "@caleb_w", 2100, "#B47B56"),
        GroupLeaderboardRow.Member(18, "@rachel_m", 1960, "#4F8A6B"),
        GroupLeaderboardRow.Member(19, "@isaac_d", 1800, "#B96B78"),
        GroupLeaderboardRow.Member(20, "@sarah_l", 1660, "#CBD5E1"),
        GroupLeaderboardRow.Member(21, "@joel_p", 1600, "#0779B8"),
        GroupLeaderboardRow.Member(22, "@esther_k", 1300, "#10B981"),
        GroupLeaderboardRow.Member(23, "@mark_t", 1100, "#F97316"),
        GroupLeaderboardRow.Member(24, "@philip_a", 1040, "#CBD5E1"),
        GroupLeaderboardRow.Member(25, "@deborah_s", 860, "#4F8A6B"),
        GroupLeaderboardRow.TiedGroup(
            rank = 26,
            title = "5 people tied",
            subtitle = "aaron_l, naomi_w and 3 more",
            points = 800,
            avatarColorHexes = listOf("#0779B8", "#CBD5E1", "#F97316", "#8B5CF6", "#4F8A6B")
        )
    )
}
