package com.live.azurah.activity

import HashtagAdapter
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.live.azurah.R
import com.live.azurah.adapter.PostMediaPagerAdapter
import com.live.azurah.databinding.ActivityAddPostBinding
import com.live.azurah.databinding.RoyaltyFreeDialogBinding
import com.live.azurah.fragment.HashTagFragment
import com.live.azurah.model.FullImageModel
import com.live.azurah.model.HashTagResponse
import com.live.azurah.model.ImageVideoModel
import com.live.azurah.retrofit.Status
import com.live.azurah.util.ImagePickerActivity
import com.live.azurah.util.ShowImagesDialogFragment
import com.live.azurah.util.containsBannedWord
import com.live.azurah.util.getPreference
import com.live.azurah.util.gone
import com.live.azurah.util.savePreference
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.util.visible
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AddPostActivity : ImagePickerActivity() {

    private lateinit var binding: ActivityAddPostBinding
    private var list = ArrayList<ImageVideoModel>()
    private lateinit var mediaPagerAdapter: PostMediaPagerAdapter
    private lateinit var hashtagAdapter: HashtagAdapter
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<View>
    private val viewModel by viewModels<CommonViewModel>()
    private var hashtagJob: Job? = null
    private var isInsertingHashtag = false
    var hashTagList = ArrayList<HashTagResponse.Body.Data>()

    // Video handling commented out for now as requested
    /*
    private var isVideo = false
    private var player: androidx.media3.exoplayer.ExoPlayer? = null
    */

    override fun selectedImage(imagePath: String?, code: Int) {
        hideChooseSourceSheet()

        /* Video selection commented out for now as requested
        if (code == 10 || code == 11) {
            val width = binding.flMediaContainer.width
            val height = binding.flMediaContainer.height
            val thumb = createVideoThumb(this, imagePath.toUri(), width, height)
            if (list.size < 3) {
                list.add(ImageVideoModel(image = thumb, video = imagePath, type = "2"))
            }
        } else {
        */
        if (!imagePath.isNullOrEmpty()) {
            if (list.size < 3) {
                list.add(ImageVideoModel(image = imagePath, type = "1"))
            }
        }
        // }

        mediaPagerAdapter.notifyDataSetChanged()
        if (list.isNotEmpty()) {
            binding.vpMedia.setCurrentItem(list.size - 1, true)
        }
        updateMediaUi()
        updatePostButtonState()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddPostBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = getColor(R.color.white)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            view.updatePadding(
                left = systemBars.left,
                bottom = systemBars.bottom,
                right = systemBars.right,
                top = systemBars.top
            )
            insets
        }

        bottomSheetBehavior = BottomSheetBehavior.from(binding.inPost.clPostSheet)
        ViewCompat.setOnApplyWindowInsetsListener(binding.inPost.clPostSheet) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                systemBars.bottom
            )
            insets
        }

        list.clear()

        setupMediaAdapter()
        setupHashtagAdapter()
        initBottomSheetBehavior()
        initListener()
        updateMediaUi()
        updatePostButtonState()

        /* Music disclaimer dialog commented out as requested
        val dontShowAgain = getPreference("showAgain", false)
        if (!dontShowAgain) {
            confirmationDialog()
        }
        */
    }

    private fun setupMediaAdapter() {
        mediaPagerAdapter = PostMediaPagerAdapter(this, list) { pos ->
            // Tap image to open full screen zoom preview
            val imageList = list.filter { it.type == "1" }
                .map { FullImageModel(image = it.image, type = 0) } as ArrayList
            if (imageList.isNotEmpty() && pos in imageList.indices) {
                val fullImageDialog = ShowImagesDialogFragment.newInstance(imageList, pos)
                fullImageDialog.show(supportFragmentManager, "FullImageDialog")
            }
        }
        binding.vpMedia.adapter = mediaPagerAdapter
    }

    private fun setupHashtagAdapter() {
        hashtagAdapter = HashtagAdapter(ArrayList()) { hashtag ->
            insertHashtagIntoEditText(hashtag.name ?: "")
        }
        binding.rvHashTag.adapter = hashtagAdapter
        binding.rvHashTag.visibility = View.GONE
    }

    private fun updateMediaUi() {
        binding.tvMediaCount.text = "${list.size}/3"
        if (list.isEmpty()) {
            binding.clEmptyMedia.visibility = View.VISIBLE
            binding.clPopulatedMedia.visibility = View.GONE
            binding.btnDashedAdd.visibility = View.VISIBLE
        } else {
            binding.clEmptyMedia.visibility = View.GONE
            binding.clPopulatedMedia.visibility = View.VISIBLE
            binding.btnDashedAdd.visibility = if (list.size < 3) View.VISIBLE else View.GONE
        }
    }

    private fun initBottomSheetBehavior() {
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
        bottomSheetBehavior.isHideable = true
        bottomSheetBehavior.skipCollapsed = true
        binding.inPost.clPostSheet.visibility = View.GONE
        binding.viewScrim.visibility = View.GONE

        bottomSheetBehavior.addBottomSheetCallback(object :
            BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                when (newState) {
                    BottomSheetBehavior.STATE_HIDDEN -> {
                        binding.inPost.clPostSheet.visibility = View.GONE
                        binding.viewScrim.visibility = View.GONE
                    }
                    BottomSheetBehavior.STATE_EXPANDED -> {
                        binding.inPost.clPostSheet.visibility = View.VISIBLE
                        binding.viewScrim.visibility = View.VISIBLE
                    }
                    BottomSheetBehavior.STATE_COLLAPSED -> {
                        binding.inPost.clPostSheet.visibility = View.GONE
                        binding.viewScrim.visibility = View.GONE
                        bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
                    }
                }
            }

            override fun onSlide(bottomSheet: View, slideOffset: Float) {
                if (slideOffset > 0) {
                    binding.viewScrim.visibility = View.VISIBLE
                    binding.viewScrim.alpha = slideOffset
                } else {
                    binding.viewScrim.visibility = View.GONE
                }
            }
        })
    }

    private fun openChooseSourceSheet() {
        binding.viewScrim.visibility = View.VISIBLE
        binding.viewScrim.alpha = 1.0f
        binding.inPost.clPostSheet.visibility = View.VISIBLE
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
    }

    private fun hideChooseSourceSheet() {
        bottomSheetBehavior.state = BottomSheetBehavior.STATE_HIDDEN
        binding.inPost.clPostSheet.visibility = View.GONE
        binding.viewScrim.visibility = View.GONE
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun initListener() {
        with(binding) {
            backIcon.setOnClickListener {
                onBackPressedDispatcher.onBackPressed()
            }

            clEmptyMedia.setOnClickListener {
                openChooseSourceSheet()
            }

            btnDashedAdd.setOnClickListener {
                if (list.size < 3) {
                    openChooseSourceSheet()
                }
            }

            btnDeletePhoto.setOnClickListener {
                val currentPos = vpMedia.currentItem
                if (currentPos in list.indices) {
                    list.removeAt(currentPos)
                    mediaPagerAdapter.notifyDataSetChanged()
                    updateMediaUi()
                    updatePostButtonState()
                }
            }

            viewScrim.setOnClickListener {
                hideChooseSourceSheet()
            }

            inPost.btnCancel.setOnClickListener {
                hideChooseSourceSheet()
            }

            inPost.clCamera.setOnClickListener {
                hideChooseSourceSheet()
                /* Video mode commented out for now as requested
                if (isVideo) {
                    askStorageManagerPermission(this@AddPostActivity, 10, true, 2)
                } else {
                */
                askStorageManagerPermission(this@AddPostActivity, 98, false, 2)
                // }
            }

            inPost.clGallery.setOnClickListener {
                hideChooseSourceSheet()
                /* Video mode commented out for now as requested
                if (isVideo) {
                    askStorageManagerPermission(this@AddPostActivity, 11, true, 2)
                } else {
                */
                askStorageManagerPermission(this@AddPostActivity, 99, false, 2)
                // }
            }

            tvSeeMore.setOnClickListener {
                replaceFragment(HashTagFragment())
            }

            // Preview Post button - opens PreviewPostActivity directly without opening caption activity
            btnPreview.setOnClickListener {
                if (containsBannedWord(etDes.text.toString().trim())) {
                    showCustomSnackbar(
                        this@AddPostActivity,
                        it,
                        "Your post contains banned or inappropriate words. Please remove them before posting."
                    )
                    return@setOnClickListener
                }

                val description = etDes.text.toString().trim()
                val hashtags = etDes1.text.toString().trim()

                val combinedText = if (hashtags.isNotEmpty()) {
                    if (description.isNotEmpty()) {
                        "$description\n$hashtags"
                    } else {
                        hashtags
                    }
                } else {
                    description
                }

                startActivity(
                    Intent(
                        this@AddPostActivity,
                        PreviewPostActivity::class.java
                    ).apply {
                        putExtra("images", list)
                        putExtra("desc", combinedText)
                    }
                )
            }

            etDes.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    updatePostButtonState()
                    updateWordCount(s)
                }
            })

            etDes1.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    if (isInsertingHashtag) return

                    val text = s.toString()

                    // Prevent text entry without # at the beginning of each hashtag
                    if (count == 1 && s?.get(start) != '#' && s?.get(start) != ' ') {
                        if (start == 0 || (start > 0 && text[start - 1] == ' ')) {
                            etDes1.removeTextChangedListener(this)
                            val beforeText = text.substring(0, start)
                            val afterText = text.substring(start + 1)
                            etDes1.setText(beforeText + afterText)
                            etDes1.setSelection(start)
                            etDes1.addTextChangedListener(this)
                            return
                        }
                    }

                    // Prevent spaces within hashtag words (between # and space)
                    if (count == 1 && s?.get(start) == ' ') {
                        val lastHashIndex = text.substring(0, start).lastIndexOf('#')
                        if (lastHashIndex != -1) {
                            val spaceAfterThisHashtag = text.indexOf(' ', lastHashIndex)
                            if (spaceAfterThisHashtag == -1 || spaceAfterThisHashtag > start) {
                                val beforeText = text.substring(0, start)
                                val afterText = text.substring(start + 1)
                                etDes1.removeTextChangedListener(this)
                                etDes1.setText(beforeText + afterText)
                                etDes1.setSelection(start)
                                etDes1.addTextChangedListener(this)
                                return
                            }
                        }
                    }

                    // Regular hashtag search logic
                    if (text.contains("#") && text.isNotEmpty()) {
                        val lastHashSymbol = text.lastIndexOf('#')
                        val spaceAfterHashtag = text.indexOf(' ', lastHashSymbol)
                        val endOfCurrentHashtag =
                            if (spaceAfterHashtag != -1) spaceAfterHashtag else text.length

                        val searchQuery = text.substring(lastHashSymbol + 1, endOfCurrentHashtag)

                        if (searchQuery.isNotEmpty()) {
                            searchHashtagsWithDebounce(searchQuery)
                        } else {
                            rvHashTag.visibility = View.GONE
                            hashtagJob?.cancel()
                        }
                    } else {
                        rvHashTag.visibility = View.GONE
                        hashtagJob?.cancel()
                    }
                }

                override fun afterTextChanged(s: Editable?) {}
            })
        }
    }

    private fun searchHashtagsWithDebounce(searchQuery: String) {
        hashtagJob?.cancel()
        hashtagJob = MainScope().launch {
            delay(500)

            val map = HashMap<String, String>()
            map["limit"] = "20"
            map["page"] = "1"
            map["search_string"] = searchQuery

            viewModel.getHashTagList(map, this@AddPostActivity).observe(this@AddPostActivity) { resource ->
                when (resource.status) {
                    Status.LOADING -> {}
                    Status.SUCCESS -> {
                        when (resource.data) {
                            is HashTagResponse -> {
                                val res = resource.data.body?.data ?: ArrayList()
                                hashTagList = res as ArrayList

                                if (res.isNotEmpty()) {
                                    val limitedList = if (res.size > 3) {
                                        binding.tvSeeMore.visible()
                                        res.subList(0, 3)
                                    } else {
                                        binding.tvSeeMore.gone()
                                        res
                                    }
                                    hashtagAdapter.updateList(limitedList)
                                    binding.rvHashTag.visibility = View.VISIBLE
                                } else {
                                    binding.tvSeeMore.gone()
                                    binding.rvHashTag.visibility = View.GONE
                                }
                            }
                        }
                    }
                    Status.ERROR -> {
                        binding.rvHashTag.visibility = View.GONE
                    }
                }
            }
        }
    }

    fun insertHashtagIntoEditText(tag: String) {
        isInsertingHashtag = true

        val currentText = binding.etDes1.text.toString()
        val lastHashSymbol = currentText.lastIndexOf('#')

        if (lastHashSymbol != -1) {
            val spaceAfterLastHashtag = currentText.indexOf(' ', lastHashSymbol)
            if (spaceAfterLastHashtag != -1) {
                val newText = currentText.substring(0, lastHashSymbol) + "#$tag " + currentText.substring(spaceAfterLastHashtag + 1)
                binding.etDes1.setText(newText)
                binding.etDes1.setSelection(lastHashSymbol + tag.length + 2)
            } else {
                val newText = currentText.substring(0, lastHashSymbol) + "#$tag "
                binding.etDes1.setText(newText)
                binding.etDes1.setSelection(newText.length)
            }
        } else {
            val newText = if (currentText.isEmpty()) {
                "#$tag "
            } else {
                if (currentText.last() == ' ') {
                    "$currentText#$tag "
                } else {
                    "$currentText #$tag "
                }
            }
            binding.etDes1.setText(newText)
            binding.etDes1.setSelection(newText.length)
        }

        binding.rvHashTag.visibility = View.GONE
        binding.tvSeeMore.gone()

        binding.etDes1.post {
            isInsertingHashtag = false
        }
    }

    private fun updatePostButtonState() {
        if (binding.etDes.text.toString().trim().isNotEmpty() && list.isNotEmpty()) {
            binding.btnPreview.backgroundTintList = getColorStateList(R.color.badges_navy_mid)
            binding.btnPreview.isEnabled = true
        } else {
            binding.btnPreview.backgroundTintList = getColorStateList(R.color.button_grey)
            binding.btnPreview.isEnabled = false
        }
    }

    private fun updateWordCount(s: Editable?) {
        if (s.toString().trim().isNotEmpty()) {
            val wordCount = countWords(s.toString())
            binding.tvWords.text = (50 - wordCount).toString() + " words"
            if (wordCount > 50) {
                val trimmedText = trimToWordLimit(s.toString(), 50)
                binding.etDes.setText(trimmedText)
                binding.etDes.setSelection(trimmedText.length)
            }
        } else {
            binding.tvWords.text = "50 words"
        }
    }

    private fun countWords(text: String): Int {
        val words = text.trim().split("\\s+".toRegex())
        return words.size
    }

    private fun trimToWordLimit(text: String, limit: Int): String {
        val words = text.trim().split("\\s+".toRegex())
        return words.take(limit).joinToString(" ")
    }

    fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, fragment)
            .addToBackStack(null)
            .commit()
    }

    override fun onDestroy() {
        super.onDestroy()
        hashtagJob?.cancel()
        // releasePlayer() // Commented out with video support
    }

    override fun onResume() {
        super.onResume()
        // resumePlayer() // Commented out with video support
    }

    override fun onPause() {
        super.onPause()
        // pausePlayer() // Commented out with video support
    }

    /* Music disclaimer dialog commented out as requested
    private fun confirmationDialog() {
        val customDialog = Dialog(this)
        customDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val confirmationBinding = RoyaltyFreeDialogBinding.inflate(layoutInflater)
        customDialog.setContentView(confirmationBinding.root)
        customDialog.window?.setGravity(Gravity.CENTER)
        customDialog.setCancelable(false)
        customDialog.setCanceledOnTouchOutside(false)
        customDialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        customDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        confirmationBinding.tvNo.setOnClickListener {
            customDialog.dismiss()
            savePreference("showAgain", true)
        }

        confirmationBinding.tvYes.setOnClickListener {
            customDialog.dismiss()
        }
        customDialog.show()
    }
    */

    /* Video player and thumbnail generation commented out for now as requested
    private fun createVideoThumb(context: Context, uri: Uri, viewWidth: Int, viewHeight: Int): String? {
        return try {
            val mediaMetadataRetriever = MediaMetadataRetriever().apply {
                setDataSource(context, uri)
            }
            val originalBitmap = mediaMetadataRetriever.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: throw Exception("Failed to capture video frame")

            val scale = max(
                viewWidth.toFloat() / originalBitmap.width,
                viewHeight.toFloat() / originalBitmap.height
            )
            val scaledWidth = (originalBitmap.width * scale).toInt()
            val scaledHeight = (originalBitmap.height * scale).toInt()
            val scaledBitmap = Bitmap.createScaledBitmap(
                originalBitmap,
                scaledWidth,
                scaledHeight,
                true
            )
            val x = (scaledWidth - viewWidth) / 2
            val y = (scaledHeight - viewHeight) / 2
            val croppedBitmap = Bitmap.createBitmap(
                scaledBitmap,
                x.coerceAtLeast(0),
                y.coerceAtLeast(0),
                viewWidth.coerceAtMost(scaledWidth),
                viewHeight.coerceAtMost(scaledHeight)
            )
            convertBitmapToFile(croppedBitmap, "thumb_${System.currentTimeMillis()}")?.absolutePath
        } catch (ex: Exception) {
            Log.e("VideoThumbnail", "Error generating thumbnail", ex)
            Toast.makeText(context, "Error generating thumbnail", Toast.LENGTH_SHORT).show()
            null
        }
    }

    private fun convertBitmapToFile(bitmap: Bitmap, fileName: String): File? {
        return try {
            val filesDir = cacheDir
            val file = File(filesDir, "$fileName.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            file
        } catch (e: IOException) {
            null
        }
    }

    private fun playVideo(video: String) {
        val dialog = Dialog(this, R.style.Theme_Dialog)
        val videoBinding = LayoutPlayerBinding.inflate(layoutInflater)
        dialog.window!!.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.setContentView(videoBinding.root)
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(true)
        dialog.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val window = dialog.window
        window!!.setLayout(
            RelativeLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.MATCH_PARENT
        )
        window.setGravity(Gravity.CENTER)
        videoBinding.ivClose.setOnClickListener {
            dialog.dismiss()
        }
        dialog.setOnDismissListener {
            releasePlayer()
        }
        startPlayer(videoBinding, video)
        dialog.show()
    }

    private fun startPlayer(binding: LayoutPlayerBinding, url: String) {
        val playerView = binding.playerView
        player = ExoPlayer.Builder(this).build()
        val mediaItem = MediaItem.fromUri(url)
        player?.setMediaItem(mediaItem)
        playerView.player = player
        player!!.prepare()
        player!!.repeatMode = Player.REPEAT_MODE_OFF
        player!!.playWhenReady = true
    }

    private fun releasePlayer() {
        if (player != null) {
            player!!.release()
            player = null
        }
    }

    private fun pausePlayer() {
        if (player != null) {
            player!!.pause()
        }
    }

    private fun resumePlayer() {
        if (player != null) {
            player!!.play()
        }
    }
    */
}
