package com.live.azurah.adapter

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.R
import com.live.azurah.activity.OtherUserProfileActivity
import com.live.azurah.databinding.ItemSearchUserBinding
import com.live.azurah.model.BlockResposne
import com.live.azurah.util.AvatarUtils
import com.live.azurah.util.gone
import com.live.azurah.util.isInternetAvailable
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.util.visible

class SearchUserAdapter(
    val ctx: Context,
    val blockList: ArrayList<BlockResposne.Body.Data>
) : RecyclerView.Adapter<SearchUserAdapter.ViewHolder>() {

    var followUnfollowListener: ((pos: Int, model: BlockResposne.Body.Data, view: View) -> Unit)? = null

    class ViewHolder(val binding: ItemSearchUserBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemSearchUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun getItemCount(): Int = blockList.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val model = blockList[holder.absoluteAdapterPosition]
        with(holder.binding) {
            val rawUsername = model.blockToUser?.username ?: ""
            val cleanUsername = rawUsername.removePrefix("@")
            AvatarUtils.setupAvatar(ivImage, tvInitials, model.blockToUser?.image, cleanUsername)

            tvName.text = rawUsername

            val displayName = if (model.blockToUser?.display_name_preference == 1) {
                (model.blockToUser.firstName ?: "").trim()
            } else {
                buildString {
                    append((model.blockToUser?.firstName ?: "").trim())
                    val last = (model.blockToUser?.lastName ?: "").trim()
                    if (last.isNotEmpty()) {
                        if (isNotEmpty()) append(" ")
                        append(last)
                    }
                }
            }

            if (displayName.isNotEmpty()) {
                tvUserName.visible()
                tvUserName.text = displayName
            } else {
                tvUserName.gone()
            }

            when (model.blockToUser?.isFollowByMe) {
                0 -> {
                    tvFollow.text = "Requested"
                    tvFollow.setBackgroundResource(R.drawable.bg_search_following_pill)
                    tvFollow.setTextColor(ContextCompat.getColor(ctx, R.color.black))
                }

                1 -> {
                    tvFollow.text = "Following"
                    tvFollow.setBackgroundResource(R.drawable.bg_search_following_pill)
                    tvFollow.setTextColor(ContextCompat.getColor(ctx, R.color.black))
                }

                else -> {
                    if (model.blockToUser?.profile_type == 1) {
                        if (model.blockToUser.isFollowByOther == 1) {
                            tvFollow.text = "Follow back"
                        } else {
                            tvFollow.text = "Request"
                        }
                    } else {
                        if (model.blockToUser?.isFollowByOther == 1) {
                            tvFollow.text = "Follow back"
                        } else {
                            tvFollow.text = "Follow"
                        }
                    }
                    tvFollow.setBackgroundResource(R.drawable.bg_search_follow_pill)
                    tvFollow.setTextColor(ContextCompat.getColor(ctx, R.color.white))
                }
            }

            root.setOnClickListener {
                ctx.startActivity(Intent(ctx, OtherUserProfileActivity::class.java).apply {
                    putExtra("user_id", model.blockToUser?.id.toString())
                })
            }

            tvFollow.setOnClickListener {
                if (isInternetAvailable(ctx)) {
                    val followStatus = model.blockToUser?.isFollowByMe ?: 4
                    if (model.blockToUser?.profile_type == 1) {
                        if (followStatus != 0) {
                            model.blockToUser.isFollowByMe = 0
                        } else {
                            model.blockToUser.isFollowByMe = 3
                        }
                    } else {
                        if (model.blockToUser?.isFollowByMe == 1) {
                            model.blockToUser.isFollowByMe = 3
                        } else {
                            model.blockToUser?.isFollowByMe = 1
                        }
                    }
                    followUnfollowListener?.invoke(holder.absoluteAdapterPosition, model, it)
                    notifyItemChanged(holder.absoluteAdapterPosition)
                } else {
                    showCustomSnackbar(ctx, holder.binding.tvFollow, "Internet not available")
                }
            }
        }
    }
}
