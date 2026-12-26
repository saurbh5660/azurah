package com.live.azurah.fragment

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.live.azurah.R
import com.live.azurah.activity.HowLeaguesWorkActivity
import com.live.azurah.adapter.GroupLeaderboardAdapter
import com.live.azurah.databinding.FragmentLeaderboardTop100Binding
import com.live.azurah.model.GroupLeaderboardRow
import com.live.azurah.model.LeagueLeaderboardResponse
import com.live.azurah.model.LeagueTier
import com.live.azurah.model.WeekResultResponse
import com.live.azurah.model.buildLeagueRankingRows
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.util.LeagueCardBinder
import com.live.azurah.util.WeekResultDialog
import com.live.azurah.util.gone
import com.live.azurah.util.savePreference
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.util.visible
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.text.NumberFormat
import java.util.Locale

@AndroidEntryPoint
class LeaderboardTop100Fragment : Fragment() {
    private var _binding: FragmentLeaderboardTop100Binding? = null
    private val binding get() = _binding!!
    private val viewModel by viewModels<CommonViewModel>()
    private val numberFormatter = NumberFormat.getNumberInstance(Locale.US)
    private var weekResultChecked = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLeaderboardTop100Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Never show "Try free" upsell; show Go Premium only when is_premium is false from API
        binding.tvGoPremium.gone()
        binding.tvTryFree.gone()
        binding.tvGoPremium.setOnClickListener {
            openLeaguePremiumSheet()
        }

        binding.rvTop100.layoutManager = LinearLayoutManager(requireContext())

        binding.btnStartTodaysQuest.setOnClickListener {
            requireActivity().finish()
        }

        binding.btnTurnOnLeaderboard.setOnClickListener {
            turnOnLeaderboard()
        }

