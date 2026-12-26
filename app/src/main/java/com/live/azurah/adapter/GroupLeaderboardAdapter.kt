package com.live.azurah.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.R
import com.live.azurah.databinding.ItemGroupLeaderboardBinding
import com.live.azurah.model.GroupLeaderboardRow
import com.live.azurah.retrofit.ApiConstants
import com.live.azurah.util.loadImage
import java.text.NumberFormat
import java.util.Locale

class GroupLeaderboardAdapter(
    private val items: List<GroupLeaderboardRow>
) : RecyclerView.Adapter<GroupLeaderboardAdapter.ViewHolder>() {

    private val numberFormatter = NumberFormat.getNumberInstance(Locale.US)

    class ViewHolder(val binding: ItemGroupLeaderboardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemGroupLeaderboardBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val row = items[position]
        val context = holder.binding.root.context
        val blueColor = ContextCompat.getColor(context, R.color.blue)
        val darkColor = ContextCompat.getColor(context, R.color.intro_black)

        with(holder.binding) {
            divider.visibility = if (position == items.lastIndex) View.GONE else View.VISIBLE

            when (row) {
                is GroupLeaderboardRow.Member -> {
                    rowRoot.setBackgroundColor(
                        if (row.isCurrentUser) Color.parseColor("#EBF6FF") else Color.TRANSPARENT
                    )
                    bindRank(row.rank, row.isCurrentUser, blueColor)

                    flAvatar.visibility = View.VISIBLE
                    llTiedAvatars.visibility = View.GONE
                    if (!row.imageUrl.isNullOrBlank()) {
                        ivAvatar.visibility = View.GONE
                        ivAvatarImage.visibility = View.VISIBLE
                        ivAvatarImage.loadImage(
                            ApiConstants.IMAGE_BASE_URL + row.imageUrl,
                            placeholder = R.drawable.profile_icon
                        )
                    } else {
                        ivAvatarImage.visibility = View.GONE
                        ivAvatar.visibility = View.VISIBLE
                        ivAvatar.backgroundTintList =
                            ColorStateList.valueOf(Color.parseColor(row.avatarColorHex))
                    }

                    tvUsername.text = row.username
                    tvUsername.setTextColor(if (row.isCurrentUser) blueColor else darkColor)

                    llChampionBadge.visibility = if (row.isChampion) View.VISIBLE else View.GONE
                    tvTiedBadge.visibility = if (row.isTied) View.VISIBLE else View.GONE
                    tvSubtitle.visibility = View.GONE

                    tvPoints.text = numberFormatter.format(row.points)
                    tvPoints.setTextColor(if (row.isCurrentUser) blueColor else darkColor)
                }

                is GroupLeaderboardRow.TiedGroup -> {
                    rowRoot.setBackgroundColor(Color.TRANSPARENT)
                    bindRank(row.rank, isCurrentUser = false, blueColor = blueColor)

                    flAvatar.visibility = View.GONE
                    llTiedAvatars.visibility = View.VISIBLE
                    llTiedAvatars.removeAllViews()

                    val density = context.resources.displayMetrics.density
                    val sizePx = (22 * density).toInt()
                    val padPx = (4 * density).toInt()
                    val overlapPx = (-7 * density).toInt()
                    val strokePx = (1.5f * density).toInt().coerceAtLeast(1)

                    row.avatarColorHexes.forEachIndexed { idx, colorHex ->
                        val avatarView = ImageView(context).apply {
                            setImageResource(R.drawable.ic_person_avatar)
                            setPadding(padPx, padPx, padPx, padPx)
                            background = GradientDrawable().apply {
                                shape = GradientDrawable.OVAL
                                setColor(Color.parseColor(colorHex))
                                setStroke(strokePx, Color.WHITE)
                            }
                            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                                if (idx > 0) marginStart = overlapPx
                            }
                        }
                        llTiedAvatars.addView(avatarView)
                    }

                    tvUsername.text = row.title
                    tvUsername.setTextColor(darkColor)
                    llChampionBadge.visibility = View.GONE
                    tvTiedBadge.visibility = View.GONE
                    tvSubtitle.visibility = View.VISIBLE
                    tvSubtitle.text = row.subtitle

                    tvPoints.text = numberFormatter.format(row.points)
                    tvPoints.setTextColor(darkColor)
                }
            }
        }
    }

    private fun ItemGroupLeaderboardBinding.bindRank(
        rank: Int,
        isCurrentUser: Boolean,
        blueColor: Int
    ) {
        if (rank in 1..3) {
            tvRankCircle.visibility = View.VISIBLE
            tvRankPlain.visibility = View.GONE
            tvRankCircle.text = rank.toString()
            when (rank) {
                1 -> {
                    tvRankCircle.setBackgroundResource(R.drawable.leaderboard_avatar_gold)
                    tvRankCircle.setTextColor(Color.parseColor("#451A03"))
                }
                2 -> {
                    tvRankCircle.setBackgroundResource(R.drawable.leaderboard_avatar_silver)
                    tvRankCircle.setTextColor(Color.parseColor("#1E293B"))
                }
                else -> {
                    tvRankCircle.setBackgroundResource(R.drawable.leaderboard_avatar_bronze)
                    tvRankCircle.setTextColor(Color.parseColor("#451A03"))
                }
            }
        } else {
            tvRankCircle.visibility = View.GONE
            tvRankPlain.visibility = View.VISIBLE
            tvRankPlain.text = rank.toString()
            tvRankPlain.setTextColor(
                if (isCurrentUser) blueColor else Color.parseColor("#475569")
            )
        }
    }
}
