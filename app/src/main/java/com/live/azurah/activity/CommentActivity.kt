package com.live.azurah.activity

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.live.azurah.R
import com.live.azurah.adapter.BibleQuestCommentedAdapter
import com.live.azurah.adapter.CommentUiModel
import com.live.azurah.adapter.CommentedGroupUiModel
import com.live.azurah.databinding.ActivityCommentBinding
import com.live.azurah.databinding.PopupSortCommentsBinding
import com.live.azurah.model.BibleQuestCommentedResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.viewmodel.CommonViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CommentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCommentBinding
    private lateinit var commonViewModel: CommonViewModel
    private lateinit var adapter: BibleQuestCommentedAdapter

    private val allGroups = mutableListOf<CommentedGroupUiModel>()
    private var currentPage = 1
    private var totalPages = 1
    private var isApiRunning = false
    private var currentSortBy = "recent" // "recent" or "oldest"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCommentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        commonViewModel = ViewModelProvider(this)[CommonViewModel::class.java]

        setupStatusBar()
        setupViews()
        setupListeners()

        fetchCommentedList(isRefresh = true)
    }

    private fun setupStatusBar() {
        window.statusBarColor = ContextCompat.getColor(this, R.color.dashboard_primary)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        ViewCompat.setOnApplyWindowInsetsListener(binding.clHeader) { view, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.updatePadding(top = statusBarInset + resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._8sdp))
            insets
        }
    }

    private fun setupViews() {
        adapter = BibleQuestCommentedAdapter { group, comment ->
            val qIndex = comment?.questionIndex ?: group.questionIndex
            val cId = comment?.challengeId ?: group.challengeId
            val qTitle = comment?.questTitle ?: group.questTitle
            val dayNo = comment?.dayNo ?: group.dayNo
            val dId = comment?.discussionId ?: group.discussionId
            val title = if (!comment?.questionTitle.isNullOrBlank()) comment!!.questionTitle else group.questionTitle
            val desc = if (!comment?.questionDesc.isNullOrBlank()) comment!!.questionDesc else group.questionDesc
            val totalQ = comment?.totalQuestions ?: group.totalQuestions

            startActivity(
                BibleDiscussionActivity.createIntent(
                    context = this,
                    questionIndex = qIndex,
                    challengeId = cId,
                    questTitle = qTitle,
                    dayNo = dayNo,
                    discussionId = dId,
                    discussionTitle = title,
                    discussionDesc = desc,
                    totalQuestions = totalQ
                )
            )
        }
        binding.rvComments.adapter = adapter
    }

    private fun setupListeners() {
        binding.ivBack.setOnClickListener {
            finish()
        }

        binding.ivFilter.setOnClickListener {
            showSortPopup(it)
        }

        binding.swipeRefresh.setOnRefreshListener {
            fetchCommentedList(isRefresh = true)
        }

        binding.rvComments.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (!recyclerView.canScrollVertically(1)) {
                    if (currentPage < totalPages && !isApiRunning) {
                        currentPage++
                        fetchCommentedList(isRefresh = false)
                    }
                }
            }
        })
    }

    private fun showSortPopup(anchor: View) {
        val popupBinding = PopupSortCommentsBinding.inflate(layoutInflater)
        val popupWindow = PopupWindow(
            popupBinding.root,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )
        popupWindow.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        popupWindow.isOutsideTouchable = true
        popupWindow.elevation = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)

        fun updateRadioIndicators() {
            if (currentSortBy == "recent") {
                popupBinding.ivRecentRadio.setImageResource(R.drawable.ic_sort_radio_checked)
                popupBinding.ivOldestRadio.setImageResource(R.drawable.ic_sort_radio_unchecked)
            } else {
                popupBinding.ivRecentRadio.setImageResource(R.drawable.ic_sort_radio_unchecked)
                popupBinding.ivOldestRadio.setImageResource(R.drawable.ic_sort_radio_checked)
            }
        }

        updateRadioIndicators()

        popupBinding.llRecent.setOnClickListener {
            if (currentSortBy != "recent") {
                currentSortBy = "recent"
                updateRadioIndicators()
                popupWindow.dismiss()
                fetchCommentedList(isRefresh = true)
            } else {
                popupWindow.dismiss()
            }
        }

        popupBinding.llOldest.setOnClickListener {
            if (currentSortBy != "oldest") {
                currentSortBy = "oldest"
                updateRadioIndicators()
                popupWindow.dismiss()
                fetchCommentedList(isRefresh = true)
            } else {
                popupWindow.dismiss()
            }
        }

        val popupWidth = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._140sdp)
        val xOffset = -(popupWidth - anchor.width)
        val yOffset = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._4sdp)
        popupWindow.showAsDropDown(anchor, xOffset, yOffset)
    }

    private fun fetchCommentedList(isRefresh: Boolean) {
        if (isRefresh) {
            currentPage = 1
        }

        if (currentPage == 1 && !binding.swipeRefresh.isRefreshing) {
            LoaderDialog.show(this)
        } else if (currentPage > 1) {
            binding.paginationProgressBar.visibility = View.VISIBLE
        }

        isApiRunning = true

        commonViewModel.getBibleQuestCommentedList(
            page = currentPage,
            limit = 10,
            sortBy = currentSortBy,
            activity = this
        ).observe(this) { resource ->
            when (resource.status) {
                Status.SUCCESS -> {
                    isApiRunning = false
                    LoaderDialog.dismiss()
                    binding.paginationProgressBar.visibility = View.GONE
                    binding.swipeRefresh.isRefreshing = false

                    val response = resource.data as? BibleQuestCommentedResponse
                    val body = response?.body
                    totalPages = body?.total_pages ?: 1

                    val rawData = body?.data ?: arrayListOf()
                    val uiGroups = mapToUiGroups(rawData)

                    if (currentPage == 1) {
                        allGroups.clear()
                        allGroups.addAll(uiGroups)
                        adapter.submitList(allGroups.toList())
                    } else {
                        allGroups.addAll(uiGroups)
                        adapter.submitList(allGroups.toList())
                    }

                    if (allGroups.isEmpty()) {
                        binding.llEmptyState.visibility = View.VISIBLE
                        binding.swipeRefresh.visibility = View.GONE
                    } else {
                        binding.llEmptyState.visibility = View.GONE
                        binding.swipeRefresh.visibility = View.VISIBLE
                    }
                }
                Status.ERROR -> {
                    isApiRunning = false
                    LoaderDialog.dismiss()
                    binding.paginationProgressBar.visibility = View.GONE
                    binding.swipeRefresh.isRefreshing = false
                    if (!resource.message.isNullOrBlank()) {
                        Toast.makeText(this, resource.message, Toast.LENGTH_SHORT).show()
                    }
                    if (allGroups.isEmpty()) {
                        binding.llEmptyState.visibility = View.VISIBLE
                        binding.swipeRefresh.visibility = View.GONE
                    }
                }
                Status.LOADING -> {
                    // Handled before observe
                }
            }
        }
    }

    private fun mapToUiGroups(data: List<BibleQuestCommentedResponse.CommentedDiscussionItem>): List<CommentedGroupUiModel> {
        val result = mutableListOf<CommentedGroupUiModel>()

        val hasNestedComments = data.any { it.comments?.isNotEmpty() == true }

        if (hasNestedComments) {
            data.forEachIndexed { index, item ->
                val dayNo = item.day_no
                    ?: item.challenge?.day_no
                    ?: item.discussion?.day_no
                    ?: item.discussion?.challenge?.day_no
                    ?: 1
                val challengeTitle = item.challenge_title
                    ?: item.challenge?.title
                    ?: item.discussion?.challenge?.title
                    ?: item.quest_title
                    ?: ""
                val questTitle = item.quest_title
                    ?: item.quest?.title
                    ?: item.challenge?.quest?.title
                    ?: ""
                val qIndex = item.question_index ?: (index + 1)
                val qTitle = item.title ?: item.question ?: item.discussion?.title ?: ""
                val qDesc = item.description ?: item.discussion?.description ?: ""
                val discussionId = item.bible_quest_challenge_discussion_id
                    ?: item.discussion?.id
                    ?: item.id
                    ?: 0
                val challengeId = item.bible_quest_challenge_id
                    ?: item.challenge?.id
                    ?: item.discussion?.bible_quest_challenge_id
                    ?: 0
                val totalQ = item.total_questions ?: 2

                val commentsList = (item.comments ?: arrayListOf()).map { c ->
                    CommentUiModel(
                        id = c.id ?: 0,
                        description = c.description ?: "",
                        likeCount = c.like_count ?: 0,
                        commentCount = c.comment_count ?: 0,
                        discussionId = c.bible_quest_challenge_discussion_id ?: discussionId,
                        challengeId = c.bible_quest_challenge_id ?: challengeId,
                        dayNo = dayNo,
                        questTitle = questTitle,
                        questionIndex = qIndex,
                        totalQuestions = totalQ,
                        questionTitle = qTitle,
                        questionDesc = qDesc
                    )
                }

                result.add(
                    CommentedGroupUiModel(
                        dayNo = dayNo,
                        challengeTitle = challengeTitle,
                        questionIndex = qIndex,
                        questionTitle = qTitle,
                        questionDesc = qDesc,
                        challengeId = challengeId,
                        questTitle = questTitle,
                        discussionId = discussionId,
                        totalQuestions = totalQ,
                        comments = commentsList
                    )
                )
            }
        } else {
            // Group flat comments by discussion
            val grouped = data.groupBy { item ->
                item.bible_quest_challenge_discussion_id
                    ?: item.discussion?.id
                    ?: item.title
                    ?: item.id
                    ?: 0
            }

            var groupIdx = 1
            for ((_, groupItems) in grouped) {
                val first = groupItems.first()
                val dayNo = first.day_no
                    ?: first.challenge?.day_no
                    ?: first.discussion?.day_no
                    ?: first.discussion?.challenge?.day_no
                    ?: 1
                val challengeTitle = first.challenge_title
                    ?: first.challenge?.title
                    ?: first.discussion?.challenge?.title
                    ?: first.quest_title
                    ?: ""
                val questTitle = first.quest_title
                    ?: first.quest?.title
                    ?: first.challenge?.quest?.title
                    ?: ""
                val qIndex = first.question_index ?: groupIdx++
                val qTitle = first.title ?: first.question ?: first.discussion?.title ?: ""
                val qDesc = first.discussion?.description ?: ""
                val discussionId = first.bible_quest_challenge_discussion_id
                    ?: first.discussion?.id
                    ?: first.id
                    ?: 0
                val challengeId = first.bible_quest_challenge_id
                    ?: first.challenge?.id
                    ?: first.discussion?.bible_quest_challenge_id
                    ?: 0
                val totalQ = first.total_questions ?: 2

                val commentsList = groupItems.map { c ->
                    CommentUiModel(
                        id = c.id ?: 0,
                        description = c.description ?: "",
                        likeCount = c.like_count ?: 0,
                        commentCount = c.comment_count ?: 0,
                        discussionId = discussionId,
                        challengeId = challengeId,
                        dayNo = dayNo,
                        questTitle = questTitle,
                        questionIndex = qIndex,
                        totalQuestions = totalQ,
                        questionTitle = qTitle,
                        questionDesc = qDesc
                    )
                }

                result.add(
                    CommentedGroupUiModel(
                        dayNo = dayNo,
                        challengeTitle = challengeTitle,
                        questionIndex = qIndex,
                        questionTitle = qTitle,
                        questionDesc = qDesc,
                        challengeId = challengeId,
                        questTitle = questTitle,
                        discussionId = discussionId,
                        totalQuestions = totalQ,
                        comments = commentsList
                    )
                )
            }
        }

        return result
    }
}