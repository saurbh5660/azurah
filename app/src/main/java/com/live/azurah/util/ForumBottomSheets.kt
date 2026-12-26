package com.live.azurah.util

import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.live.azurah.R
import com.live.azurah.databinding.BottomSheetCategoryPickerBinding
import com.live.azurah.databinding.BottomSheetPostOptionsBinding
import com.live.azurah.databinding.BottomSheetSortByBinding
import com.live.azurah.model.CategoryModel

object ForumBottomSheets {

    fun showSortByBottomSheet(
        context: Context,
        currentFilterType: String,
        onSelected: (String) -> Unit
    ) {
        val dialog = BottomSheetDialog(context, R.style.CustomBottomSheetDialogTheme)
        val sheetBinding = BottomSheetSortByBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(sheetBinding.root)

        val selectedBlue = Color.parseColor("#0068A5")
        val darkText = Color.parseColor("#0F172A")

        with(sheetBinding) {
            when (currentFilterType) {
                "newest" -> {
                    tvNewestTitle.setTextColor(selectedBlue)
                    ivNewestCheck.visibility = View.VISIBLE
                    tvTrendingTitle.setTextColor(darkText)
                    ivTrendingCheck.visibility = View.GONE
                }
                "trending" -> {
                    tvNewestTitle.setTextColor(darkText)
                    ivNewestCheck.visibility = View.GONE
                    tvTrendingTitle.setTextColor(selectedBlue)
                    ivTrendingCheck.visibility = View.VISIBLE
                }
                else -> {
                    tvNewestTitle.setTextColor(darkText)
                    ivNewestCheck.visibility = View.GONE
                    tvTrendingTitle.setTextColor(darkText)
                    ivTrendingCheck.visibility = View.GONE
                }
            }

            clNewest.setOnClickListener {
                val next = if (currentFilterType == "newest") "" else "newest"
                dialog.dismiss()
                onSelected(next)
            }

            clTrending.setOnClickListener {
                val next = if (currentFilterType == "trending") "" else "trending"
                dialog.dismiss()
                onSelected(next)
            }

            btnCancel.setOnClickListener {
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    fun showPostOptionsBottomSheet(
        context: Context,
        username: String?,
        onReportPost: () -> Unit,
        onReportUser: () -> Unit,
        onBlockUser: () -> Unit
    ) {
        val dialog = BottomSheetDialog(context, R.style.CustomBottomSheetDialogTheme)
        val sheetBinding = BottomSheetPostOptionsBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(sheetBinding.root)

        val cleanUsername = username?.trim().takeIf { !it.isNullOrEmpty() && it != "null" }
        with(sheetBinding) {
            clReportPost.visibility = View.VISIBLE
            tvReportPostTitle.text = "Report post"
            tvReportPostSub.text = "Tell us what's wrong with it"

            clReportUser.visibility = View.VISIBLE
            tvReportUserTitle.text = "Report user"
            tvReportUserSub.text = if (cleanUsername != null) {
                "Report $cleanUsername's account"
            } else {
                "Report this user's account"
            }

            clBlockOrDelete.visibility = View.VISIBLE
            ivBlockOrDeleteIcon.setImageResource(R.drawable.ic_block_user_red)
            ivBlockOrDeleteIcon.imageTintList = null
            tvBlockOrDeleteTitle.text = "Block user"
            tvBlockOrDeleteTitle.setTextColor(Color.parseColor("#EF4444"))
            tvBlockOrDeleteSub.text = "You won't see each other's posts or comments"

            clReportPost.setOnClickListener {
                dialog.dismiss()
                onReportPost()
            }

            clReportUser.setOnClickListener {
                dialog.dismiss()
                onReportUser()
            }

            clBlockOrDelete.setOnClickListener {
                dialog.dismiss()
                onBlockUser()
            }

            btnCancel.setOnClickListener {
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    fun showCommentOptionsBottomSheet(
        context: Context,
        showReport: Boolean,
        reportTitle: String = "Report comment",
        reportSubtitle: String = "Tell us what's wrong with it",
        showDelete: Boolean,
        onReport: (() -> Unit)? = null,
        onDelete: (() -> Unit)? = null
    ) {
        val dialog = BottomSheetDialog(context, R.style.CustomBottomSheetDialogTheme)
        val sheetBinding = BottomSheetPostOptionsBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(sheetBinding.root)

        with(sheetBinding) {
            clReportPost.visibility = View.GONE
            clReportUser.visibility = if (showReport) View.VISIBLE else View.GONE
            clBlockOrDelete.visibility = if (showDelete) View.VISIBLE else View.GONE

            if (showReport) {
                ivReportUserIcon.setImageResource(R.drawable.ic_flag_outline)
                tvReportUserTitle.text = reportTitle
                tvReportUserSub.text = reportSubtitle
                clReportUser.setOnClickListener {
                    dialog.dismiss()
                    onReport?.invoke()
                }
            }

            if (showDelete) {
                ivBlockOrDeleteIcon.setImageResource(R.drawable.del_icon)
                ivBlockOrDeleteIcon.imageTintList =
                    ContextCompat.getColorStateList(context, R.color.star_red_color)
                tvBlockOrDeleteTitle.text = "Delete comment"
                tvBlockOrDeleteTitle.setTextColor(Color.parseColor("#EF4444"))
                tvBlockOrDeleteSub.text = "Remove this comment permanently"
                clBlockOrDelete.setOnClickListener {
                    dialog.dismiss()
                    onDelete?.invoke()
                }
            }

            btnCancel.setOnClickListener {
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    fun showCategoryPickerBottomSheet(
        context: Context,
        categories: List<CategoryModel>,
        onSelected: (CategoryModel?) -> Unit
    ) {
        val dialog = BottomSheetDialog(context, R.style.CustomBottomSheetDialogTheme)
        val sheetBinding = BottomSheetCategoryPickerBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(sheetBinding.root)

        val density = context.resources.displayMetrics.density
        val padH = (12 * density).toInt()
        val padV = (12 * density).toInt()
        val iconSize = (18 * density).toInt()
        val selectedBlue = Color.parseColor("#0068A5")
        val darkText = Color.parseColor("#0F172A")
        val semibold = ResourcesCompat.getFont(context, R.font.source_sans_3_semibold)
        val regular = ResourcesCompat.getFont(context, R.font.source_sans_3)

        val outValue = TypedValue()
        context.theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)

        categories.forEach { category ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(padH, padV, padH, padV)
                setBackgroundResource(outValue.resourceId)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val label = TextView(context).apply {
                text = category.name
                textSize = 15f
                typeface = if (category.isSelected) semibold else regular
                setTextColor(if (category.isSelected) selectedBlue else darkText)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val check = ImageView(context).apply {
                setImageResource(R.drawable.ic_check_blue)
                visibility = if (category.isSelected) View.VISIBLE else View.GONE
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize)
            }

            row.addView(label)
            row.addView(check)

            row.setOnClickListener {
                val willSelect = !category.isSelected
                categories.forEach { it.isSelected = false }
                category.isSelected = willSelect
                dialog.dismiss()
                onSelected(if (willSelect) category else null)
            }

            sheetBinding.llCategories.addView(row)
        }

        sheetBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
