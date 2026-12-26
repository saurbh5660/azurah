package com.live.azurah.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.R
import com.live.azurah.databinding.ItemBadgeCardBinding
import com.live.azurah.model.GrowthLevelsResponse

class BadgeAdapter(
    private val items: List<GrowthLevelsResponse.GrowthLevel>,
    private val onItemClick: (GrowthLevelsResponse.GrowthLevel) -> Unit
) : RecyclerView.Adapter<BadgeAdapter.ViewHolder>() {

    data class BadgeVisualMeta(
        val displayTitle: String,
        @DrawableRes val iconRes: Int,
        val defaultDays: Int,
        val scripture: String,
        val borderColorHex: String,
        val subtitleColorHex: String
    )

    companion object {
        private val DEFAULT_BADGES = listOf(
            BadgeVisualMeta(
                displayTitle = "Seed",
                iconRes = R.drawable.seed1,
                defaultDays = 1,
                scripture = "Luke 8:11",
                borderColorHex = "#C88A2E",
                subtitleColorHex = "#C87A18"
            ),
            BadgeVisualMeta(
                displayTitle = "Rooted",
                iconRes = R.drawable.rooted1,
                defaultDays = 30,
                scripture = "Colossians 2:7",
                borderColorHex = "#9FA8DA",
                subtitleColorHex = "#9BA8D8"
            ),
            BadgeVisualMeta(
                displayTitle = "Growing",
                iconRes = R.drawable.growing1,
                defaultDays = 60,
                scripture = "2 Peter 3:18",
                borderColorHex = "#A5B48B",
                subtitleColorHex = "#94A678"
            ),
            BadgeVisualMeta(
                displayTitle = "Flourishing",
                iconRes = R.drawable.flourshing1,
                defaultDays = 90,
                scripture = "Psalm 92:12",
                borderColorHex = "#8EC5B6",
                subtitleColorHex = "#76B5A4"
            ),
            BadgeVisualMeta(
                displayTitle = "Fruitful",
                iconRes = R.drawable.fruitful1,
                defaultDays = 180,
                scripture = "John 15:5",
                borderColorHex = "#B9A6DC",
                subtitleColorHex = "#A890D3"
            ),
            BadgeVisualMeta(
                displayTitle = "Faithful",
                iconRes = R.drawable.faithful1,
                defaultDays = 365,
                scripture = "Revelation 2:10",
                borderColorHex = "#C8A98E",
                subtitleColorHex = "#C09A79"
            )
        )

        fun resolveMeta(levelName: String?, index: Int): BadgeVisualMeta {
            val normalized = levelName?.trim()?.lowercase().orEmpty()
            val byName = when {
                normalized.contains("seed") || normalized.contains("beginner") -> DEFAULT_BADGES[0]
                normalized.contains("rooted") -> DEFAULT_BADGES[1]
                normalized.contains("growing") -> DEFAULT_BADGES[2]
                normalized.contains("flourish") || normalized.contains("strong") -> DEFAULT_BADGES[3]
                normalized.contains("fruitful") -> DEFAULT_BADGES[4]
                normalized.contains("faithful") -> DEFAULT_BADGES[5]
                else -> null
            }
            return byName ?: DEFAULT_BADGES.getOrElse(index) { DEFAULT_BADGES.last() }
        }
    }

    class ViewHolder(val binding: ItemBadgeCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemBadgeCardBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun getItemCount(): Int = items.size

    private fun isItemUnlocked(position: Int): Boolean {
        val item = items.getOrNull(position) ?: return false
        if (item.unlocked == true || item.current == true) return true
        if (position == 0 && items.none { it.unlocked == true || it.current == true }) return true
        return false
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.binding.root.context
        val density = context.resources.displayMetrics.density
        val meta = resolveMeta(item.level, position)

        val anyExplicitlyUnlocked = items.indices.any { isItemUnlocked(it) }
        val isUnlocked = if (anyExplicitlyUnlocked) isItemUnlocked(position) else position == 0
        val firstLockedIndex = (0 until items.size).firstOrNull { !isItemUnlocked(it) } ?: items.size
        val isUpNext = !isUnlocked && position == firstLockedIndex

        val titleText = if (!item.level.isNullOrBlank() && !item.level.equals("Beginner", ignoreCase = true)) {
            item.level
        } else {
            meta.displayTitle
        }
        val milestoneDays = item.minStreak?.takeIf { it > 0 } ?: meta.defaultDays

        with(holder.binding) {
            val cardBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 16f * density
                setColor(Color.WHITE)
                setStroke((1.3f * density).toInt().coerceAtLeast(2), Color.parseColor(meta.borderColorHex))
            }
            cardRoot.background = cardBg
            vBadgeIconBg.visibility = View.GONE
            tvCurrentBadgeTag.visibility = View.GONE

            when {
                isUnlocked -> {
                    ivStatusBadge.setImageResource(R.drawable.badges_ic_check)
                    ivStatusBadge.setBackgroundResource(R.drawable.badges_check_yellow)

                    ivBadgeIcon.visibility = View.VISIBLE
                    ivBadgeIcon.alpha = 1.0f
                    ivBadgeIcon.setImageResource(meta.iconRes)
                    tvMysteryQuestion.visibility = View.GONE

                    tvBadgeTitle.text = titleText
                    tvBadgeTitle.setTextColor(Color.parseColor("#093B66"))

                    tvBadgeSubtitle.text = if (milestoneDays <= 1) "Day 1" else "Day $milestoneDays"
                    tvBadgeSubtitle.setTextColor(Color.parseColor(meta.subtitleColorHex))

                    tvBadgeScripture.text = meta.scripture
                    tvBadgeScripture.setTextColor(Color.parseColor("#64748B"))
                }

                isUpNext -> {
                    ivStatusBadge.setImageResource(R.drawable.badges_ic_lock)
                    ivStatusBadge.setBackgroundResource(R.drawable.badges_lock_circle)

                    ivBadgeIcon.visibility = View.VISIBLE
                    ivBadgeIcon.alpha = 0.42f
                    ivBadgeIcon.setImageResource(meta.iconRes)
                    tvMysteryQuestion.visibility = View.GONE

                    tvBadgeTitle.text = titleText
                    tvBadgeTitle.setTextColor(Color.parseColor("#8FA1B3"))

                    tvBadgeSubtitle.text = "Up next $milestoneDays days"
                    tvBadgeSubtitle.setTextColor(Color.parseColor(meta.subtitleColorHex))

                    tvBadgeScripture.text = meta.scripture
                    tvBadgeScripture.setTextColor(Color.parseColor("#CBD5E1"))
                }

                else -> {
                    ivStatusBadge.setImageResource(R.drawable.badges_ic_lock)
                    ivStatusBadge.setBackgroundResource(R.drawable.badges_lock_circle)

                    ivBadgeIcon.visibility = View.GONE
                    tvMysteryQuestion.visibility = View.VISIBLE

                    tvBadgeTitle.text = "???"
                    tvBadgeTitle.setTextColor(Color.parseColor("#7B8FA3"))

                    tvBadgeSubtitle.text = "Locked $milestoneDays days"
                    tvBadgeSubtitle.setTextColor(Color.parseColor(meta.subtitleColorHex))

                    tvBadgeScripture.text = "-"
                    tvBadgeScripture.setTextColor(Color.parseColor("#E2E8F0"))
                }
            }

            cardRoot.setOnClickListener {
                onItemClick(item)
            }
        }
    }
}
