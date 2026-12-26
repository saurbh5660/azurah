package com.live.azurah.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.live.azurah.databinding.ItemPostMediaPagerBinding
import com.live.azurah.model.ImageVideoModel

class PostMediaPagerAdapter(
    private val context: Context,
    private val list: ArrayList<ImageVideoModel>,
    private val onImageClick: (position: Int) -> Unit
) : RecyclerView.Adapter<PostMediaPagerAdapter.MediaViewHolder>() {

    inner class MediaViewHolder(val binding: ItemPostMediaPagerBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MediaViewHolder {
        val binding = ItemPostMediaPagerBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MediaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MediaViewHolder, position: Int) {
        val item = list[position]
        Glide.with(context)
            .load(item.image)
            .into(holder.binding.ivMedia)

        holder.binding.root.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                onImageClick(pos)
            }
        }
    }

    override fun getItemCount(): Int = list.size
}
