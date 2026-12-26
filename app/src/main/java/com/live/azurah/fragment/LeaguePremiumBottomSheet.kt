package com.live.azurah.fragment

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.live.azurah.R
import com.live.azurah.activity.ContentActivity
import com.live.azurah.databinding.BottomSheetLeaguePremiumBinding
import com.live.azurah.listener.BillingUpdatesListener
import com.live.azurah.model.CommonResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.util.BillingManager
import com.live.azurah.util.gone
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.util.visible
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

@AndroidEntryPoint
class LeaguePremiumBottomSheet : BottomSheetDialogFragment(), BillingUpdatesListener {

    private var _binding: BottomSheetLeaguePremiumBinding? = null
    private val binding get() = _binding!!
    private val viewModel by viewModels<CommonViewModel>()

    private lateinit var billingManager: BillingManager
    private var monthlyProduct: ProductDetails? = null
    private var yearlyProduct: ProductDetails? = null
    private var monthlyOfferToken: String? = null
    private var yearlyOfferToken: String? = null
    private var isAnnualSelected = true
    private var monthlyPriceDisplay = ""
    private var annualPriceDisplay = ""
    private var monthlyTrialText: String? = "7 days"
    private var yearlyTrialText: String? = "7 days"

    var onSubscriptionActivated: (() -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetLeaguePremiumBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        val sheetDialog = dialog as? BottomSheetDialog ?: return
        val bottomSheet =
            sheetDialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.setBackgroundColor(Color.TRANSPARENT)
        bottomSheet?.let {
            BottomSheetBehavior.from(it).apply {
                state = BottomSheetBehavior.STATE_EXPANDED
                skipCollapsed = true
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        billingManager = BillingManager(requireActivity(), this)
        billingManager.startConnection()

        selectPlan(isAnnual = true)
        setupRedeemLink()

        binding.btnClose.setOnClickListener { dismiss() }
        binding.cardMonthly.setOnClickListener { selectPlan(isAnnual = false) }
        binding.cardAnnual.setOnClickListener { selectPlan(isAnnual = true) }

        binding.btnSubscribe.setOnClickListener {
            val targetProduct = if (isAnnualSelected) yearlyProduct else monthlyProduct
            val targetOfferToken = if (isAnnualSelected) yearlyOfferToken else monthlyOfferToken
            Log.d("BillingDebug", "Subscribe clicked: isAnnual=$isAnnualSelected, product=${targetProduct?.productId}, offerToken=${targetOfferToken?.take(12)}...")
            if (targetProduct != null) {
                billingManager.launchBillingFlow(requireActivity(), targetProduct, targetOfferToken)
            } else {
                val msg = if (isAnnualSelected) {
                    "Yearly plan is not available in Play Store yet."
                } else {
                    "Monthly plan is not available in Play Store yet."
                }
                showCustomSnackbar(requireActivity(), binding.root, msg)
            }
        }

        binding.tvRestore.setOnClickListener {
            LoaderDialog.show(requireActivity())
            billingManager.queryExistingPurchases { purchases ->
                activity?.runOnUiThread {
                    val activePurchase = purchases.firstOrNull {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED
                    }
                    if (activePurchase != null) {
                        if (!activePurchase.isAcknowledged) {
                            acknowledgePurchase(activePurchase)
                        } else {
                            updateSubscription(activePurchase.purchaseToken)
                        }
                    } else {
                        LoaderDialog.dismiss()
                        showCustomSnackbar(
                            requireActivity(),
                            binding.root,
                            "No active subscription found."
                        )
                    }
                }
            }
        }

        binding.btnWelcomeContinue.setOnClickListener {
            dismiss()
            onSubscriptionActivated?.invoke()
        }
    }

    private fun selectPlan(isAnnual: Boolean) {
        isAnnualSelected = isAnnual
        if (isAnnual) {
            binding.cardAnnual.setBackgroundResource(R.drawable.bg_league_plan_selected)
            binding.cardMonthly.setBackgroundResource(R.drawable.bg_league_plan_unselected)
        } else {
            binding.cardAnnual.setBackgroundResource(R.drawable.bg_league_plan_unselected)
            binding.cardMonthly.setBackgroundResource(R.drawable.bg_league_plan_selected)
        }
        Log.d(
            "BillingDebug",
            "Bound UI: monthly=${monthlyProduct?.productId} ($monthlyPriceDisplay, trial=$monthlyTrialText), yearly=${yearlyProduct?.productId} ($annualPriceDisplay, trial=$yearlyTrialText)"
        )
        updateCtaAndTerms()
    }

    private fun updateCtaAndTerms() {
        val trial = if (isAnnualSelected) yearlyTrialText else monthlyTrialText
        binding.btnSubscribe.text = if (!trial.isNullOrBlank()) {
            "Start $trial free trial"
        } else {
            "Subscribe"
        }
        setupTermsText()
    }

    private fun setupRedeemLink() {
        val text = "Have a code? Redeem it"
        val spannable = SpannableString(text)
        val start = text.indexOf("Redeem it")
        if (start >= 0) {
            spannable.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) {
                    val playIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/redeem")
                    )
                    startActivity(playIntent)
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.color = Color.parseColor("#0068A5")
                    ds.isUnderlineText = false
                    ds.typeface = Typeface.create(ds.typeface, Typeface.BOLD)
                }
            }, start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        binding.tvRedeemCode.text = spannable
        binding.tvRedeemCode.movementMethod = LinkMovementMethod.getInstance()
        binding.tvRedeemCode.highlightColor =
            ContextCompat.getColor(requireContext(), android.R.color.transparent)
    }

