package com.live.azurah.adapter

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.R
import com.live.azurah.activity.OtherUserProfileActivity
import com.live.azurah.databinding.ItemDiscussionCommentBinding
import com.live.azurah.model.CommentResponse
import com.live.azurah.model.DiscussionCommentItem
import com.live.azurah.model.UserTag
import com.live.azurah.retrofit.ApiConstants
import com.live.azurah.util.formatCount
import com.live.azurah.util.getPreference
import com.live.azurah.util.getTime1
import com.live.azurah.util.loadImage
import com.live.azurah.util.removeMentionIfMatches
import com.live.azurah.util.styleTextDes

class DiscussionCommentAdapter(
    private var items: MutableList<DiscussionCommentItem> = mutableListOf(),
    private val onReplyClick: (DiscussionCommentItem) -> Unit = {},
    private val onNestedReplyClick: (CommentResponse.Replies, Int) -> Unit = { _, _ -> },
    private val onLikeClick: (DiscussionCommentItem, Int) -> Unit = { _, _ -> },
    private val onNestedLikeClick: (CommentResponse.Replies, Int) -> Unit = { _, _ -> },
    private val onDeleteClick: (DiscussionCommentItem, Int) -> Unit = { _, _ -> },
    private val onNestedEditClick: (CommentResponse.Replies, Int) -> Unit = { _, _ -> }
) : RecyclerView.Adapter<DiscussionCommentAdapter.ViewHolder>() {

    private val expandedCommentIds = mutableSetOf<Int>()

    class ViewHolder(val binding: ItemDiscussionCommentBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemDiscussionCommentBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.binding.root.context

        with(holder.binding) {
            val username = item.user?.username ?: "User"
            tvUsername.text = username

            val rawDesc = item.description ?: ""
            val commentText = removeMentionIfMatches(rawDesc, username)

            val tags = item.discussion_comment_tags.map {
                UserTag(id = it.user?.id.toString(), username = it.user?.username ?: "")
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

            tvDate.text = getTime1(item.created_at ?: "").ifEmpty { "Just now" }

            val avatarUrl = item.user?.profile_image
            if (!avatarUrl.isNullOrEmpty()) {
                val fullUrl = if (avatarUrl.startsWith("http")) avatarUrl else ApiConstants.IMAGE_BASE_URL + avatarUrl
                ivAvatar.loadImage(fullUrl, R.drawable.profile_icon)
                ivAvatar.visibility = View.VISIBLE
                tvAvatar.visibility = View.GONE
            } else {
                ivAvatar.visibility = View.GONE
                tvAvatar.visibility = View.VISIBLE
                tvAvatar.text = username.take(2).uppercase()
                tvAvatar.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#7DB8E8"))
            }

            val currentUserId = getPreference("id", "")
            if (item.user_id?.toString() == currentUserId) {
                ivDelete.visibility = View.VISIBLE
            } else {
                ivDelete.visibility = View.GONE
            }

            bindLikeState(item, context)

            ivLike.setOnClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
                val current = items[pos]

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
                onReplyClick(item)
            }

            ivComment.setOnClickListener {
                onReplyClick(item)
            }

            ivDelete.setOnClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onDeleteClick(item, pos)
                }
            }

            tvUsername.setOnClickListener {
                val uid = item.user_id?.toString().orEmpty()
                if (uid.isNotEmpty() && uid != currentUserId) {
                    context.startActivity(
                        Intent(context, OtherUserProfileActivity::class.java).apply {
                            putExtra("user_id", uid)
                        }
                    )
                }
            }

            ivAvatar.setOnClickListener {
                val uid = item.user_id?.toString().orEmpty()
                if (uid.isNotEmpty() && uid != currentUserId) {
                    context.startActivity(
                        Intent(context, OtherUserProfileActivity::class.java).apply {
                            putExtra("user_id", uid)
                        }
                    )
                }
            }

            val commentId = item.id ?: position
            val hasReplies = item.replies.isNotEmpty()

            // Expanded by default if there are replies (matching the screenshot)
            val isExpanded = if (expandedCommentIds.contains(commentId)) {
                true
            } else if (hasReplies && !expandedCommentIds.contains(-commentId)) {
                // If not explicitly collapsed, default to expanded
                true
            } else {
                false
            }

            if (hasReplies) {
                tvToggleReplies.visibility = View.VISIBLE
                val count = item.replies.size
                val replyWord = if (count > 1) "replies" else "reply"

                if (isExpanded) {
                    tvToggleReplies.text = "--- Hide $count $replyWord ---"
                    rvReplies.visibility = View.VISIBLE
                    rvReplies.layoutManager = LinearLayoutManager(context)
                    rvReplies.adapter = DiscussionCommentReplyAdapter(
                        context = context,
                        replies = item.replies,
                        onReplyClick = { reply ->
                            onNestedReplyClick(reply, item.id ?: 0)
                        },
                        onLikeClick = onNestedLikeClick,
                        onEditClick = onNestedEditClick
                    )
                } else {
                    tvToggleReplies.text = "--- View $count $replyWord ---"
                    rvReplies.visibility = View.GONE
                }

                tvToggleReplies.setOnClickListener {
                    if (isExpanded) {
                        expandedCommentIds.remove(commentId)
                        expandedCommentIds.add(-commentId) // mark as explicitly collapsed
                    } else {
                        expandedCommentIds.remove(-commentId)
                        expandedCommentIds.add(commentId) // mark as explicitly expanded
                    }
                    notifyItemChanged(holder.bindingAdapterPosition)
                }
            } else {
                tvToggleReplies.visibility = View.GONE
                rvReplies.visibility = View.GONE
            }
        }
    }

    private fun ItemDiscussionCommentBinding.bindLikeState(item: DiscussionCommentItem, context: Context) {
        if (item.is_like == 1) {
            ivLike.setImageResource(R.drawable.selected_heart)
            ivLike.imageTintList = ContextCompat.getColorStateList(context, R.color.star_red_color)
            tvLikes.setTextColor(ContextCompat.getColor(context, R.color.star_red_color))
        } else {
            ivLike.setImageResource(R.drawable.unselected_heart)
            ivLike.imageTintList = ColorStateList.valueOf(Color.parseColor("#98A2B3"))
            tvLikes.setTextColor(Color.parseColor("#667085"))
        }
        tvLikes.text = formatCount(item.like_count ?: 0)
    }

    fun submitList(newItems: List<DiscussionCommentItem>) {
        items = newItems.toMutableList()
        notifyDataSetChanged()
    }
}
