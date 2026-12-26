package com.live.azurah.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.live.azurah.databinding.ItemLeaderboardTop100Binding
import com.live.azurah.retrofit.ApiConstants

data class LeaderboardTop100Item(
    val rank: Int,
    val initials: String,
    val username: String,
    val points: String,
    val avatarColor: String,
    val imageUrl: String? = null
)

class LeaderboardTop100Adapter(
    private val items: List<LeaderboardTop100Item>
) : RecyclerView.Adapter<LeaderboardTop100Adapter.ViewHolder>() {

    class ViewHolder(val binding: ItemLeaderboardTop100Binding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemLeaderboardTop100Binding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvRank.text = item.rank.toString()
            tvAvatar.text = item.initials
            tvAvatar.backgroundTintList = ColorStateList.valueOf(Color.parseColor(item.avatarColor))

            val cleanUrl = item.imageUrl?.trim()
            if (!cleanUrl.isNullOrEmpty() && cleanUrl != "null" && !cleanUrl.endsWith("/null")) {
                val fullUrl = when {
                    cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://") -> cleanUrl
                    cleanUrl.startsWith("/") -> ApiConstants.IMAGE_BASE_URL + cleanUrl
                    else -> ApiConstants.IMAGE_BASE_URL + "/" + cleanUrl
                }
                ivAvatar.visibility = View.VISIBLE
                tvAvatar.visibility = View.VISIBLE
                Glide.with(ivAvatar.context)
                    .load(fullUrl)
                    .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                    .listener(object : RequestListener<Drawable> {
                        override fun onLoadFailed(
                            e: GlideException?,
                            model: Any?,
                            target: Target<Drawable>,
                            isFirstResource: Boolean
                        ): Boolean {
                            ivAvatar.visibility = View.GONE
                            tvAvatar.visibility = View.VISIBLE
                            return false
                        }

                        override fun onResourceReady(
                            resource: Drawable,
                            model: Any,
                            target: Target<Drawable>?,
                            dataSource: DataSource,
                            isFirstResource: Boolean
                        ): Boolean {
                            ivAvatar.visibility = View.VISIBLE
                            tvAvatar.visibility = View.GONE
                            return false
                        }
                    })
                    .into(ivAvatar)
            } else {
                ivAvatar.visibility = View.GONE
                tvAvatar.visibility = View.VISIBLE
            }

            tvUsername.text = item.username
            tvPoints.text = item.points
            divider.visibility = if (position == items.lastIndex) View.GONE else View.VISIBLE
        }
    }
}
