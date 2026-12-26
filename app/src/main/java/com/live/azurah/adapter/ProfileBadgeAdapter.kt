package com.live.azurah.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.databinding.ItemProfileBadgeBinding
import com.live.azurah.model.ProfileBadge

class ProfileBadgeAdapter(
    private val items: List<ProfileBadge>,
    private val onItemClick: ((ProfileBadge) -> Unit)? = null
) : RecyclerView.Adapter<ProfileBadgeAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemProfileBadgeBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProfileBadgeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            ivBadgeIcon.setImageResource(item.iconRes)
            tvBadgeTitle.text = item.title
            tvBadgeSubtitle.text = item.subtitle
            root.setOnClickListener {
                onItemClick?.invoke(item)
            }
        }
    }
}
