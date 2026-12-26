package com.live.azurah.activity

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.live.azurah.R
import com.live.azurah.adapter.ReferFriendAdapter
import com.live.azurah.databinding.ActivityReferralBinding
import com.live.azurah.model.ReferralRewardResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.util.getPreference
import com.live.azurah.util.gone
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.util.visible
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ReferralActivity : AppCompatActivity() {
    private lateinit var binding: ActivityReferralBinding
    private val viewModel by viewModels<CommonViewModel>()
    private var blockAdapter: ReferFriendAdapter? = null
    private var blockList = ArrayList<ReferralRewardResponse.Body.Referral>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityReferralBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = Color.parseColor("#04396B")
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            binding.toolbar.updatePadding(
                top = systemBars.top + (8 * resources.displayMetrics.density).toInt()
            )
            view.updatePadding(
                left = systemBars.left,
                bottom = systemBars.bottom,
                right = systemBars.right,
                top = 0
            )
            insets
        }

        setupHowItWorksFormatting()
        getReferral()

        binding.tvCopy.setOnClickListener {
            copyToClipboard(binding.tvReferralCode.text.toString(), "Copied to clipboard!")
        }

        binding.llInviteLink.setOnClickListener {
            val code = binding.tvReferralCode.text.toString()
            if (code.isNotBlank()) {
                copyToClipboard("https://azrius.app/i/$code", "Invite link copied!")
            }
        }

        binding.backIcon.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnShareLink.setOnClickListener {
            val userName = getPreference("username", "")

            val shareLink = buildString {
                append("$userName invited you to join Azrius.\n")
                append("Azrius is a Christian social media platform where you can grow in faith, find community, join Bible Quests, share prayer requests, and explore uplifting content.\n")
                append("Download the app to get started.\n")
                append("https://app.azrius.co.uk/common_api/deepLinking/referral?referral_code=${binding.tvReferralCode.text}")
            }

            val shareIntent = Intent(Intent.ACTION_SEND)
            shareIntent.type = "text/plain"
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Invite via Referral Code")
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareLink)
            startActivity(Intent.createChooser(shareIntent, "Share Referral Code via"))
        }
    }

    private fun setupHowItWorksFormatting() {
        binding.tvStep1Text.text = HtmlCompat.fromHtml(
            "Share your <b>invite code or link</b> with friends.",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )
        binding.tvStep2Text.text = HtmlCompat.fromHtml(
            "They download Azrius and <b>enter your code</b> when they sign up.",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )
        binding.tvStep3Text.text = HtmlCompat.fromHtml(
            "Your count updates on its own as each friend joins.",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )
        binding.tvStep4Text.text = HtmlCompat.fromHtml(
            "Invite <b>2 friends</b> for your first Streak Protect, and <b>5 friends within 10 days</b> for the second.",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )
    }

    private fun copyToClipboard(text: String, message: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("label", text)
        clipboard.setPrimaryClip(clip)
        showCustomSnackbar(this, binding.root, message)
    }

    private fun getReferral() {
        viewModel.getMyReferralCode(this).observe(this) { value ->
            when (value.status) {
                Status.SUCCESS -> {
                    LoaderDialog.dismiss()
                    when (value.data) {
                        is ReferralRewardResponse -> {
                            val res = value.data.body
                            val code = res?.myReferralCode ?: ""
                            binding.tvReferralCode.text = code
                            binding.tvInviteLink.text = "azrius.app/i/$code"

                            blockList.clear()
                            blockList.addAll(res?.referralList ?: ArrayList())
                            blockAdapter = ReferFriendAdapter(this, blockList)
                            binding.rvBlock.adapter = blockAdapter

                            val joinedCount = blockList.size
                            binding.tvJoinedCount.text = "$joinedCount joined"

                            if (blockList.isNotEmpty()) {
                                binding.llNoFriends.gone()
                                binding.rvBlock.visible()
                            } else {
                                binding.llNoFriends.visible()
                                binding.rvBlock.gone()
                            }

                            val target = (res?.targetReferrals ?: 5).coerceAtLeast(1)
                            val current = (res?.totalReferrals ?: joinedCount).coerceAtLeast(0)
                            val daysLeft = (res?.daysLeft ?: 0).coerceAtLeast(0)

                            renderProgressState(current, target, daysLeft)
                        }
                    }
                }

                Status.LOADING -> {
                    LoaderDialog.show(this)
                }

                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    showCustomSnackbar(this, binding.root, value.message.toString())
                }
            }
        }
    }

    private fun renderProgressState(current: Int, target: Int, daysLeft: Int) {
        val goalReached = current >= target

        // Hero badge
        if (goalReached) {
            binding.llDaysLeftBadge.setBackgroundResource(R.drawable.bg_referral_days_pill)
            binding.ivDaysLeftIcon.setColorFilter(Color.parseColor("#15803D"))
            binding.tvDaysLeft.setTextColor(Color.parseColor("#15803D"))
            binding.tvDaysLeft.text = "Goal reached"
            binding.cardYouDidIt.visible()
            binding.tvShareBtnText.text = "Invite more friends"
        } else {
            binding.llDaysLeftBadge.setBackgroundResource(R.drawable.bg_referral_days_pill_amber)
            binding.ivDaysLeftIcon.setColorFilter(Color.parseColor("#92400E"))
            binding.tvDaysLeft.setTextColor(Color.parseColor("#92400E"))
            binding.tvDaysLeft.text = if (daysLeft == 1) "1 day left" else "$daysLeft days left"
            binding.cardYouDidIt.gone()
            binding.tvShareBtnText.text = getString(R.string.share_invite_link)
        }

        // Progress count & bar
        binding.tvFriendsJoinedCount.text = current.toString()
        binding.tvFriendsJoinedGoal.text = " of $target"
        binding.tvFriendsJoinedCount.setTextColor(
            Color.parseColor(if (goalReached) "#16A34A" else "#0068A5")
        )

        val weight = ((current.toFloat() / target) * 100f).coerceIn(2f, 100f)
        (binding.vReferralProgressFill.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
            lp.weight = weight
            binding.vReferralProgressFill.layoutParams = lp
        }
        binding.vReferralProgressFill.setBackgroundResource(
            if (goalReached) R.drawable.bg_referral_progress_fill_green else R.drawable.bg_referral_progress_fill
        )

        // Milestone ticks
        binding.vMilestone2Tick.setBackgroundColor(
            Color.parseColor(if (current >= 2) "#F59E0B" else "#E2E8F0")
        )
        if (goalReached) {
            binding.vMilestone5Tick.visible()
        } else {
            binding.vMilestone5Tick.gone()
        }

        // Progress summary text
        binding.tvProgressSummary.text = when {
            current <= 0 -> "Your 10 day challenge has started. Invite 2 friends to earn your first Streak Protect."
            current == 1 -> "Great start. Invite 1 more friend to earn your first Streak Protect."
            current == 2 -> "Your first Streak Protect is in. Invite 3 more friends to earn the second one."
            current < target - 1 -> "Over halfway there. Invite ${target - current} more friends to earn your second Streak Protect."
            current == target - 1 -> "So close. Just 1 more friend and your second Streak Protect is yours."
            else -> "Amazing work. All $target friends joined and both Streak Protects are yours."
        }

        // Reward 1 (2 friends)
        if (current >= 2) {
            binding.ivReward1Icon.setImageResource(R.drawable.ic_referral_shield_flame)
            binding.tvReward1Status.setBackgroundResource(R.drawable.bg_referral_added_pill)
            binding.tvReward1Status.setTextColor(ContextCompat.getColor(this, R.color.white))
            binding.tvReward1Status.text = "✓ Added"
        } else {
            binding.ivReward1Icon.setImageResource(R.drawable.ic_referral_shield_grey)
            binding.tvReward1Status.setBackgroundResource(R.drawable.bg_referral_invite_more_pill)
            binding.tvReward1Status.setTextColor(Color.parseColor("#0068A5"))
            binding.tvReward1Status.text = "Invite ${2 - current} more"
        }

        // Reward 2 (5 friends)
        if (current >= target) {
            binding.ivReward2Icon.setImageResource(R.drawable.ic_referral_shield_flame)
            binding.tvReward2Status.setBackgroundResource(R.drawable.bg_referral_added_pill)
            binding.tvReward2Status.setTextColor(ContextCompat.getColor(this, R.color.white))
            binding.tvReward2Status.text = "✓ Added"
        } else {
            binding.ivReward2Icon.setImageResource(R.drawable.ic_referral_shield_grey)
            binding.tvReward2Status.setBackgroundResource(R.drawable.bg_referral_invite_more_pill)
            binding.tvReward2Status.setTextColor(Color.parseColor("#0068A5"))
            binding.tvReward2Status.text = "Invite ${target - current} more"
        }
    }
}
