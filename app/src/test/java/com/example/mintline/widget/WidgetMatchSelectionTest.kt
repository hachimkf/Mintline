package com.example.mintline.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetMatchSelectionTest {
    private fun game(id: String, home: String = "a", away: String = "b", live: Boolean = false,
                     scheduled: Boolean = true, kickoff: Long = 200, rank: Int = 5) =
        WidgetCandidate(id, home, away, live, scheduled, kickoff, rank)

    @Test fun favoriteLiveBeforeNextAndOtherLive() {
        val games = listOf(game("major", live = true, rank = 1), game("next", "fav2"), game("favLive", "fav1", live = true))
        assertEquals(listOf("favLive", "next", "major"), selectWidgetMatches(games, setOf("fav1", "fav2"), 100).map { it.id })
    }
    @Test fun showsSoonestFutureMatchAndSkipsFinishedAndExpired() {
        val games = listOf(game("expired", "fav", kickoff = 99), game("later", "fav", kickoff = 300),
            game("finished", "fav", scheduled = false), game("next", "fav", kickoff = 150))
        assertEquals(listOf("next"), selectWidgetMatches(games, setOf("fav"), 100).map { it.id })
    }
    @Test fun liveMatchWinsOverFutureFixtureAndDuplicateFavorites() {
        val games = listOf(game("next", "fav1"), game("live", "fav1", "fav2", live = true), game("live", "fav1", "fav2", live = true))
        assertEquals(listOf("live"), selectWidgetMatches(games, setOf("fav1", "fav2"), 100).map { it.id })
    }
    @Test fun withoutFavoritesShowsMainLiveGamesInLeagueOrder() {
        val games = listOf(game("small", live = true, rank = 50), game("next"), game("main", live = true, rank = 1))
        assertEquals(listOf("main", "small"), selectWidgetMatches(games, emptySet(), 100).map { it.id })
    }
    @Test fun includesFavoritesBeyondSixAndEmptyFeed() {
        val games = (1..8).map { game("match$it", "fav$it") }
        assertEquals(8, selectWidgetMatches(games, (1..8).map { "fav$it" }.toSet(), 100).size)
        assertEquals(emptyList<WidgetCandidate>(), selectWidgetMatches(emptyList(), setOf("fav"), 100))
    }
}
