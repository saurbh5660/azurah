package com.live.azurah.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.databinding.ItemCommentedGroupBinding
import com.live.azurah.databinding.ItemCommentedSingleBinding

data class CommentedGroupUiModel(
    val dayNo: Int,
    val challengeTitle: String,
    val questionIndex: Int,
    val questionTitle: String,
    val questionDesc: String,
    val challengeId: Int,
    val questTitle: String,
    val discussionId: Int,
    val totalQuestions: Int,
    val comments: List<CommentUiModel>
)

data class CommentUiModel(
    val id: Int,
    val description: String,
    val likeCount: Int,
    val commentCount: Int,
    val discussionId: Int,
    val challengeId: Int,
    val dayNo: Int,
    val questTitle: String,
    val questionIndex: Int,
    val totalQuestions: Int,
    val questionTitle: String,
    val questionDesc: String
)

class BibleQuestCommentedAdapter(
    private val onItemClick: (group: CommentedGroupUiModel, comment: CommentUiModel?) -> Unit
) : RecyclerView.Adapter<BibleQuestCommentedAdapter.ViewHolder>() {

    private val items = mutableListOf<CommentedGroupUiModel>()

    fun submitList(newItems: List<CommentedGroupUiModel>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun addItems(newItems: List<CommentedGroupUiModel>) {
        val start = items.size
        items.addAll(newItems)
        notifyItemRangeInserted(start, newItems.size)
    }

    fun getItems(): List<CommentedGroupUiModel> = items

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCommentedGroupBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class ViewHolder(private val binding: ItemCommentedGroupBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CommentedGroupUiModel) {
            val dayText = if (item.dayNo > 0) "Day ${item.dayNo}" else "Bible Quest"
            val titleText = if (item.challengeTitle.isNotBlank()) " · ${item.challengeTitle}" else ""
            binding.tvDayHeader.text = "$dayText$titleText"

            val qIdx = if (item.questionIndex > 0) item.questionIndex else (adapterPosition + 1)
            binding.tvQuestionBadge.text = "Q$qIdx"

            val qText = if (item.questionTitle.isNotBlank()) {
                item.questionTitle
            } else if (item.questionDesc.isNotBlank()) {
                item.questionDesc
            } else {
                "Discussion Question"
            }
            binding.tvQuestionText.text = qText

            binding.llQuestionHeader.setOnClickListener {
                onItemClick(item, null)
            }

            // Inflate comment items
            binding.llCommentsContainer.removeAllViews()
            val inflater = LayoutInflater.from(binding.root.context)
            item.comments.forEach { comment ->
                val commentBinding = ItemCommentedSingleBinding.inflate(
                    inflater, binding.llCommentsContainer, false
                )
                commentBinding.tvCommentText.text = comment.description
                commentBinding.tvLikeCount.text = (comment.likeCount).toString()
                commentBinding.tvReplyCount.text = (comment.commentCount).toString()

                commentBinding.llCommentRoot.setOnClickListener {
                    onItemClick(item, comment)
                }

                binding.llCommentsContainer.addView(commentBinding.root)
            }
        }
    }
}

