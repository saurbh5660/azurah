package com.live.azurah.activity

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.live.azurah.R
import com.live.azurah.databinding.ActivityLegalInfoBinding

class LegalInfoActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLegalInfoBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLegalInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = getColor(R.color.dashboard_primary)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            binding.toolbar.updatePadding(top = systemBars.top)
            view.updatePadding(
                left = systemBars.left,
                bottom = systemBars.bottom,
                right = systemBars.right,
                top = 0
            )
            insets
        }

        initListener()
    }

    private fun initListener() {
        with(binding){
            backIcon.setOnClickListener {
                onBackPressedDispatcher.onBackPressed()
            }

            clTerms.setOnClickListener {
                startActivity(Intent(this@LegalInfoActivity, ContentActivity::class.java).apply {
                    putExtra("type", 0)
                })
            }
            clPrivacy.setOnClickListener {
                startActivity(Intent(this@LegalInfoActivity, ContentActivity::class.java).apply {
                    putExtra("type", 1)
                })
            }
            clGuidelines.setOnClickListener {
                startActivity(Intent(this@LegalInfoActivity, ContentActivity::class.java).apply {
                    putExtra("type", 2)
                })
            }
        }
    }
}