package com.example.mintline.widget

internal data class WidgetCandidate(
    val id: String, val homeId: String, val awayId: String,
    val live: Boolean, val scheduled: Boolean, val kickoff: Long, val leagueRank: Int,
)

/** One live or next match per favourite team, followed by the main live games. */
internal fun selectWidgetMatches(events: List<WidgetCandidate>, favorites: Set<String>, now: Long): List<WidgetCandidate> {
    val valid = events.distinctBy { it.id }.filter { it.live || (it.scheduled && it.kickoff > now) }
    val order = compareBy<WidgetCandidate> { !it.live }.thenBy { it.kickoff }
    val favoriteGames = favorites.sorted().mapNotNull { team ->
        valid.filter { it.homeId == team || it.awayId == team }.minWithOrNull(order)
    }.distinctBy { it.id }.sortedWith(order)
    val mainLive = valid.filter { it.live }.sortedBy { it.leagueRank }.take(12)
    return (favoriteGames + mainLive).distinctBy { it.id }
}
