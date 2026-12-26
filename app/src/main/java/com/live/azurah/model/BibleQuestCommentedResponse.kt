package com.live.azurah.model

import com.google.gson.annotations.SerializedName

data class BibleQuestCommentedResponse(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("code") val code: Int? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("body") val body: Body? = null
) {
    data class Body(
        @SerializedName("total_pages") val total_pages: Int? = null,
        @SerializedName("total_count") val total_count: Int? = null,
        @SerializedName("current_page") val current_page: Int? = null,
        @SerializedName("per_page") val per_page: Int? = null,
        @SerializedName("data") val data: ArrayList<CommentedDiscussionItem>? = null
    )

    data class CommentedDiscussionItem(
        @SerializedName("id") val id: Int? = null,
        @SerializedName("bible_quest_id") val bible_quest_id: Int? = null,
        @SerializedName("bible_quest_challenge_id") val bible_quest_challenge_id: Int? = null,
        @SerializedName("bible_quest_challenge_discussion_id") val bible_quest_challenge_discussion_id: Int? = null,
        @SerializedName("added_by") val added_by: Int? = null,
        @SerializedName("title") val title: String? = null,
        @SerializedName("description") val description: String? = null,
        @SerializedName("question") val question: String? = null,
        @SerializedName("question_index") val question_index: Int? = null,
        @SerializedName("day_no") val day_no: Int? = null,
        @SerializedName("quest_title") val quest_title: String? = null,
        @SerializedName("challenge_title") val challenge_title: String? = null,
        @SerializedName("total_questions") val total_questions: Int? = null,
        @SerializedName("like_count") var like_count: Int? = null,
        @SerializedName("is_like") var is_like: Int? = null,
        @SerializedName(value = "comment_count", alternate = ["reply_count", "replies_count"])
        var comment_count: Int? = null,
        @SerializedName("created_at") val created_at: String? = null,
        @SerializedName(value = "comments", alternate = ["user_comments", "discussion_comments", "my_comments"])
        val comments: ArrayList<UserComment>? = null,
        @SerializedName(value = "discussion", alternate = ["bible_quest_challenge_discussion"])
        val discussion: DiscussionInfo? = null,
        @SerializedName(value = "challenge", alternate = ["bible_quest_challenge"])
        val challenge: ChallengeInfo? = null,
        @SerializedName(value = "quest", alternate = ["bible_quest"])
        val quest: QuestInfo? = null,
        @SerializedName("user") val user: UserModel? = null
    )

    data class UserComment(
        @SerializedName("id") val id: Int? = null,
        @SerializedName("bible_quest_id") val bible_quest_id: Int? = null,
        @SerializedName("bible_quest_challenge_id") val bible_quest_challenge_id: Int? = null,
        @SerializedName("bible_quest_challenge_discussion_id") val bible_quest_challenge_discussion_id: Int? = null,
        @SerializedName("user_id") val user_id: Int? = null,
        @SerializedName("description") val description: String? = null,
        @SerializedName("like_count") var like_count: Int? = null,
        @SerializedName("is_like") var is_like: Int? = null,
        @SerializedName(value = "comment_count", alternate = ["reply_count", "replies_count"])
        var comment_count: Int? = null,
        @SerializedName("created_at") val created_at: String? = null,
        @SerializedName("user") val user: UserModel? = null
    )

    data class DiscussionInfo(
        @SerializedName("id") val id: Int? = null,
        @SerializedName("bible_quest_id") val bible_quest_id: Int? = null,
        @SerializedName("bible_quest_challenge_id") val bible_quest_challenge_id: Int? = null,
        @SerializedName("title") val title: String? = null,
        @SerializedName("description") val description: String? = null,
        @SerializedName("day_no") val day_no: Int? = null,
        @SerializedName("like_count") var like_count: Int? = null,
        @SerializedName("comment_count") var comment_count: Int? = null,
        @SerializedName("challenge") val challenge: ChallengeInfo? = null
    )

    data class ChallengeInfo(
        @SerializedName("id") val id: Int? = null,
        @SerializedName("bible_quest_id") val bible_quest_id: Int? = null,
        @SerializedName("day_no") val day_no: Int? = null,
        @SerializedName("title") val title: String? = null,
        @SerializedName("description") val description: String? = null,
        @SerializedName("quest") val quest: QuestInfo? = null
    )

    data class QuestInfo(
        @SerializedName("id") val id: Int? = null,
        @SerializedName("title") val title: String? = null,
        @SerializedName("description") val description: String? = null
    )
}

