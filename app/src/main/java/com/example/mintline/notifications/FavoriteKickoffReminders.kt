package com.example.mintline.notifications

import android.content.Context
import com.example.mintline.data.FavoritesManager
import com.example.mintline.data.FootballCatalog
import com.example.mintline.data.provider.ApiSportsClient
import com.example.mintline.data.timezone.TimeZoneManager
import com.example.mintline.model.Match
import com.example.mintline.model.MatchStatus
import com.example.mintline.model.Team
import com.example.mintline.widget.WidgetData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.format.DateTimeFormatter

/** Load the next three fixtures now, so the alarms work with the app closed. */
object FavoriteKickoffReminders {
    suspend fun sync(context: Context) = withContext(Dispatchers.IO) {
        if (!LiveMatchService.alertsEnabled(context)) return@withContext
        val favoriteIds = FavoritesManager(context).favoritesFlow.value.teamIds
        val zone = TimeZoneManager(context).timeZone.value
        val gate = Semaphore(4)
        coroutineScope {
            favoriteIds.map { id -> async {
                gate.withPermit {
                    if (id.startsWith("af_")) {
                        ApiSportsClient(context).nextFixture(id, zone)?.let { MatchNotificationManager.scheduleMatchReminder(context, it) }
                    } else if (id.all(Char::isDigit)) {
                        val json = WidgetData.json("https://site.api.espn.com/apis/site/v2/sports/soccer/all/teams/$id/schedule?fixture=true")
                        val events = json?.optJSONArray("events") ?: return@withPermit
                        (0 until events.length()).map { events.getJSONObject(it) }.sortedBy { it.optString("date") }
                            .filter { e ->
                                e.optJSONArray("competitions")?.optJSONObject(0)?.optJSONObject("status")?.optJSONObject("type")?.optString("state") == "pre" &&
                                    (WidgetData.parseIso(e.optString("date"))?.time ?: 0) > System.currentTimeMillis()
                            }.take(3).forEach { event ->
                                val (home, away) = WidgetData.sides(event) ?: return@forEach
                                val slug = event.optJSONObject("league")?.optString("slug").orEmpty().ifBlank { "all" }
                                val kickoff = WidgetData.parseIso(event.optString("date")) ?: return@forEach
                                fun team(s: WidgetData.Side) = Team(s.id, s.name, s.name, s.name.take(3), s.logo)
                                MatchNotificationManager.scheduleMatchReminder(context, Match(
                                    id = event.optString("id"), leagueId = slug,
                                    leagueName = FootballCatalog.leagueBySlug(slug)?.name ?: event.optJSONObject("league")?.optString("name").orEmpty(),
                                    homeTeam = team(home), awayTeam = team(away), homeScore = null, awayScore = null,
                                    status = MatchStatus.SCHEDULED, statusText = "Scheduled", dateIso = event.optString("date"),
                                    kickoffFormatted = DateTimeFormatter.ofPattern("HH:mm").withZone(zone).format(Instant.ofEpochMilli(kickoff.time))))
                            }
                    }
                }
            } }.awaitAll()
        }
    }
}
