package com.live.azurah.activity

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.live.azurah.R
import com.live.azurah.databinding.ActivitySubscriptionBinding
import com.live.azurah.fragment.ViewMoreFragment
import com.live.azurah.listener.BillingUpdatesListener
import com.live.azurah.model.CommonResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Resource
import com.live.azurah.retrofit.Status
import com.live.azurah.util.BillingManager
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale

@AndroidEntryPoint
class SubscriptionActivity : AppCompatActivity(), BillingUpdatesListener, Observer<Resource<Any>> {
    private lateinit var binding: ActivitySubscriptionBinding
    private lateinit var billingManager: BillingManager
    private var monthlyProduct: ProductDetails? = null
    private var yearlyProduct: ProductDetails? = null
    private var monthlyOfferToken: String? = null
    private var yearlyOfferToken: String? = null
    private var isAnnualSelected: Boolean = true
    private var annualPriceDisplay: String = "£39.99"
    private var annualMonthlyEquivDisplay: String = "£3.33"
    private var monthlyPriceDisplay: String = "£4.99"
    private var monthlyTrialText: String? = "7 days"
    private var yearlyTrialText: String? = "7 days"

    private val viewModel by viewModels<CommonViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySubscriptionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = Color.parseColor("#04396B")
        window.navigationBarColor = getColor(R.color.white)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            binding.toolbar.updatePadding(
                top = systemBars.top + (8 * resources.displayMetrics.density).toInt()
            )
            view.updatePadding(
                left = systemBars.left,
                bottom = systemBars.bottom,
                right = systemBars.right,
                top = 0
            )
            insets
        }
        initListener()
        selectPlan(isAnnual = true)
        billingManager = BillingManager(this, this)
        billingManager.startConnection()
    }

    private fun initListener() {
        with(binding) {
            setSpannableText(this@SubscriptionActivity, tvTerms)

            backIcon.setOnClickListener {
                onBackPressedDispatcher.onBackPressed()
            }

            btnMoreInfo.setOnClickListener {
                replaceViewFragment(ViewMoreFragment())
            }

            cardAnnual.setOnClickListener {
                selectPlan(isAnnual = true)
            }

            cardMonthly.setOnClickListener {
                selectPlan(isAnnual = false)
            }

            btnEdit1.setOnClickListener {
                val targetProduct = if (isAnnualSelected) {
                    yearlyProduct ?: monthlyProduct
                } else {
                    monthlyProduct ?: yearlyProduct
                }
                val targetOfferToken = if (isAnnualSelected) {
                    yearlyOfferToken ?: monthlyOfferToken
                } else {
                    monthlyOfferToken ?: yearlyOfferToken
                }

                if (targetProduct != null) {
                    billingManager.launchBillingFlow(
                        this@SubscriptionActivity,
                        targetProduct,
                        targetOfferToken
                    )
                } else {
                    showCustomSnackbar(this@SubscriptionActivity, it, "Product not loaded.")
                }
            }

            tvRestorePurchases.setOnClickListener { view ->
                LoaderDialog.show(this@SubscriptionActivity)
                billingManager.queryExistingPurchases { purchases ->
                    runOnUiThread {
                        val activePurchase = purchases.firstOrNull {
                            it.purchaseState == Purchase.PurchaseState.PURCHASED
                        }
                        if (activePurchase != null) {
                            if (!activePurchase.isAcknowledged) {
                                acknowledgePurchase(activePurchase)
                            } else {
                                val startDate = formatDate(activePurchase.purchaseTime)
                                val endDate = formatDate(getSubscriptionExpiryDate(activePurchase))
                                updateSubscription(startDate, endDate, activePurchase.purchaseToken)
                            }
                        } else {
                            LoaderDialog.dismiss()
                            showCustomSnackbar(
                                this@SubscriptionActivity,
                                view,
                                "No active subscription found."
                            )
                        }
                    }
                }
            }
        }
    }

    private fun selectPlan(isAnnual: Boolean) {
        isAnnualSelected = isAnnual
        with(binding) {
            if (isAnnual) {
                ivRadioAnnual.setImageResource(R.drawable.ic_sub_radio_checked)
                ivRadioMonthly.setImageResource(R.drawable.ic_sub_radio_unchecked)
                cardAnnual.setBackgroundResource(R.drawable.bg_sub_plan_selected)
                cardMonthly.setBackgroundResource(R.drawable.bg_sub_plan_unselected)
                val trial = yearlyTrialText
                tvTrialDisclaimer.text = if (!trial.isNullOrBlank()) {
                    "Free for $trial, then $annualPriceDisplay/year ($annualMonthlyEquivDisplay/month). Cancel\nanytime"
                } else {
                    "$annualPriceDisplay/year ($annualMonthlyEquivDisplay/month). Cancel\nanytime"
                }
                btnEdit1.text = if (!trial.isNullOrBlank()) "Start $trial free trial" else "Subscribe"
            } else {
                ivRadioAnnual.setImageResource(R.drawable.ic_sub_radio_unchecked)
                ivRadioMonthly.setImageResource(R.drawable.ic_sub_radio_checked)
                cardAnnual.setBackgroundResource(R.drawable.bg_sub_plan_unselected)
                cardMonthly.setBackgroundResource(R.drawable.bg_sub_plan_selected)
                val trial = monthlyTrialText
                tvTrialDisclaimer.text = if (!trial.isNullOrBlank()) {
                    "Free for $trial, then $monthlyPriceDisplay/month. Cancel\nanytime"
                } else {
                    "$monthlyPriceDisplay/month. Cancel\nanytime"
                }
                btnEdit1.text = if (!trial.isNullOrBlank()) "Start $trial free trial" else "Subscribe"
            }
        }
    }

    private fun setSpannableText(context: Context, textView: TextView) {
        val fullText = "By continuing you agree to our\nTerms and Privacy Policy."
        val spannable = SpannableString(fullText)

        val termsText = "Terms"
        val privacyText = "Privacy Policy."

        val termsStart = fullText.indexOf(termsText)
        val termsEnd = termsStart + termsText.length
        val privacyStart = fullText.indexOf(privacyText)
        val privacyEnd = privacyStart + privacyText.length

        val linkColor = Color.parseColor("#0369A1")

        val termsClickable = object : ClickableSpan() {
            override fun onClick(widget: View) {
                context.startActivity(Intent(context, ContentActivity::class.java).apply {
                    putExtra("type", 0)
                })
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = false
                ds.color = linkColor
                ds.typeface = Typeface.create(ds.typeface, Typeface.BOLD)
            }
        }

        val privacyClickable = object : ClickableSpan() {
            override fun onClick(widget: View) {
                context.startActivity(Intent(context, ContentActivity::class.java).apply {
                    putExtra("type", 1)
                })
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = false
                ds.color = linkColor
                ds.typeface = Typeface.create(ds.typeface, Typeface.BOLD)
            }
        }

        if (termsStart >= 0) {
            spannable.setSpan(termsClickable, termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        if (privacyStart >= 0) {
            spannable.setSpan(
                privacyClickable,
                privacyStart,
                privacyEnd,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        textView.text = spannable
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.highlightColor = ContextCompat.getColor(context, android.R.color.transparent)
    }

    override fun onPurchasesUpdated(purchases: List<Purchase>) {
        for (purchase in purchases) {
            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                acknowledgePurchase(purchase)
            }
        }
    }

    override fun onProductDetailsFetched(productDetailsList: List<ProductDetails>) {
        runOnUiThread {
            if (productDetailsList.isEmpty() || isFinishing || isDestroyed) return@runOnUiThread

            for (product in productDetailsList) {
                val pid = product.productId.lowercase(Locale.ROOT)
                val offers = product.subscriptionOfferDetails.orEmpty()
                if (offers.isEmpty()) continue

                val trialOffer = offers.firstOrNull { offer ->
                    offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
                }
                val baseOffer = offers.firstOrNull { it.offerId == null }
                val checkoutOffer = trialOffer ?: baseOffer ?: offers.firstOrNull() ?: continue

                val trialPhase = checkoutOffer.pricingPhases.pricingPhaseList.firstOrNull {
                    it.priceAmountMicros == 0L
                }
                val recurringPhase = (baseOffer ?: checkoutOffer).pricingPhases.pricingPhaseList.lastOrNull {
                    it.priceAmountMicros > 0L
                } ?: checkoutOffer.pricingPhases.pricingPhaseList.lastOrNull()

                val isYearlyProduct =
                    pid == "bible_annual" || pid == "bible_yearly" || pid.contains("annual") || pid.contains("year")
                val isMonthlyProduct =
                    pid == "bible_monthly" || (!isYearlyProduct && pid.contains("month"))

                if (isYearlyProduct) {
                    yearlyProduct = product
                    yearlyOfferToken = checkoutOffer.offerToken
                    yearlyTrialText = formatTrialDuration(trialPhase?.billingPeriod)
                    recurringPhase?.let { phase ->
                        annualPriceDisplay = phase.formattedPrice
                        annualMonthlyEquivDisplay = formatMonthlyEquivalent(
                            phase.priceAmountMicros,
                            phase.priceCurrencyCode
                        )
                        binding.tvAnnualPricePerMonth.text = phase.formattedPrice
                        binding.tvAnnualBilled.text = "${phase.formattedPrice} billed annually"
                    }
                } else if (isMonthlyProduct) {
                    monthlyProduct = product
                    monthlyOfferToken = checkoutOffer.offerToken
                    monthlyTrialText = formatTrialDuration(trialPhase?.billingPeriod)
                    recurringPhase?.let { phase ->
                        monthlyPriceDisplay = phase.formattedPrice
                        binding.tvMonthlyPricePerMonth.text = phase.formattedPrice
                        binding.tvMonthlyBilled.text = "${phase.formattedPrice} billed monthly"
                    }
                }
            }

            selectPlan(isAnnualSelected)
        }
    }

    private fun formatTrialDuration(billingPeriod: String?): String? {
        if (billingPeriod.isNullOrBlank()) return null
        val p = billingPeriod.uppercase(Locale.ROOT)
        return when {
            p == "P7D" || p == "P1W" -> "7 days"
            p.startsWith("P") && p.endsWith("D") -> "${p.drop(1).dropLast(1)} days"
            p.startsWith("P") && p.endsWith("W") -> {
                val weeks = p.drop(1).dropLast(1).toIntOrNull() ?: 1
                "${weeks * 7} days"
            }
            p.startsWith("P") && p.endsWith("M") -> "${p.drop(1).dropLast(1)} month"
            else -> null
        }
    }

    private fun formatMonthlyEquivalent(annualMicros: Long, currencyCode: String): String {
        if (annualMicros <= 0L) return annualPriceDisplay
        return try {
            val monthlyValue = annualMicros / 1_000_000.0 / 12.0
            val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault())
            formatter.currency = Currency.getInstance(currencyCode)
            formatter.format(monthlyValue)
        } catch (_: Exception) {
            annualPriceDisplay
        }
    }

    private fun acknowledgePurchase(purchase: Purchase) {
        if (purchase.isAcknowledged) {
            val startDate = formatDate(purchase.purchaseTime)
            val endDate = formatDate(getSubscriptionExpiryDate(purchase))
            updateSubscription(startDate, endDate, purchase.purchaseToken)
            return
        }

        runOnUiThread {
            LoaderDialog.show(this@SubscriptionActivity)
        }

        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        billingManager.billingClient.acknowledgePurchase(params) { result ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                lifecycleScope.launch {
                    val startDate = formatDate(purchase.purchaseTime)
                    val endDate = formatDate(getSubscriptionExpiryDate(purchase))
                    updateSubscription(startDate, endDate, purchase.purchaseToken)
                }
            } else {
                runOnUiThread {
                    LoaderDialog.dismiss()
                }
            }
        }
    }

    private fun getSubscriptionExpiryDate(purchase: Purchase): Long {
        val isYearlyPurchase = isAnnualSelected || purchase.products.any {
            it.contains("year", ignoreCase = true) || it.contains("annual", ignoreCase = true)
        }
        return try {
            val purchaseTime = purchase.purchaseTime
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = purchaseTime
            if (isYearlyPurchase) {
                calendar.add(Calendar.YEAR, 1)
            } else {
                calendar.add(Calendar.MONTH, 1)
            }
            calendar.timeInMillis
        } catch (e: Exception) {
            val days = if (isYearlyPurchase) 365L else 30L
            purchase.purchaseTime + (days * 24 * 60 * 60 * 1000)
        }
    }

    private fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    private fun replaceViewFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(binding.clMainSubscription.id, fragment)
            .addToBackStack(null)
            .commit()
    }

    override fun onChanged(value: Resource<Any>) {
        when (value.status) {
            Status.SUCCESS -> {
                LoaderDialog.dismiss()
                when (value.data) {
                    is CommonResponse -> {
                        showCustomSnackbar(
                            this@SubscriptionActivity,
                            binding.root,
                            "Subscription purchased successfully."
                        )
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

    private fun updateSubscription(startDate: String, endDate: String, purchaseToken: String) {
        val map = HashMap<String, String>()
        map["purchase_token"] = purchaseToken
        viewModel.updateSubscription(map, this).observe(this, this)
    }
}
