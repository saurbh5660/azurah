package com.live.azurah.activity

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.Observer
import com.live.azurah.R
import com.live.azurah.databinding.ActivityAddPrayerRequestTestimoneyBinding
import com.live.azurah.model.CategoryModel
import com.live.azurah.model.CommonResponse
import com.live.azurah.model.CommunityCategoryResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Resource
import com.live.azurah.retrofit.Status
import com.live.azurah.util.ForumBottomSheets
import com.live.azurah.util.containsBannedWord
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AddPrayerRequestTestimonies : AppCompatActivity(), Observer<Resource<Any>> {
    private lateinit var binding: ActivityAddPrayerRequestTestimoneyBinding
    private val catList = ArrayList<CategoryModel>()
    private val viewModel by viewModels<CommonViewModel>()
    private var selectedCategory = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddPrayerRequestTestimoneyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = Color.parseColor("#0068A5")
        window.navigationBarColor = ContextCompat.getColor(this, R.color.white)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val bottomPad = (16 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val params = binding.statusBarView.layoutParams
            if (params.height != systemBars.top) {
                params.height = systemBars.top
                binding.statusBarView.layoutParams = params
            }
            binding.clBottomBar.updatePadding(
                bottom = maxOf(systemBars.bottom, ime.bottom) + bottomPad
            )
            view.updatePadding(
                left = systemBars.left,
                right = systemBars.right
            )
            insets
        }

        initListener()
        val postType = intent.getStringExtra("type")
        if (postType == "1") {
            binding.llTestimoney.performClick()
        } else {
            binding.llPrayerRequest.performClick()
        }
    }

    private fun getPrayerCategoryList() {
        val map = HashMap<String, String>()
        map["page"] = "1"
        map["limit"] = "50"
        viewModel.getPrayerCategoryList(map, this).observe(this, this)
    }

    private fun getTestimonyCategoryList() {
        val map = HashMap<String, String>()
        map["page"] = "1"
        map["limit"] = "50"
        viewModel.getTestimonyCategoryList(map, this).observe(this, this)
    }

    private fun initListener() {
        with(binding) {
            formatRequiredLabel("Title *", tvTitleLabel)
            formatOptionalLabel("Category (optional)", tvCategoryLabel)

            backIcon.setOnClickListener {
                onBackPressedDispatcher.onBackPressed()
            }

            btnPost.setOnClickListener {
                if (containsBannedWord(binding.etTitle.text.toString().trim())) {
                    showCustomSnackbar(
                        this@AddPrayerRequestTestimonies,
                        it,
                        "Your post contains banned or inappropriate words. Please remove them before posting."
                    )
                    return@setOnClickListener
                }
                if (containsBannedWord(binding.etPostDesc.text.toString().trim())) {
                    showCustomSnackbar(
                        this@AddPrayerRequestTestimonies,
                        it,
                        "Your post contains banned or inappropriate words. Please remove them before posting."
                    )
                    return@setOnClickListener
                }
                addRequest()
            }

            llPrayerRequest.setOnClickListener {
                selectedCategory = 1
                updateTypeSelectionUI(isPrayer = true)
                resetCategoryPicker()
                getPrayerCategoryList()
            }

            llTestimoney.setOnClickListener {
                selectedCategory = 2
                updateTypeSelectionUI(isPrayer = false)
                resetCategoryPicker()
                getTestimonyCategoryList()
            }

            clCategoryPicker.setOnClickListener {
                if (catList.isEmpty()) return@setOnClickListener
                ForumBottomSheets.showCategoryPickerBottomSheet(this@AddPrayerRequestTestimonies, catList) { chosen ->
                    if (chosen != null) {
                        tvSelectedCategory.text = chosen.name
                        tvSelectedCategory.setTextColor(Color.parseColor("#0F172A"))
                    } else {
                        resetCategoryPicker()
                    }
                }
            }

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
        }
    }

    private fun updateTypeSelectionUI(isPrayer: Boolean) {
        val semibold = ResourcesCompat.getFont(this, R.font.source_sans_3_semibold)
        val bold = ResourcesCompat.getFont(this, R.font.source_sans_3_bold)
        val dark = Color.parseColor("#0F172A")
        val muted = Color.parseColor("#64748B")

        with(binding) {
            if (isPrayer) {
                ivHeading.text = "Share a prayer request"
                llPrayerRequest.setBackgroundResource(R.drawable.bg_segmented_tab_selected)
                llPrayerRequest.elevation = 2f
                tvPrayerTab.setTextColor(dark)
                tvPrayerTab.typeface = bold

                llTestimoney.background = null
                llTestimoney.elevation = 0f
                tvTestimonyTab.setTextColor(muted)
                tvTestimonyTab.typeface = semibold

                formatRequiredLabel("Your prayer request *", tvDescLabel)
                tvHelperNote.text = "You'll get a notification when someone prays for you."
            } else {
                ivHeading.text = "Share a testimony"
                llTestimoney.setBackgroundResource(R.drawable.bg_segmented_tab_selected)
                llTestimoney.elevation = 2f
                tvTestimonyTab.setTextColor(dark)
                tvTestimonyTab.typeface = bold

                llPrayerRequest.background = null
                llPrayerRequest.elevation = 0f
                tvPrayerTab.setTextColor(muted)
                tvPrayerTab.typeface = semibold

                formatRequiredLabel("Your testimony *", tvDescLabel)
                tvHelperNote.text = "Everyone on Azrius can see your testimony."
            }
        }
    }

    private fun resetCategoryPicker() {
        binding.tvSelectedCategory.text = "Choose a category"
        binding.tvSelectedCategory.setTextColor(Color.parseColor("#94A3B8"))
    }

    private fun updatePostButtonState() {
        val ready = binding.etTitle.text.toString().trim().isNotEmpty() &&
            binding.etPostDesc.text.toString().trim().isNotEmpty()
        binding.btnPost.isEnabled = ready
        binding.btnPost.backgroundTintList = ColorStateList.valueOf(
            if (ready) Color.parseColor("#0068A5") else Color.parseColor("#CBD5E1")
        )
    }

    private fun addRequest() {
        if (selectedCategory == 0) {
            showCustomSnackbar(this, binding.root, "Please select category!")
            return
        }
        val selectedId = catList.firstOrNull { it.isSelected }?.id ?: ""

        val map = HashMap<String, String>()
        map["title"] = binding.etTitle.text.toString().trim()
        map["description"] = binding.etPostDesc.text.toString().trim()
        map["category_type"] = selectedCategory.toString()

        if (selectedId.isNotEmpty()) {
            if (selectedCategory == 1) {
                map["prayer_category_id"] = selectedId
                viewModel.addPrayer(map, this).observe(this, this)
            } else {
                map["testimony_category_id"] = selectedId
                viewModel.addTestimony(map, this).observe(this, this)
            }
        } else {
            if (selectedCategory == 1) {
                viewModel.addPrayer(map, this).observe(this, this)
            } else {
                viewModel.addTestimony(map, this).observe(this, this)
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

    override fun onChanged(value: Resource<Any>) {
        when (value.status) {
            Status.SUCCESS -> {
                LoaderDialog.dismiss()
                when (value.data) {
                    is CommonResponse -> {
                        showCustomSnackbar(this, binding.root, "Post added Successfully.")
                        finish()
                    }
                    is CommunityCategoryResponse -> {
                        catList.clear()
                        value.data.body?.data?.let {
                            val list = it.map { CategoryModel(name = it?.name.toString(), id = it?.id.toString()) }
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
