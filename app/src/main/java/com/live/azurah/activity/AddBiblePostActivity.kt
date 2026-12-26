package com.live.azurah.activity

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.WindowManager
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.live.azurah.R
import com.live.azurah.databinding.ActivityAddBiblePostBinding
import com.live.azurah.model.CategoryModel
import com.live.azurah.model.CommonResponse
import com.live.azurah.model.CommunityCategoryResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.util.ForumBottomSheets
import com.live.azurah.util.containsBannedWord
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AddBiblePostActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddBiblePostBinding
    private val catList = ArrayList<CategoryModel>()
    private val viewModel by viewModels<CommonViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddBiblePostBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = Color.parseColor("#0068A5")
        window.navigationBarColor = ContextCompat.getColor(this, R.color.white)
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val params = binding.statusBarView.layoutParams
            if (params.height != systemBars.top) {
                params.height = systemBars.top
                binding.statusBarView.layoutParams = params
            }
            val bottomPadding = (16 * resources.displayMetrics.density).toInt()
            binding.clBottomBar.updatePadding(
                bottom = maxOf(systemBars.bottom, ime.bottom) + bottomPadding
            )
            insets
        }
        getCategoryList()
        initListener()
    }

    private fun initListener() {
        with(binding) {
            formatRequiredLabel("Title *", tvTitleLabel)
            formatOptionalLabel("Category (optional)", tvCategoryLabel)
            formatRequiredLabel("Post *", tvDescLabel)

            etTitle.setOnFocusChangeListener { _, hasFocus ->
                clTitleBox.setBackgroundResource(
                    if (hasFocus) R.drawable.bg_outlined_field_focused else R.drawable.bg_outlined_field_normal
                )
            }

            etPostDesc.setOnFocusChangeListener { _, hasFocus ->
                clDescBox.setBackgroundResource(
                    if (hasFocus) R.drawable.bg_outlined_field_focused else R.drawable.bg_outlined_field_normal
                )
            }

            clCategoryPicker.setOnClickListener {
                if (catList.isEmpty()) return@setOnClickListener
                ForumBottomSheets.showCategoryPickerBottomSheet(this@AddBiblePostActivity, catList) { chosen ->
                    if (chosen != null) {
                        tvSelectedCategory.text = chosen.name
                        tvSelectedCategory.setTextColor(Color.parseColor("#0F172A"))
                    } else {
                        tvSelectedCategory.text = "Choose a category"
                        tvSelectedCategory.setTextColor(Color.parseColor("#94A3B8"))
                    }
                }
            }

            etTitle.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    tvTitleWords.text = "${s?.length ?: 0}/60"
                    updatePostButtonState()
                }
                override fun afterTextChanged(s: Editable?) {}
            })

            etPostDesc.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    tvWords.text = "${s?.length ?: 0}/1000"
                    updatePostButtonState()
                }
                override fun afterTextChanged(s: Editable?) {}
            })

            backIcon.setOnClickListener {
                onBackPressedDispatcher.onBackPressed()
            }

            btnPost.setOnClickListener {
                if (containsBannedWord(binding.etTitle.text.toString().trim())) {
                    showCustomSnackbar(
                        this@AddBiblePostActivity,
                        it,
                        "Your post contains banned or inappropriate words. Please remove them before posting."
                    )
                    return@setOnClickListener
                }
                if (containsBannedWord(binding.etPostDesc.text.toString().trim())) {
                    showCustomSnackbar(
                        this@AddBiblePostActivity,
                        it,
                        "Your post contains banned or inappropriate words. Please remove them before posting."
                    )
                    return@setOnClickListener
                }
                addBible()
            }
        }
    }

    private fun updatePostButtonState() {
        val ready = binding.etTitle.text.toString().trim().isNotEmpty() &&
            binding.etPostDesc.text.toString().trim().isNotEmpty()
        binding.btnPost.isEnabled = ready
        binding.btnPost.backgroundTintList = ColorStateList.valueOf(
            if (ready) Color.parseColor("#0068A5") else Color.parseColor("#CBD5E1")
        )
    }

    private fun addBible() {
        val selectedId = catList.firstOrNull { it.isSelected }?.id ?: ""
        val map = HashMap<String, String>()
        map["title"] = binding.etTitle.text.toString().trim()
        map["description"] = binding.etPostDesc.text.toString().trim()
        if (selectedId.isNotEmpty()) {
            map["category_id"] = selectedId
        }
        viewModel.addCommunity(map, this).observe(this) { value ->
            when (value.status) {
                Status.SUCCESS -> {
                    LoaderDialog.dismiss()
                    when (value.data) {
                        is CommonResponse -> {
                            finish()
                        }
                    }
                }

                Status.LOADING -> {
                    LoaderDialog.show(this)
                }

                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    showCustomSnackbar(this, binding.root, value.message.toString())
                }
            }
        }
    }

    private fun getCategoryList() {
        val map = HashMap<String, String>()
        map["page"] = "1"
        map["limit"] = "50"
        viewModel.getCommunityCategory(map, this).observe(this) { value ->
            when (value.status) {
                Status.SUCCESS -> {
                    LoaderDialog.dismiss()
                    when (value.data) {
                        is CommunityCategoryResponse -> {
                            catList.clear()
                            value.data.body?.data?.let {
                                val list = it.map {
                                    CategoryModel(
                                        name = it?.name.toString(),
                                        id = it?.id.toString()
                                    )
                                }
                                catList.addAll(list)
                            }
                        }
                    }
                }

                Status.LOADING -> {
                    LoaderDialog.show(this)
                }

                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    showCustomSnackbar(this, binding.root, value.message.toString())
                }
            }
        }
    }

    private fun formatRequiredLabel(text: String, view: TextView) {
        val starIdx = text.indexOf('*')
        if (starIdx == -1) {
            view.text = text
            return
        }
        val spannable = SpannableString(text)
        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#0F172A")),
            0,
            starIdx,
            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color.star_red_color)),
            starIdx,
            starIdx + 1,
            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        view.text = spannable
    }

    private fun formatOptionalLabel(text: String, view: TextView) {
        val optIdx = text.indexOf("(optional)")
        if (optIdx == -1) {
            view.text = text
            return
        }
        val spannable = SpannableString(text)
        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#0F172A")),
            0,
            optIdx,
            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#64748B")),
            optIdx,
            text.length,
            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        view.text = spannable
    }
}
