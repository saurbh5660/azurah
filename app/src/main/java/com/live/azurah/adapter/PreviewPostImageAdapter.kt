package com.live.azurah.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.live.azurah.databinding.ItemPreviewPostImageBinding
import com.live.azurah.model.ImageVideoModel

class PreviewPostImageAdapter(
    private val context: Context,
    private val list: ArrayList<ImageVideoModel>,
    private val onImageClick: (pos: Int) -> Unit
) : RecyclerView.Adapter<PreviewPostImageAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemPreviewPostImageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPreviewPostImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = list.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        val total = list.size

        val parent = holder.binding.root.parent as? ViewGroup
        val availableWidth = if (parent != null && parent.width > 0) {
            parent.width - parent.paddingLeft - parent.paddingRight
        } else {
            val metrics = context.resources.displayMetrics
            // Screen width minus card horizontal margins (32dp) and card inner padding (24dp)
            metrics.widthPixels - (56 * metrics.density).toInt()
        }

        val layoutParams = holder.binding.cardImage.layoutParams
        if (total == 1) {
            layoutParams.width = availableWidth
            (holder.binding.cardImage.layoutParams as? ViewGroup.MarginLayoutParams)?.marginEnd = 0
        } else if (total == 2) {
            val gap = (6 * context.resources.displayMetrics.density).toInt()
            layoutParams.width = (availableWidth - gap) / 2
            (holder.binding.cardImage.layoutParams as? ViewGroup.MarginLayoutParams)?.marginEnd =
                if (position == 0) gap else 0
        } else {
            val gap = (6 * context.resources.displayMetrics.density).toInt()
            layoutParams.width = (availableWidth * 0.58).toInt()
            (holder.binding.cardImage.layoutParams as? ViewGroup.MarginLayoutParams)?.marginEnd =
                if (position < total - 1) gap else 0
        }
        holder.binding.cardImage.layoutParams = layoutParams

        Glide.with(context)
            .load(item.image)
            .into(holder.binding.ivPostImage)

        holder.binding.root.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                onImageClick(pos)
            }
        }
    }
}
