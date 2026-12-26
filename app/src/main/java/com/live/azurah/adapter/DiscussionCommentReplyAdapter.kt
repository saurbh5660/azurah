package com.live.azurah.adapter

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.R
import com.live.azurah.activity.OtherUserProfileActivity
import com.live.azurah.databinding.ItemBibleDiscussionReplyBinding
import com.live.azurah.model.CommentResponse
import com.live.azurah.model.UserTag
import com.live.azurah.retrofit.ApiConstants
import com.live.azurah.util.formatCount
import com.live.azurah.util.getPreference
import com.live.azurah.util.getTime1
import com.live.azurah.util.isCommentEditable
import com.live.azurah.util.loadImage
import com.live.azurah.util.removeMentionIfMatches
import com.live.azurah.util.styleTextDes

class DiscussionCommentReplyAdapter(
    private val context: Context,
    private val replies: List<CommentResponse.Replies>,
    private val onReplyClick: (CommentResponse.Replies) -> Unit = {},
    private val onLikeClick: (CommentResponse.Replies, Int) -> Unit = { _, _ -> },
    private val onEditClick: (CommentResponse.Replies, Int) -> Unit = { _, _ -> }
) : RecyclerView.Adapter<DiscussionCommentReplyAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemBibleDiscussionReplyBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemBibleDiscussionReplyBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = replies.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val reply = replies[position]

        with(holder.binding) {
            val username = reply.user?.username ?: reply.username.orEmpty()
            tvUsername.text = username

            val rawDesc = reply.description ?: ""
            val commentText = removeMentionIfMatches(rawDesc, username)

            val tags = reply.post_comment_tags.map {
                UserTag(id = it.user?.id.toString(), username = it.user?.username.orEmpty())
            }

            styleTextDes(
                inputText = commentText,
                textView = tvComment,
                postCommentTags = tags
            ) { _, userId ->
                if (userId.isNotEmpty()) {
                    context.startActivity(
                        Intent(context, OtherUserProfileActivity::class.java).apply {
                            putExtra("user_id", userId)
                        }
                    )
                }
            }

            val userImage = reply.user?.image ?: reply.image.orEmpty()
            if (userImage.isNotEmpty()) {
                val fullUrl = if (userImage.startsWith("http")) userImage else ApiConstants.IMAGE_BASE_URL + userImage
                ivAvatar.loadImage(fullUrl, R.drawable.profile_icon)
            } else {
                ivAvatar.setImageResource(R.drawable.profile_icon)
            }

            tvTime.text = getTime1(reply.created_at.orEmpty()).ifEmpty { "Just now" }

            val currentUserId = getPreference("id", "")
            val replyUserId = (reply.user?.id ?: reply.user_id)?.toString().orEmpty()
            if (replyUserId == currentUserId && isCommentEditable(reply.created_at.orEmpty())) {
                ivEdit.visibility = View.VISIBLE
            } else {
                ivEdit.visibility = View.GONE
            }

            bindLikeState(reply)

            ivLike.setOnClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
                val current = replies[pos]
                if (current.is_like == 1) {
                    current.is_like = 0
                    current.like_count = maxOf(0, (current.like_count ?: 1) - 1)
                } else {
                    current.is_like = 1
                    current.like_count = (current.like_count ?: 0) + 1
                }
                notifyItemChanged(pos)
                onLikeClick(current, pos)
            }

            tvReply.setOnClickListener {
                onReplyClick(reply)
            }

            ivEdit.setOnClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onEditClick(replies[pos], pos)
                }
            }

            tvUsername.setOnClickListener {
                if (replyUserId.isNotEmpty() && replyUserId != currentUserId) {
                    context.startActivity(
                        Intent(context, OtherUserProfileActivity::class.java).apply {
                            putExtra("user_id", replyUserId)
                        }
                    )
                }
            }

            ivAvatar.setOnClickListener {
                if (replyUserId.isNotEmpty() && replyUserId != currentUserId) {
                    context.startActivity(
                        Intent(context, OtherUserProfileActivity::class.java).apply {
                            putExtra("user_id", replyUserId)
                        }
                    )
                }
            }
        }
    }

    private fun ItemBibleDiscussionReplyBinding.bindLikeState(reply: CommentResponse.Replies) {
        if (reply.is_like == 1) {
            ivLike.setImageResource(R.drawable.selected_heart)
            ivLike.imageTintList = ContextCompat.getColorStateList(context, R.color.star_red_color)
            tvLikes.setTextColor(ContextCompat.getColor(context, R.color.star_red_color))
        } else {
            ivLike.setImageResource(R.drawable.unselected_heart)
            ivLike.imageTintList = ColorStateList.valueOf(android.graphics.Color.parseColor("#98A2B3"))
            tvLikes.setTextColor(android.graphics.Color.parseColor("#98A2B3"))
        }
        tvLikes.text = formatCount(reply.like_count ?: 0)
    }
}
