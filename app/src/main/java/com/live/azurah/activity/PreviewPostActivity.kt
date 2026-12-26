package com.live.azurah.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.viewpager2.widget.ViewPager2
import com.live.azurah.R
import com.live.azurah.adapter.PostMediaPagerAdapter
import com.live.azurah.databinding.ActivityPreviewPostBinding
import com.live.azurah.model.FullImageModel
import com.live.azurah.model.ImageVideoModel
import com.live.azurah.retrofit.ApiConstants
import com.live.azurah.util.ShowImagesDialogFragment
import com.live.azurah.util.colorOnlyHashtagsLine
import com.live.azurah.util.getPreference
import com.live.azurah.util.loadImage

class PreviewPostActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPreviewPostBinding
    private var list = ArrayList<ImageVideoModel>()
    private var desc = ""

    // Video handling commented out for now as requested
    /*
    private var player: androidx.media3.exoplayer.ExoPlayer? = null
    */

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPreviewPostBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = getColor(R.color.dashboard_background)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.toolbar.updatePadding(top = systemBars.top)
            binding.btnPost.updatePadding(bottom = (12 * resources.displayMetrics.density).toInt())
            insets
        }

        list = (intent.getSerializableExtra("images") as? ArrayList<ImageVideoModel>) ?: ArrayList()
        desc = intent.getStringExtra("desc") ?: ""

        setupUserInfo()
        setupDescription()
        setupMediaAdapter()
        initListener()
    }

    private fun setupUserInfo() {
        val username = getPreference("username", "")
        binding.tvName.text = if (username.isNotEmpty()) username else "gaurav"
        binding.tvTime.text = "Just now"

        val userImage = getPreference("image", "")
        if (userImage.isNotEmpty()) {
            binding.ivUserProfile.loadImage(
                ApiConstants.IMAGE_BASE_URL + userImage,
                placeholder = R.drawable.profile_icon
            )
        } else {
            binding.ivUserProfile.setImageResource(R.drawable.profile_icon)
        }
    }

    private fun setupDescription() {
        binding.tvDescription.text = colorOnlyHashtagsLine(desc, this)
    }

    private fun setupMediaAdapter() {
        val adapter = PostMediaPagerAdapter(this, list) { pos ->
            val imageList = list.filter { it.type == "1" }
                .map { FullImageModel(image = it.image, type = 0) } as ArrayList
            if (imageList.isNotEmpty() && pos in imageList.indices) {
                val fullImageDialog = ShowImagesDialogFragment.newInstance(imageList, pos)
                fullImageDialog.show(supportFragmentManager, "FullImageDialog")
            }
        }
        binding.vpPostImages.adapter = adapter

        if (list.size > 1) {
            binding.clImageCount.visibility = View.VISIBLE
            binding.tvCountBadge.text = "1/${list.size}"

            binding.vpPostImages.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)
                    binding.tvCountBadge.text = "${position + 1}/${list.size}"
                }
            })
        } else {
            binding.clImageCount.visibility = View.GONE
        }
    }

    private fun initListener() {
        with(binding) {
            backIcon.setOnClickListener {
                onBackPressedDispatcher.onBackPressed()
            }

            btnPost.setOnClickListener {
                startActivity(Intent(this@PreviewPostActivity, UploadActivity::class.java).apply {
                    putExtra("images", list)
                    putExtra("desc", desc)
                })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupUserInfo()
    }

    override fun onDestroy() {
        super.onDestroy()
        // releasePlayer() // Commented out with video support
    }

    /* Video methods commented out for now as requested
    private fun playVideo(video: String) { ... }
    private fun startPlayer(...) { ... }
    private fun releasePlayer() { ... }
    private fun pausePlayer() { ... }
    private fun resumePlayer() { ... }
    */
}