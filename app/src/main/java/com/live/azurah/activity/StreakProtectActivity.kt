package com.live.azurah.activity

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.live.azurah.R
import com.live.azurah.databinding.ActivityStreakProtectBinding
import com.live.azurah.model.CommonResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class StreakProtectActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStreakProtectBinding
    private val viewModel by viewModels<CommonViewModel>()
    private var selectedQuantity: Int = 1
    private var currentShieldsCount: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStreakProtectBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = getColor(R.color.dashboard_primary)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            binding.header.updatePadding(top = systemBars.top)
            view.updatePadding(
                left = systemBars.left,
                bottom = systemBars.bottom,
                right = systemBars.right,
                top = 0
            )
            insets
        }

        currentShieldsCount = intent.getIntExtra(EXTRA_SHIELD_COUNT, 0)
        updateShieldCountDisplay(currentShieldsCount)
        stylePremiumNotice()

        binding.backIcon.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.cvPack1.setOnClickListener { selectPack(1) }
        binding.cvPack3.setOnClickListener { selectPack(3) }
        binding.cvPack6.setOnClickListener { selectPack(6) }

        binding.btnBuyPacks.setOnClickListener {
            performBuyProtection()
        }

        selectPack(1)
    }

    private fun stylePremiumNotice() {
        val fullText = "Premium members get one free Streak Protect each month."
        val spannable = SpannableString(fullText)
        val boldPart = "Premium members"
        val endIdx = boldPart.length
        spannable.setSpan(
            StyleSpan(Typeface.BOLD),
            0,
            endIdx,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        binding.tvPremiumNotice.text = spannable
    }

    private fun updateShieldCountDisplay(count: Int) {
        currentShieldsCount = count
        val label = if (count == 1) "1 Shield" else "$count Shields"
        binding.tvShieldCount.text = "You have $label"
    }

    private fun selectPack(quantity: Int) {
        selectedQuantity = quantity

        binding.cvPack1.setBackgroundResource(if (quantity == 1) R.drawable.bg_pack_card_selected else R.drawable.bg_pack_card_unselected)
        binding.ivRadio1.setImageResource(if (quantity == 1) R.drawable.ic_sub_radio_checked else R.drawable.ic_sub_radio_unchecked)

        binding.cvPack3.setBackgroundResource(if (quantity == 3) R.drawable.bg_pack_card_selected else R.drawable.bg_pack_card_unselected)
        binding.ivRadio3.setImageResource(if (quantity == 3) R.drawable.ic_sub_radio_checked else R.drawable.ic_sub_radio_unchecked)

        binding.cvPack6.setBackgroundResource(if (quantity == 6) R.drawable.bg_pack_card_selected else R.drawable.bg_pack_card_unselected)
        binding.ivRadio6.setImageResource(if (quantity == 6) R.drawable.ic_sub_radio_checked else R.drawable.ic_sub_radio_unchecked)

        binding.btnBuyPacks.text = when (quantity) {
            1 -> "Get 1 shield for $1.99"
            6 -> "Get 6 shields for $4.99"
            else -> "Get 3 shields for $2.99"
        }
    }

    private fun performBuyProtection() {
        val map = HashMap<String, String>()
        map["quantity"] = selectedQuantity.toString()

        viewModel.buyStreakProtection(map, this).observe(this) { value ->
            when (value.status) {
                Status.SUCCESS -> {
                    LoaderDialog.dismiss()
                    binding.btnBuyPacks.isEnabled = true
                    val res = value.data
                    if (res is CommonResponse && res.success == true) {
                        showCustomSnackbar(this, binding.root, res.message ?: "Streak protection purchased successfully!")
                        setResult(Activity.RESULT_OK)
                        finish()
                    } else if (res is CommonResponse) {
                        showCustomSnackbar(this, binding.root, res.message ?: "Failed to purchase protection.")
                    } else {
                        showCustomSnackbar(this, binding.root, "Streak protection purchased successfully!")
                        setResult(Activity.RESULT_OK)
                        finish()
                    }
                }
                Status.LOADING -> {
                    binding.btnBuyPacks.isEnabled = false
                    LoaderDialog.show(this)
                }
                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    binding.btnBuyPacks.isEnabled = true
                    showCustomSnackbar(this, binding.root, value.message ?: "Something went wrong.")
                }
            }
        }
    }

    companion object {
        const val EXTRA_SHIELD_COUNT = "extra_shield_count"
    }
}