    private fun setupTermsText() {
        val priceValue = if (isAnnualSelected) annualPriceDisplay else monthlyPriceDisplay
        val periodSuffix = if (isAnnualSelected) "a year" else "a month"
        val priceText = if (priceValue.isNotBlank()) "$priceValue $periodSuffix" else periodSuffix
        val trial = if (isAnnualSelected) yearlyTrialText else monthlyTrialText
        val leadText = if (!trial.isNullOrBlank()) {
            "Free for $trial, then $priceText."
        } else {
            "Billed at $priceText."
        }
        val fullText =
            "$leadText Renews automatically. Cancel anytime in your Play Store settings. By continuing you agree to our Terms of Use and Privacy Policy."
        val spannable = SpannableString(fullText)
        val linkColor = Color.parseColor("#0068A5")

        val termsStart = fullText.indexOf("Terms of Use")
        if (termsStart >= 0) {
            spannable.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) {
                    startActivity(Intent(requireContext(), ContentActivity::class.java).apply {
                        putExtra("type", 0)
                    })
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.color = linkColor
                    ds.isUnderlineText = false
                    ds.typeface = Typeface.create(ds.typeface, Typeface.BOLD)
                }
            }, termsStart, termsStart + "Terms of Use".length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val privacyStart = fullText.indexOf("Privacy Policy")
        if (privacyStart >= 0) {
            spannable.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) {
                    startActivity(Intent(requireContext(), ContentActivity::class.java).apply {
                        putExtra("type", 1)
                    })
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.color = linkColor
                    ds.isUnderlineText = false
                    ds.typeface = Typeface.create(ds.typeface, Typeface.BOLD)
                }
            }, privacyStart, privacyStart + "Privacy Policy".length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        binding.tvTermsDisclaimer.text = spannable
        binding.tvTermsDisclaimer.movementMethod = LinkMovementMethod.getInstance()
        binding.tvTermsDisclaimer.highlightColor =
            ContextCompat.getColor(requireContext(), android.R.color.transparent)
    }

    override fun onProductDetailsFetched(productDetailsList: List<ProductDetails>) {
        activity?.runOnUiThread {
            if (productDetailsList.isEmpty() || _binding == null) return@runOnUiThread

            for (product in productDetailsList) {
                val pid = product.productId.lowercase(Locale.ROOT)
                val offers = product.subscriptionOfferDetails.orEmpty()
                if (offers.isEmpty()) continue

                // Prefer free-trial offer for checkout; use base plan (offerId == null) for standard recurring price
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
                        binding.tvYearlyPrice.text = phase.formattedPrice
                        binding.tvYearlySub.text = formatMonthlyEquivalent(
                            phase.priceAmountMicros,
                            phase.priceCurrencyCode
                        )
                    }
                } else if (isMonthlyProduct) {
                    monthlyProduct = product
                    monthlyOfferToken = checkoutOffer.offerToken
                    monthlyTrialText = formatTrialDuration(trialPhase?.billingPeriod)
                    recurringPhase?.let { phase ->
                        monthlyPriceDisplay = phase.formattedPrice
                        binding.tvMonthlyPrice.text = phase.formattedPrice
                    }
                }
            }

            if (yearlyProduct == null && monthlyProduct != null) {
                selectPlan(isAnnual = false)
            } else {
                updateCtaAndTerms()
            }

            Log.d(
                "BillingDebug",
                "Bound UI: monthly=${monthlyProduct?.productId} ($monthlyPriceDisplay, trial=$monthlyTrialText), yearly=${yearlyProduct?.productId} ($annualPriceDisplay, trial=$yearlyTrialText)"
            )
        }
    }

    private fun formatTrialDuration(billingPeriod: String?): String? {
        if (billingPeriod.isNullOrBlank()) return null
        val p = billingPeriod.uppercase(Locale.ROOT)
        return when {
            p == "P7D" || p == "P1W" -> "7 day"
            p.startsWith("P") && p.endsWith("D") -> "${p.drop(1).dropLast(1)} day"
            p.startsWith("P") && p.endsWith("W") -> {
                val weeks = p.drop(1).dropLast(1).toIntOrNull() ?: 1
                "${weeks * 7} day"
            }
            p.startsWith("P") && p.endsWith("M") -> "${p.drop(1).dropLast(1)} month"
            else -> null
        }
    }

    private fun formatMonthlyEquivalent(annualMicros: Long, currencyCode: String): String {
        if (annualMicros <= 0L) return "per year"
        return try {
            val monthlyValue = annualMicros / 1_000_000.0 / 12.0
            val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault())
            formatter.currency = Currency.getInstance(currencyCode)
            "${formatter.format(monthlyValue)} a month"
        } catch (_: Exception) {
            "per year"
        }
    }

    override fun onPurchasesUpdated(purchases: List<Purchase>) {
        for (purchase in purchases) {
            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                acknowledgePurchase(purchase)
            }
        }
    }

    private fun acknowledgePurchase(purchase: Purchase) {
        if (purchase.isAcknowledged) {
            updateSubscription(purchase.purchaseToken)
            return
        }
        activity?.runOnUiThread { LoaderDialog.show(requireActivity()) }
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingManager.billingClient.acknowledgePurchase(params) { result ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                lifecycleScope.launch {
                    updateSubscription(purchase.purchaseToken)
                }
            } else {
                activity?.runOnUiThread { LoaderDialog.dismiss() }
            }
        }
    }

    private fun updateSubscription(purchaseToken: String) {
        val map = hashMapOf("purchase_token" to purchaseToken)
        viewModel.updateSubscription(map, requireActivity()).observe(viewLifecycleOwner) { value ->
            when (value.status) {
                Status.SUCCESS -> {
                    LoaderDialog.dismiss()
                    if (value.data is CommonResponse) {
                        binding.llPlansContainer.gone()
                        binding.llWelcomePremium.visible()
                    }
                }

                Status.LOADING -> {
                    LoaderDialog.show(requireActivity())
                }

                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    showCustomSnackbar(requireActivity(), binding.root, value.message.toString())
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
