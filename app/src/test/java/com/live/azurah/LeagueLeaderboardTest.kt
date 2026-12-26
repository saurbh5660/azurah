package com.live.azurah

import android.app.Activity
import com.live.azurah.model.GroupLeaderboardRow
import com.live.azurah.model.HowItWorksResponse
import com.live.azurah.model.LeagueLeaderboardResponse
import com.live.azurah.model.WeekResultResponse
import com.live.azurah.model.buildLeagueRankingRows
import com.live.azurah.rapository.CommonRepository
import com.live.azurah.retrofit.ApiServiceInterface
import com.live.azurah.retrofit.ResponseHandler
import com.live.azurah.retrofit.Status
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

class LeagueLeaderboardTest {

    @Mock
    lateinit var apiService: ApiServiceInterface

    @Mock
    lateinit var activity: Activity

    private lateinit var repository: CommonRepository

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        repository = CommonRepository(apiService, ResponseHandler())
    }

    @Test
    fun getLeagueLeaderboard_success_returnsActiveState() = runTest {
        val fakeResponse = LeagueLeaderboardResponse(
            code = 200,
            success = true,
            body = LeagueLeaderboardResponse.Body(
                state = "active",
                isPremium = false
            )
        )
        `when`(apiService.getLeagueLeaderboard()).thenReturn(fakeResponse)

        val result = repository.getLeagueLeaderboard(activity)

        assertEquals(Status.SUCCESS, result.status)
        val data = result.data as LeagueLeaderboardResponse
        assertEquals("active", data.body?.state)
        assertEquals(false, data.body?.isPremium)
    }

    @Test
    fun getLeagueLeaderboard_failure_returnsError() = runTest {
        `when`(apiService.getLeagueLeaderboard()).thenThrow(RuntimeException("Network error"))

        val result = repository.getLeagueLeaderboard(activity)

        assertEquals(Status.ERROR, result.status)
    }

    @Test
    fun getLeagueWeekResult_success_returnsMovedUp() = runTest {
        val fakeResult = WeekResultResponse(
            code = 200,
            success = true,
            body = WeekResultResponse.Body(
                hasResult = true,
                type = "moved_up",
                bonusPoints = 300
            )
        )
        `when`(apiService.getLeagueWeekResult()).thenReturn(fakeResult)

        val result = repository.getLeagueWeekResult(activity)

        assertEquals(Status.SUCCESS, result.status)
        val data = result.data as WeekResultResponse
        assertEquals(true, data.body?.hasResult)
        assertEquals("moved_up", data.body?.type)
        assertEquals(300, data.body?.bonusPoints)
    }

    @Test
    fun getLeagueHowItWorks_success_returns500QuestPoints() = runTest {
        val fakeHowItWorks = HowItWorksResponse(
            code = 200,
            success = true,
            body = HowItWorksResponse.Body(dailyQuestPoints = 500)
        )
        `when`(apiService.getLeagueHowItWorks()).thenReturn(fakeHowItWorks)

        val result = repository.getLeagueHowItWorks(activity)

        assertEquals(Status.SUCCESS, result.status)
        val data = result.data as HowItWorksResponse
        assertEquals(500, data.body?.dailyQuestPoints)
    }

    @Test
    fun bottomTiedUsers_foldIntoOneRow() {
        val rankings = listOf(
            LeagueLeaderboardResponse.RankingItem(rank = 1, userName = "grace", totalPoints = 5000, isMe = true),
            LeagueLeaderboardResponse.RankingItem(rank = 2, userName = "aaron", totalPoints = 800, isTied = true),
            LeagueLeaderboardResponse.RankingItem(rank = 2, userName = "naomi", totalPoints = 800, isTied = true)
        )

        val rows = buildLeagueRankingRows(rankings)

        assertEquals(2, rows.size)
        val tiedRow = rows[1] as GroupLeaderboardRow.TiedGroup
        assertEquals("2 people tied", tiedRow.title)
        assertEquals(800, tiedRow.points)
    }
}
