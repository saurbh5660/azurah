package com.live.azurah.activity

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.live.azurah.R
import com.live.azurah.adapter.DiscussionCommentAdapter
import com.live.azurah.adapter.Follower
import com.live.azurah.adapter.MentionAdapter
import com.live.azurah.databinding.ActivityBibleDiscussionBinding
import com.live.azurah.model.CommentResponse
import com.live.azurah.model.DiscussionCommentItem
import com.live.azurah.model.DiscussionCommentListResponse
import com.live.azurah.model.DiscussionListResponse
import com.live.azurah.model.FollowFollowingResponse
import com.live.azurah.retrofit.ApiConstants
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.util.containsBannedWord
import com.live.azurah.util.getPreference
import com.live.azurah.util.gone
import com.live.azurah.util.loadImage
import com.live.azurah.util.showKeyboard
import com.live.azurah.util.visible
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BibleDiscussionActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBibleDiscussionBinding
    private lateinit var adapter: DiscussionCommentAdapter
    private lateinit var commonViewModel: CommonViewModel
    private var showFollowingOnly = false

    private var questionIndex = 2
    private var totalQuestions = 2
    private var challengeId = 0
    private var questTitle = ""
    private var dayNo = 1
    private var discussionId = 1
    private var discussionTitle = ""
    private var discussionDesc = ""
    private var replyParentCommentId = 0

    private val commentsList = mutableListOf<DiscussionCommentItem>()
    private var mentionAdapter: MentionAdapter? = null
    private val mentionList = mutableListOf<Follower>()
    private val dummyFollowers = ArrayList<Follower>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBibleDiscussionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        commonViewModel = ViewModelProvider(this)[CommonViewModel::class.java]

        questionIndex = intent.getIntExtra(EXTRA_QUESTION_INDEX, 2)
        totalQuestions = intent.getIntExtra(EXTRA_TOTAL_QUESTIONS, 2).takeIf { it > 0 } ?: 2
        challengeId = intent.getIntExtra(EXTRA_CHALLENGE_ID, 0)
        questTitle = intent.getStringExtra(EXTRA_QUEST_TITLE) ?: ""
        dayNo = intent.getIntExtra(EXTRA_DAY_NO, 1)

        val rawDiscussionId = intent.getIntExtra(EXTRA_DISCUSSION_ID, 0).takeIf { it != 0 }
            ?: intent.getStringExtra(EXTRA_DISCUSSION_ID)?.toIntOrNull()
            ?: intent.getIntExtra("id", 0).takeIf { it != 0 }
            ?: intent.getStringExtra("id")?.toIntOrNull()
            ?: 1 // Default fallback to 1 as specified in user request
        discussionId = rawDiscussionId

        discussionTitle = intent.getStringExtra(EXTRA_DISCUSSION_TITLE)
            ?: intent.getStringExtra("title")
            ?: ""
        discussionDesc = intent.getStringExtra(EXTRA_DISCUSSION_DESC)
            ?: intent.getStringExtra("description")
            ?: ""

        window.statusBarColor = ContextCompat.getColor(this, R.color.dashboard_primary)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.discussionRoot) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            binding.headerSection.updatePadding(top = bars.top + (8 * resources.displayMetrics.density).toInt())
            val bottomInset = if (ime.bottom > 0) ime.bottom else bars.bottom
            binding.inputBar.updatePadding(bottom = (10 * resources.displayMetrics.density).toInt() + bottomInset)
            insets
        }

        bindQuestionHeader()
        setupUserProfile()
        setupList()
        setupTabs()
        setupMentions()
        loadFollowers()

        fetchComments()
        if (challengeId != 0) {
            fetchDiscussions()
        }

        binding.tvBack.setOnClickListener { finish() }

        binding.btnSend.setOnClickListener {
            val rawComment = binding.etComment.text.toString().trim()
            if (rawComment.isEmpty()) {
                Toast.makeText(this, "Please enter comment", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (containsBannedWord(rawComment)) {
                Toast.makeText(
                    this,
                    "Your comment contains banned or inappropriate words. Please remove them before posting.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val cleanedComment = rawComment.replace(Regex("@\\w+"), "").trim()
            if (cleanedComment.isEmpty()) {
                Toast.makeText(this, "Please enter comment", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            addDiscussionComment(discussionId, rawComment)
        }
    }

    private fun bindQuestionHeader() {
        binding.tvStudyMeta.text = "QUESTION $questionIndex OF $totalQuestions • 100 PTS IF CORRECT"
        binding.tvQuestion.text = discussionTitle.ifEmpty { discussionDesc.ifEmpty { "Test" } }
        updateHeaderCounts()
    }

    private fun updateHeaderCounts() {
        val totalResponses = commentsList.size + commentsList.sumOf { it.replies.size }
        binding.tvResponseCount.text = "$totalResponses responses"

        val totalLikes = commentsList.sumOf {
            (it.like_count ?: 0) + it.replies.sumOf { rep -> rep.like_count ?: 0 }
        }
        binding.tvLikeCount.text = "$totalLikes likes"
    }

    private fun setupUserProfile() {
        val userImage = getPreference("image", "")
        if (userImage.isNotEmpty()) {
            val fullUrl = if (userImage.startsWith("http")) userImage else ApiConstants.IMAGE_BASE_URL + userImage
            binding.ivUserProfile.loadImage(fullUrl, R.drawable.profile_icon)
        } else {
            binding.ivUserProfile.setImageResource(R.drawable.profile_icon)
        }
    }

    private fun setupList() {
        adapter = DiscussionCommentAdapter(
            onReplyClick = { comment ->
                val username = comment.user?.username.orEmpty()
                replyToUser(username, comment.id ?: 0)
            },
            onNestedReplyClick = { reply, parentCommentId ->
                val username = reply.user?.username ?: reply.username.orEmpty()
                replyToUser(username, parentCommentId)
            },
            onLikeClick = { comment, _ ->
                val commentId = comment.id ?: return@DiscussionCommentAdapter
                val isLike = comment.is_like ?: 0
                updateHeaderCounts()
                likeUnlikeComment(commentId, isLike)
            },
            onNestedLikeClick = { reply, _ ->
                val replyId = reply.id ?: return@DiscussionCommentAdapter
                val isLike = reply.is_like ?: 0
                updateHeaderCounts()
                likeUnlikeComment(replyId, isLike)
            },
            onDeleteClick = { comment, pos ->
                val commentId = comment.id ?: return@DiscussionCommentAdapter
                deleteComment(commentId)
            },
            onNestedEditClick = { _, _ ->
                // Nested edit if needed
            }
        )

        binding.rvComments.layoutManager = LinearLayoutManager(this)
        binding.rvComments.adapter = adapter
    }

    private fun replyToUser(username: String, parentCommentId: Int = 0) {
        replyParentCommentId = parentCommentId
        val mentionText = if (username.isNotEmpty()) "@$username " else ""
        binding.etComment.setText(mentionText)
        binding.etComment.setSelection(mentionText.length)
        binding.etComment.requestFocus()
        binding.etComment.showKeyboard()
    }

    private fun setupTabs() {
        binding.tabAll.setOnClickListener { selectTab(followingOnly = false) }
        binding.tabFollowing.setOnClickListener { selectTab(followingOnly = true) }
        selectTab(followingOnly = false)
    }

    private fun selectTab(followingOnly: Boolean) {
        showFollowingOnly = followingOnly
        val primary = ContextCompat.getColor(this, R.color.dashboard_primary)
        val muted = Color.parseColor("#475467")
        val bold = ResourcesCompat.getFont(this, R.font.source_sans_3_bold)
        val regular = ResourcesCompat.getFont(this, R.font.source_sans_3)

        if (followingOnly) {
            binding.tvTabAll.setTextColor(muted)
            binding.tvTabAll.typeface = regular
            binding.underlineAll.visibility = View.INVISIBLE
            binding.tvTabFollowing.setTextColor(primary)
            binding.tvTabFollowing.typeface = bold
            binding.underlineFollowing.visibility = View.VISIBLE
        } else {
            binding.tvTabAll.setTextColor(primary)
            binding.tvTabAll.typeface = bold
            binding.underlineAll.visibility = View.VISIBLE
            binding.tvTabFollowing.setTextColor(muted)
            binding.tvTabFollowing.typeface = regular
            binding.underlineFollowing.visibility = View.INVISIBLE
        }
        fetchComments()
    }

    private fun fetchComments(dismissLoaderWhenDone: Boolean = false) {
        val type = if (showFollowingOnly) "following" else "all"
        if (discussionId == 0) {
            if (dismissLoaderWhenDone) LoaderDialog.dismiss()
            return
        }

        commonViewModel.getDiscussionCommentList(1, 100, discussionId, type, this)
            .observe(this) { response ->
                when (response.status) {
                    Status.SUCCESS -> {
                        if (dismissLoaderWhenDone) LoaderDialog.dismiss()
                        response.data?.let { data ->
                            if (data is DiscussionCommentListResponse && data.success == true) {
                                val list = data.body?.data ?: emptyList()
                                commentsList.clear()
                                commentsList.addAll(list)
                                adapter.submitList(commentsList)
                                updateHeaderCounts()

                                if (commentsList.isEmpty()) {
                                    binding.tvNoComments.visible()
                                } else {
                                    binding.tvNoComments.gone()
                                }
                            }
                        }
                    }

                    Status.ERROR -> {
                        if (dismissLoaderWhenDone) LoaderDialog.dismiss()
                        Toast.makeText(this, response.message, Toast.LENGTH_SHORT).show()
                    }

                    else -> {}
                }
            }
    }

    private fun fetchDiscussions() {
        if (challengeId == 0) return

        commonViewModel.getDiscussionList(1, 50, challengeId, this).observe(this) { response ->
            if (response.status == Status.SUCCESS) {
                response.data?.let { data ->
                    if (data is DiscussionListResponse && data.success == true) {
                        val discussions = data.body?.data ?: emptyList()
                        if (discussions.isNotEmpty()) {
                            totalQuestions = discussions.size
                            binding.tvStudyMeta.text = "QUESTION $questionIndex OF $totalQuestions • 100 PTS IF CORRECT"
                        }
                        val currentDiscussion = discussions.firstOrNull { it.id == discussionId }
                            ?: discussions.getOrNull(questionIndex - 1)
                            ?: discussions.firstOrNull()
                        if (currentDiscussion != null) {
                            if (discussionId == 0) {
                                discussionId = currentDiscussion.id ?: 1
                            }
                            if (!currentDiscussion.title.isNullOrEmpty()) {
                                discussionTitle = currentDiscussion.title ?: ""
                                binding.tvQuestion.text = discussionTitle
                            }
                            fetchComments()
                        }
                    }
                }
            }
        }
    }

    private fun addDiscussionComment(
        discussionId: Int,
        rawComment: String
    ) {
        val map = HashMap<String, String>()
        map["discussion_id"] = discussionId.toString()
        map["description"] = rawComment

        if (replyParentCommentId != 0 && rawComment.contains("@")) {
            map["parent_transaction_id"] = replyParentCommentId.toString()
        }

        val taggedUserIds = extractTaggedUserIds(rawComment)
        if (taggedUserIds.isNotEmpty()) {
            map["tagged_user_id"] = taggedUserIds
        }

        commonViewModel.addDiscussionComment(map, this).observe(this) { response ->
            when (response.status) {
                Status.LOADING -> {
                    binding.btnSend.isEnabled = false
                    LoaderDialog.show(this)
                }

                Status.SUCCESS -> {
                    binding.btnSend.isEnabled = true
                    binding.etComment.setText("")
                    hideKeyboard(binding.etComment)
                    binding.rvMentions.gone()
                    replyParentCommentId = 0
                    fetchComments(dismissLoaderWhenDone = true)
                }

                Status.ERROR -> {
                    LoaderDialog.dismiss()
                    binding.btnSend.isEnabled = true
                    Toast.makeText(
                        this,
                        response.message ?: "Failed to post comment",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun likeUnlikeComment(commentId: Int, isLike: Int) {
        val map = HashMap<String, String>()
        map["discussion_id"] = discussionId.toString()
        map["discussion_comment_id"] = commentId.toString()
        map["status"] = isLike.toString()
        commonViewModel.likeUnlikeDiscussionComment(map, this).observe(this) {}
    }

    private fun deleteComment(commentId: Int) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete comment")
            .setMessage("Are you sure you want to delete this comment?")
            .setPositiveButton("Delete") { _, _ ->
                commonViewModel.deleteDiscussionComment(commentId, this)
                    .observe(this) { response ->
                        when (response.status) {
                            Status.LOADING -> {
                                LoaderDialog.show(this)
                            }
                            Status.SUCCESS -> {
                                fetchComments(dismissLoaderWhenDone = true)
                            }
                            Status.ERROR -> {
                                LoaderDialog.dismiss()
                                Toast.makeText(this, response.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadFollowers() {
        val map = HashMap<String, String>()
        map["limit"] = "100"
        map["page"] = "1"
        map["type"] = "following"
        map["user_id"] = getPreference("id", "")

        commonViewModel.userFollowFollowingList(map, this).observe(this) { value ->
            if (value.status == Status.SUCCESS && value.data is FollowFollowingResponse) {
                dummyFollowers.clear()
                dummyFollowers.addAll(
                    value.data.body?.data?.map {
                        Follower(
                            id = (it.follow_to_user?.id ?: 0).toString(),
                            username = it.follow_to_user?.username ?: "",
                            profileImageUrl = it.follow_to_user?.image ?: "",
                            displayNamePreference = it.follow_to_user?.display_name_preference ?: "",
                            firstName = it.follow_to_user?.first_name ?: "",
                            lastName = it.follow_to_user?.last_name ?: ""
                        )
                    } ?: emptyList()
                )
            }
        }
    }

    private fun setupMentions() {
        mentionList.clear()
        mentionAdapter = MentionAdapter(mentionList) { user ->
            val text = binding.etComment.text.toString()
            val cursorPos = binding.etComment.selectionStart
            val atIndex = text.lastIndexOf("@", cursorPos - 1)
            if (atIndex != -1) {
                val newText = text.substring(0, atIndex) + "@${user.username} " +
                        text.substring(cursorPos)
                binding.etComment.setText(newText)
                binding.etComment.setSelection(atIndex + user.username.length + 2)
            }
            binding.rvMentions.gone()
        }
        binding.rvMentions.adapter = mentionAdapter
        setupMentionTextWatcher(binding.etComment)
    }

    private fun setupMentionTextWatcher(editText: EditText) {
        val mentionPattern = Regex("@([A-Za-z0-9_]+)")
        editText.setSpannableFactory(CustomSpannableFactory())

        editText.addTextChangedListener(object : TextWatcher {
            private var isFormatting = false
            private var lastText = ""

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                if (!isFormatting) {
                    lastText = s.toString()
                }
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val text = s?.toString() ?: return
                val cursorPos = editText.selectionStart

                if (cursorPos > 0) {
                    val atIndex = text.lastIndexOf("@", cursorPos - 1)
                    if (atIndex != -1 && (atIndex == 0 || text[atIndex - 1].isWhitespace())) {
                        val query = text.substring(atIndex + 1, cursorPos)
                        mentionList.clear()
                        val filtered = if (query.isEmpty()) {
                            dummyFollowers
                        } else {
                            dummyFollowers.filter {
                                it.username.startsWith(query, ignoreCase = true)
                            }
                        }
                        mentionList.addAll(filtered.distinctBy { it.username })
                        if (mentionList.isNotEmpty()) {
                            binding.rvMentions.visible()
                            mentionAdapter?.notifyDataSetChanged()
                        } else {
                            binding.rvMentions.gone()
                        }
                    } else {
                        binding.rvMentions.gone()
                    }
                } else {
                    binding.rvMentions.gone()
                }
            }

            override fun afterTextChanged(s: Editable?) {
                if (isFormatting || s == null) return
                isFormatting = true
                try {
                    applyMentionSpans(s, mentionPattern)
                    handleMentionDeletion(s, editText, mentionPattern, lastText)
                } finally {
                    isFormatting = false
                }
            }
        })
    }

    private fun applyMentionSpans(s: Editable, mentionPattern: Regex) {
        val existingSpans = s.getSpans(0, s.length, ForegroundColorSpan::class.java)
        existingSpans.forEach { s.removeSpan(it) }
        mentionPattern.findAll(s.toString()).forEach { matchResult ->
            val start = matchResult.range.first
            val end = matchResult.range.last + 1
            val colorSpan = ForegroundColorSpan(ContextCompat.getColor(this, R.color.blue))
            s.setSpan(colorSpan, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun handleMentionDeletion(
        s: Editable,
        editText: EditText,
        mentionPattern: Regex,
        lastText: String
    ) {
        val currentText = s.toString()
        val currentSelection = editText.selectionStart
        if (lastText.length > currentText.length && currentSelection > 0) {
            val deletedCharCount = lastText.length - currentText.length
            if (deletedCharCount == 1) {
                val mentions = mentionPattern.findAll(currentText).toList()
                for (mention in mentions) {
                    val mentionStart = mention.range.first
                    val mentionEnd = mention.range.last + 1
                    if (currentSelection > mentionStart && currentSelection <= mentionEnd + 1) {
                        s.delete(mentionStart, mentionEnd)
                        editText.setSelection(mentionStart)
                        return
                    }
                }
            }
        }
    }

    private fun extractTaggedUserIds(text: String): String {
        val mentionPattern = Regex("@([A-Za-z0-9_]+)")
        return mentionPattern.findAll(text)
            .map { it.groupValues[1] }
            .mapNotNull { username ->
                dummyFollowers.firstOrNull { it.username.equals(username, ignoreCase = true) }?.id
            }
            .distinct()
            .joinToString(",")
    }

    private fun hideKeyboard(view: View) {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private inner class CustomSpannableFactory : Spannable.Factory() {
        override fun newSpannable(source: CharSequence): Spannable {
            return SpannableStringBuilder(source)
        }
    }

    companion object {
        const val EXTRA_QUESTION_INDEX = "question_index"
        const val EXTRA_TOTAL_QUESTIONS = "total_questions"
        const val EXTRA_CHALLENGE_ID = "challenge_id"
        const val EXTRA_QUEST_TITLE = "quest_title"
        const val EXTRA_DAY_NO = "day_no"
        const val EXTRA_DISCUSSION_ID = "discussion_id"
        const val EXTRA_DISCUSSION_TITLE = "discussion_title"
        const val EXTRA_DISCUSSION_DESC = "discussion_desc"

        fun createIntent(
            context: Context,
            questionIndex: Int,
            challengeId: Int,
            questTitle: String,
            dayNo: Int,
            discussionId: Int,
            discussionTitle: String = "",
            discussionDesc: String = "",
            totalQuestions: Int = 2
        ): Intent {
            return Intent(context, BibleDiscussionActivity::class.java).apply {
                putExtra(EXTRA_QUESTION_INDEX, questionIndex)
                putExtra(EXTRA_TOTAL_QUESTIONS, totalQuestions)
                putExtra(EXTRA_CHALLENGE_ID, challengeId)
                putExtra(EXTRA_QUEST_TITLE, questTitle)
                putExtra(EXTRA_DAY_NO, dayNo)
                putExtra(EXTRA_DISCUSSION_ID, discussionId)
                putExtra(EXTRA_DISCUSSION_TITLE, discussionTitle)
                putExtra(EXTRA_DISCUSSION_DESC, discussionDesc)
            }
        }
    }
}