        fetchLeagueLeaderboard()
        checkWeekResultPopup()
    }

    private fun fetchLeagueLeaderboard() {
        viewModel.getLeagueLeaderboard(requireActivity()).observe(viewLifecycleOwner) { resource ->
            when (resource.status) {
                Status.SUCCESS -> {
                    LoaderDialog.dismiss()
                    if (resource.data is LeagueLeaderboardResponse) {
                        resource.data.body?.let { renderLeaderboardState(it) }
                    }
                }

                Status.LOADING -> {
                    LoaderDialog.show(requireActivity())
                }

                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    showCustomSnackbar(
                        requireActivity(),
                        binding.root,
                        resource.message ?: "Failed to load leaderboard"
                    )
                }
            }
        }
    }

    private fun checkWeekResultPopup() {
        if (weekResultChecked) return
        weekResultChecked = true
        viewModel.getLeagueWeekResult(requireActivity()).observe(viewLifecycleOwner) { resource ->
            if (resource.status == Status.SUCCESS && resource.data is WeekResultResponse) {
                val result = resource.data.body ?: return@observe
                if (result.hasResult == true) {
                    WeekResultDialog.show(requireContext(), result) { isMissed ->
                        if (isMissed) {
                            requireActivity().finish()
                        } else {
                            fetchLeagueLeaderboard()
                        }
                    }
                    viewModel.markLeagueWeekResultSeen(requireActivity()).observe(viewLifecycleOwner) {}
                }
            }
        }
    }

    private fun turnOnLeaderboard() {
        val map = hashMapOf("is_show_me_on_leaderboard" to "1")
        viewModel.updateNotification(map, requireActivity()).observe(viewLifecycleOwner) { resource ->
            when (resource.status) {
                Status.SUCCESS -> {
                    LoaderDialog.dismiss()
                    savePreference("is_show_me_on_leaderboard", "1")
                    fetchLeagueLeaderboard()
                }

                Status.LOADING -> {
                    LoaderDialog.show(requireActivity())
                }

                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    showCustomSnackbar(
                        requireActivity(),
                        binding.root,
                        resource.message ?: "Failed to turn on leaderboard"
                    )
                }
            }
        }
    }

    private fun renderLeaderboardState(body: LeagueLeaderboardResponse.Body) {
        val state = body.state?.lowercase(Locale.US) ?: "active"

        // Show Go Premium pill when is_premium is false; never show "Try free"
        if (body.isPremium != true) {
            binding.tvGoPremium.visible()
        } else {
            binding.tvGoPremium.gone()
        }
        binding.tvTryFree.gone()

        if (state == "off") {
            binding.cardTurnedOff.visible()
            binding.leagueCard.root.gone()
            binding.cardJoinRace.gone()
            binding.cardYourWeek.gone()
            binding.llYourGroupSection.gone()
            return
        }

        binding.cardTurnedOff.gone()
        binding.leagueCard.root.visible()
        binding.cardYourWeek.visible()

        val leagueInfo = body.league
        val leagueTier = LeagueTier.fromKey(leagueInfo?.key)
            .takeIf { !leagueInfo?.key.isNullOrBlank() }
            ?: LeagueTier.fromNumber(leagueInfo?.level ?: 1)

        val isMovingUp = leagueInfo?.movingUp == true || body.movingUp == true
        val movingUpTo = leagueInfo?.resolvedMovingUpTo() ?: body.resolvedMovingUpTo()

        LeagueCardBinder.bind(
            binding = binding.leagueCard,
            league = leagueTier,
            currentPoints = leagueInfo?.totalPoints ?: 0,
            daysLeft = body.week?.daysLeft ?: 0,
            peopleCount = body.group?.memberCount ?: body.rankings?.size ?: 0,
            movingUp = isMovingUp,
            movingUpTo = movingUpTo,
            isTopLeague = leagueInfo?.isTopLeague == true || leagueTier.nextLeague() == null,
            pointsToNextOverride = leagueInfo?.pointsToNext,
            progressPercentOverride = leagueInfo?.progressPercent
        ) {
            openHowLeaguesWork(leagueTier)
        }

        bindMyWeek(body, isNotJoined = state == "not_joined")

        if (state == "not_joined") {
            binding.cardJoinRace.visible()
            binding.llYourGroupSection.gone()
        } else {
            binding.cardJoinRace.gone()
            binding.llYourGroupSection.visible()
            bindBonusPrizes(body.bonusPrizes)
            bindRankings(body.rankings.orEmpty())
        }
    }

    private fun bindMyWeek(body: LeagueLeaderboardResponse.Body, isNotJoined: Boolean) {
        val myWeek = body.myWeek
        binding.tvWeeklyPoints.text = numberFormatter.format(myWeek?.totalPoints ?: 0)

        val dayCircles: List<Triple<FrameLayout, ImageView, TextView>> = listOf(
            Triple(binding.dayCircle0, binding.dayCheck0, binding.dayLabel0),
            Triple(binding.dayCircle1, binding.dayCheck1, binding.dayLabel1),
            Triple(binding.dayCircle2, binding.dayCheck2, binding.dayLabel2),
            Triple(binding.dayCircle3, binding.dayCheck3, binding.dayLabel3),
            Triple(binding.dayCircle4, binding.dayCheck4, binding.dayLabel4),
            Triple(binding.dayCircle5, binding.dayCheck5, binding.dayLabel5),
            Triple(binding.dayCircle6, binding.dayCheck6, binding.dayLabel6)
        )

        val defaultLabels = listOf("M", "T", "W", "T", "F", "S", "S")
        val days = myWeek?.days.orEmpty()
        val boldFont = ResourcesCompat.getFont(requireContext(), R.font.source_sans_3_bold)
        val semiboldFont = ResourcesCompat.getFont(requireContext(), R.font.source_sans_3_semibold)
        val blueColor = ContextCompat.getColor(requireContext(), R.color.blue)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.light_black)

        dayCircles.forEachIndexed { index, (circle, check, label) ->
            val day = days.getOrNull(index)
            label.text = day?.label ?: defaultLabels[index]
            val completed = day?.isCompleted == true
            val isToday = day?.isToday == true

            when {
                completed -> {
                    circle.setBackgroundResource(R.drawable.bg_leaderboard_day_done)
                    check.visible()
                    label.setTextColor(blueColor)
                    label.typeface = boldFont
                }

                isToday -> {
                    circle.setBackgroundResource(R.drawable.bg_leaderboard_day_today)
                    check.gone()
                    label.setTextColor(blueColor)
                    label.typeface = boldFont
                }

                else -> {
                    circle.setBackgroundResource(R.drawable.bg_leaderboard_day_dashed)
                    check.gone()
                    label.setTextColor(mutedColor)
                    label.typeface = semiboldFont
                }
            }
        }

        val quests = myWeek?.quests
        val perDay = quests?.pointsPerDay ?: 500
        if (isNotJoined) {
            binding.tvNotJoinedHint.visible()
            binding.tvNotJoinedHint.text = "Each Quest adds ${numberFormatter.format(perDay)} points."
            binding.llQuestsRow.gone()
            binding.vQuestQuizDivider.gone()
            binding.llDailyQuizRow.gone()
        } else {
            binding.tvNotJoinedHint.gone()
            binding.llQuestsRow.visible()
            val questDays = quests?.days ?: 0
            val questPoints = quests?.points ?: 0
            binding.tvQuestsBreakdown.text =
                "$questDays ${if (questDays == 1) "day" else "days"} × ${numberFormatter.format(perDay)}"
            binding.tvQuestPoints.text = numberFormatter.format(questPoints)

            val quiz = myWeek?.quiz
            if (quiz != null) {
                binding.vQuestQuizDivider.visible()
                binding.llDailyQuizRow.visible()
                if (quiz.isLocked != true) {
                    binding.flDailyQuizIcon.backgroundTintList =
                        android.content.res.ColorStateList.valueOf(Color.parseColor("#E8F7EE"))
                    binding.ivDailyQuizIcon.setImageResource(R.drawable.ic_streak_check_white)
                    binding.ivDailyQuizIcon.setColorFilter(Color.parseColor("#15803D"))
                    val correct = quiz.correctAnswers ?: 0
                    val perfect = quiz.perfectDays ?: 0
                    binding.tvDailyQuizSubtitle.text =
                        "$correct correct ${if (correct == 1) "answer" else "answers"}, $perfect perfect ${if (perfect == 1) "day" else "days"}"
                    binding.tvDailyQuizPoints.visible()
                    binding.tvDailyQuizPoints.text = numberFormatter.format(quiz.points ?: 0)
                    binding.tvTryFree.gone()
                    binding.llDailyQuizRow.setOnClickListener(null)
                } else {
                    // Locked for non-premium users: show locked state without "Try free" button
                    binding.flDailyQuizIcon.backgroundTintList =
                        android.content.res.ColorStateList.valueOf(Color.parseColor("#FEF6E6"))
                    binding.ivDailyQuizIcon.setImageResource(R.drawable.badges_ic_lock)
                    binding.ivDailyQuizIcon.setColorFilter(Color.parseColor("#B45309"))
                    binding.tvDailyQuizSubtitle.text = "Premium · up to +500 a day"
                    binding.tvDailyQuizPoints.gone()
                    binding.tvTryFree.gone()
                    binding.llDailyQuizRow.setOnClickListener {
                        openLeaguePremiumSheet()
                    }
                }
            } else {
                binding.vQuestQuizDivider.gone()
                binding.llDailyQuizRow.gone()
            }
        }
    }

    private fun bindBonusPrizes(prizes: List<LeagueLeaderboardResponse.BonusPrize>?) {
        prizes?.forEach { prize ->
            val text = "+${numberFormatter.format(prize.points ?: 0)}"
            when (prize.rank) {
                1 -> binding.tvBonus1.text = text
                2 -> binding.tvBonus2.text = text
                3 -> binding.tvBonus3.text = text
            }
        }
    }

    private fun bindRankings(rankings: List<LeagueLeaderboardResponse.RankingItem>) {
        binding.rvTop100.adapter = GroupLeaderboardAdapter(buildLeagueRankingRows(rankings))
    }

    private fun openLeaguePremiumSheet() {
        val sheet = LeaguePremiumBottomSheet()
        sheet.onSubscriptionActivated = {
            fetchLeagueLeaderboard()
        }
        sheet.show(childFragmentManager, "LeaguePremiumBottomSheet")
    }

    private fun openHowLeaguesWork(currentLeague: LeagueTier) {
        val intent = Intent(requireContext(), HowLeaguesWorkActivity::class.java).apply {
            putExtra(HowLeaguesWorkActivity.EXTRA_CURRENT_LEAGUE, currentLeague.leagueNumber)
        }
        startActivity(intent)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
