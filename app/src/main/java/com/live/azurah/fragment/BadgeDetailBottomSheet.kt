package com.live.azurah.fragment

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.DrawableRes
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.live.azurah.R
import com.live.azurah.databinding.BottomSheetBadgeDetailBinding

class BadgeDetailBottomSheet : BottomSheetDialogFragment() {
    private var _binding: BottomSheetBadgeDetailBinding? = null
    private val binding get() = _binding!!

    enum class BadgeType {
        BEGINNER,
        SEED,
        ROOTED,
        GROWING,
        STRONG,
        FLOURISHING,
        FRUITFUL,
        FAITHFUL;

        companion object {
            fun fromLevelName(levelName: String?): BadgeType {
                val normalized = levelName?.trim()?.lowercase().orEmpty()
                return when {
                    normalized.contains("seed") || normalized.contains("beginner") -> SEED
                    normalized.contains("rooted") -> ROOTED
                    normalized.contains("growing") -> GROWING
                    normalized.contains("flourish") || normalized.contains("strong") -> FLOURISHING
                    normalized.contains("fruitful") -> FRUITFUL
                    normalized.contains("faithful") -> FAITHFUL
                    else -> runCatching { valueOf(levelName?.uppercase() ?: "SEED") }.getOrDefault(SEED)
                }
            }
        }
    }

    override fun getTheme(): Int = R.style.CustomBottomSheetDialogTheme

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetBadgeDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return BottomSheetDialog(requireContext(), theme).apply {
            setOnShowListener { dialog ->
                val bottomSheet = (dialog as BottomSheetDialog)
                    .findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
                bottomSheet?.setBackgroundResource(android.R.color.transparent)
                bottomSheet?.let {
                    val behavior = BottomSheetBehavior.from(it)
                    behavior.state = BottomSheetBehavior.STATE_EXPANDED
                    behavior.skipCollapsed = true
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindBadge(resolveBadgeType())
        binding.tvClose.setOnClickListener { dismiss() }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            root.updatePadding(bottom = systemBars.bottom)
            insets
        }
    }

    private fun resolveBadgeType(): BadgeType {
        val name = arguments?.getString(ARG_BADGE) ?: BadgeType.SEED.name
        return BadgeType.fromLevelName(name)
    }

    private fun bindBadge(type: BadgeType) {
        val content = contentFor(type)
        binding.ivBadgeIcon.setImageResource(content.iconRes)
        binding.tvBadgeTitle.text = content.title
        binding.tvBadgeSubtitle.text = content.subtitle
        binding.tvCongrats.text = content.congrats
        binding.tvMeans.text = content.means
        binding.tvInsight.text = content.insight
        binding.scriptureSection.isVisible = content.scriptureQuote != null
        if (content.scriptureQuote != null) {
            binding.tvScriptureQuote.text = content.scriptureQuote
            binding.tvScriptureRef.isVisible = !content.scriptureRef.isNullOrBlank()
            binding.tvScriptureRef.text = content.scriptureRef.orEmpty()
        }
    }

    private fun contentFor(type: BadgeType): BadgeContent = when (type) {
        BadgeType.BEGINNER, BadgeType.SEED -> BadgeContent(
            iconRes = R.drawable.seed1,
            title = "Seed",
            subtitle = "DAY 1",
            congrats = "Congratulations! You've unlocked the Seed badge.",
            means = "Every time you spend time in God's Word or prayer, a seed is planted that can grow into something greater.",
            insight = "Jesus taught that God's Word is like a seed planted in our hearts. Even the smallest beginning has the potential to bear great fruit.",
            scriptureQuote = "“The seed is the word of God.”",
            scriptureRef = "LUKE 8:11 (NIV)"
        )
        BadgeType.ROOTED -> BadgeContent(
            iconRes = R.drawable.rooted1,
            title = "Rooted",
            subtitle = "30-DAY STREAK",
            congrats = "Congratulations! You've unlocked the Rooted badge.",
            means = "Just as roots anchor a plant firmly in the ground, spending regular time with God strengthens your foundation and establishes your faith.",
            insight = "The Bible teaches that believers should be rooted and built up in Christ, becoming more firmly established with each passing day.",
            scriptureQuote = "“Rooted and built up in him, strengthened in the faith as you were taught.”",
            scriptureRef = "COLOSSIANS 2:7 (NIV)"
        )
        BadgeType.GROWING -> BadgeContent(
            iconRes = R.drawable.growing1,
            title = "Growing",
            subtitle = "60-DAY STREAK",
            congrats = "Congratulations! You've unlocked the Growing badge.",
            means = "Growth takes time, but every step forward matters. Your relationship with God is actively developing through your daily habits.",
            insight = "Scripture calls believers to grow in their knowledge of Jesus. Faith that is exercised daily becomes stronger and more fruitful.",
            scriptureQuote = "“Grow in the grace and knowledge of our Lord and Savior Jesus Christ.”",
            scriptureRef = "2 PETER 3:18 (NIV)"
        )
        BadgeType.STRONG, BadgeType.FLOURISHING -> BadgeContent(
            iconRes = R.drawable.flourshing1,
            title = "Flourishing",
            subtitle = "90-DAY STREAK",
            congrats = "Congratulations! You've unlocked the Flourishing badge.",
            means = "Like a tree planted by water, your life is being strengthened and sustained. Your faith has become a flourishing part of your daily life.",
            insight = "The Bible describes the righteous as trees that flourish when rooted in God's courts.",
            scriptureQuote = "“The righteous will flourish like a palm tree, they will grow like a cedar of Lebanon.”",
            scriptureRef = "PSALM 92:12 (NIV)"
        )
        BadgeType.FRUITFUL -> BadgeContent(
            iconRes = R.drawable.fruitful1,
            title = "Fruitful",
            subtitle = "180-DAY STREAK",
            congrats = "Congratulations! You've unlocked the Fruitful badge.",
            means = "Abiding daily in Christ produces lasting spiritual fruit in your character, prayers, and walk with God.",
            insight = "Jesus reminds us that remaining connected to Him is the true source of a fruitful life.",
            scriptureQuote = "“I am the vine; you are the branches. If you remain in me and I in you, you will bear much fruit.”",
            scriptureRef = "JOHN 15:5 (NIV)"
        )
        BadgeType.FAITHFUL -> BadgeContent(
            iconRes = R.drawable.faithful1,
            title = "Faithful",
            subtitle = "365-DAY STREAK",
            congrats = "Congratulations! You've unlocked the Faithful badge.",
            means = "A full year of steadfast devotion reflects a heart committed to walking faithfully with God through every season.",
            insight = "Scripture honours perseverance and faithfulness, promising the crown of life to those who remain steadfast.",
            scriptureQuote = "“Be faithful, even to the point of death, and I will give you life as your victor's crown.”",
            scriptureRef = "REVELATION 2:10 (NIV)"
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private data class BadgeContent(
        @DrawableRes val iconRes: Int,
        val title: String,
        val subtitle: String,
        val congrats: String,
        val means: String,
        val insight: String,
        val scriptureQuote: String?,
        val scriptureRef: String?
    )

    companion object {
        private const val ARG_BADGE = "badge_type"

        fun newInstance(type: BadgeType): BadgeDetailBottomSheet {
            return BadgeDetailBottomSheet().apply {
                arguments = Bundle().apply { putString(ARG_BADGE, type.name) }
            }
        }
    }
}
