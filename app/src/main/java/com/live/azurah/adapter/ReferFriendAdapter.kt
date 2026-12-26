package com.live.azurah.adapter

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.activity.OtherUserProfileActivity
import com.live.azurah.databinding.ItemReferralFriendBinding
import com.live.azurah.model.ReferralRewardResponse
import com.live.azurah.retrofit.ApiConstants
import com.live.azurah.util.getRelativeTime
import com.live.azurah.util.gone
import com.live.azurah.util.loadImage
import com.live.azurah.util.visible

class ReferFriendAdapter(
    val ctx: Context,
    val blockList: ArrayList<ReferralRewardResponse.Body.Referral>
) : RecyclerView.Adapter<ReferFriendAdapter.ViewHolder>() {

    private val avatarColors = listOf(
        "#0284C7",
        "#16A34A",
        "#D97706",
        "#7C3AED",
        "#DB2777"
    )

    class ViewHolder(val binding: ItemReferralFriendBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemReferralFriendBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun getItemCount(): Int = blockList.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val pos = holder.absoluteAdapterPosition
        val model = blockList[pos]
        with(holder.binding) {
            val rawUsername = model.username?.trim().orEmpty()
            tvUsername.text = when {
                rawUsername.isEmpty() -> listOfNotNull(model.firstName, model.lastName).joinToString(" ").ifBlank { "Friend" }
                rawUsername.startsWith("@") -> rawUsername
                else -> "@$rawUsername"
            }

            val joinedTime = model.createdAt?.let { getRelativeTime(it) }.orEmpty()
            tvJoinedTime.text = joinedTime.ifBlank { "Joined" }

            val initials = buildInitials(model.firstName, model.lastName, rawUsername)
            tvInitials.text = initials
            tvInitials.backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(avatarColors[pos % avatarColors.size])
            )

            if (!model.image.isNullOrBlank()) {
                ivImage.visible()
                ivImage.loadImage(ApiConstants.IMAGE_BASE_URL + model.image, placeholder = 0)
            } else {
                ivImage.gone()
            }

            if (pos == blockList.lastIndex) {
                vDivider.gone()
            } else {
                vDivider.visible()
            }

            root.setOnClickListener {
                ctx.startActivity(Intent(ctx, OtherUserProfileActivity::class.java).apply {
                    putExtra("user_id", model.id.toString())
                })
            }
        }
    }

    private fun buildInitials(firstName: String?, lastName: String?, username: String): String {
        val f = firstName?.trim()?.firstOrNull()
        val l = lastName?.trim()?.firstOrNull()
        return when {
            f != null && l != null -> "${f.uppercaseChar()}${l.uppercaseChar()}"
            f != null -> f.uppercaseChar().toString()
            username.isNotBlank() -> username.removePrefix("@").take(2).uppercase()
            else -> "AZ"
        }
    }
}
