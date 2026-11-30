package com.example.mintline.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.mintline.MainActivity
import com.example.mintline.R
import com.example.mintline.data.FootballCatalog
import com.example.mintline.data.provider.ApiSportsClient
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.ZoneId

/** A real swipeable collection; Android may defer the minute refresh while asleep. */
class NextMatchWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val pending = goAsync()
            WidgetData.scope.launch {
                try {
                    ids.forEach { id ->
                        val factory = MatchFactory(context.applicationContext, id)
                        factory.onDataSetChanged()
                        val views = baseViews(context, id)
                        val items = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
                        factory.entries.forEach { (key, card) -> items.addItem(key.hashCode().toLong(), card) }
                        views.setRemoteAdapter(R.id.widget_cards, items.build())
                        manager.updateAppWidget(id, views)
                    }
                } finally { pending.finish() }
            }
        } else {
            ids.forEach { manager.updateAppWidget(it, baseViews(context, it)) }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_cards)
        }
        schedule(context)
    }

    private fun baseViews(context: Context, id: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_match_carousel)
        if (android.os.Build.VERSION.SDK_INT < 31) {
            val adapter = Intent(context, MatchWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                data = Uri.parse("mintline://widget/$id")
            }
            views.setRemoteAdapter(R.id.widget_cards, adapter)
        }
        views.setEmptyView(R.id.widget_cards, R.id.widget_no_matches)
        val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        views.setPendingIntentTemplate(R.id.widget_cards, PendingIntent.getActivity(context, id, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE))
        views.setOnClickPendingIntent(R.id.widget_root, WidgetData.openAppIntent(context))
        return views
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val manager = AppWidgetManager.getInstance(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == REFRESH) {
            val active = ids(context)
            if (active.isEmpty()) { onDisabled(context); return }
            onUpdate(context, manager, active)
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(refreshIntent(context))
    }

    private fun schedule(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java).setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 60_000, 60_000, refreshIntent(ctx))
    }

    companion object {
        private const val REFRESH = "com.example.mintline.widget.REFRESH"
        private fun ids(ctx: Context) = AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, NextMatchWidget::class.java))
        private fun refreshIntent(ctx: Context) = PendingIntent.getBroadcast(ctx, 0,
            Intent(ctx, NextMatchWidget::class.java).setAction(REFRESH), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    }
}

internal fun selectWidgetEvents(events: List<JSONObject>, favorites: Set<String>, now: Long): List<JSONObject> {
    val byId = events.distinctBy { it.optString("id") }.associateBy { it.optString("id") }
    val candidates = byId.values.mapNotNull { e ->
        val (home, away) = WidgetData.sides(e) ?: return@mapNotNull null
        val state = e.optJSONArray("competitions")?.optJSONObject(0)?.optJSONObject("status")?.optJSONObject("type")?.optString("state")
        WidgetCandidate(e.optString("id"), home.id, away.id, state == "in", state == "pre",
            WidgetData.parseIso(e.optString("date"))?.time ?: 0,
            FootballCatalog.rankOf(e.optJSONObject("league")?.optString("slug").orEmpty()))
    }
    return selectWidgetMatches(candidates, favorites, now).mapNotNull { byId[it.id] }
}

class MatchWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = MatchFactory(applicationContext,
        intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
}

private class MatchFactory(private val ctx: Context, private val widgetId: Int) : RemoteViewsService.RemoteViewsFactory {
    var entries = emptyList<Pair<String, RemoteViews>>()
        private set
    private val gate = Semaphore(4)
    private var staleSince: Long? = null
    private fun fetch(url: String, ttl: Long): JSONObject? {
        val key = MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        val file = File(ctx.cacheDir, "widget_$key.json")
        if (file.exists() && System.currentTimeMillis() - file.lastModified() < ttl) return runCatching { JSONObject(file.readText()) }.getOrNull()
        return WidgetData.json(url)?.also { file.writeText(it.toString()) }
            ?: if (file.exists()) {
                staleSince = minOf(staleSince ?: Long.MAX_VALUE, file.lastModified())
                runCatching { JSONObject(file.readText()) }.getOrNull()
            } else null
    }
    private fun events(j: JSONObject?): List<JSONObject> = j?.optJSONArray("events")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.orEmpty()

    override fun onDataSetChanged() = runBlocking {
        staleSince = null
        val favorites = WidgetData.favoriteTeamIds(ctx)
        val now = System.currentTimeMillis()
        val board = fetch("https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard", 30_000)
        val live = events(board).onEach { e ->
            val slug = FootballCatalog.leagueByEspnId(Regex("~l:(\\d+)").find(e.optString("uid"))?.groupValues?.get(1))?.slug
            if (slug != null) e.put("league", JSONObject().put("slug", slug))
        }
        val schedules = coroutineScope {
            favorites.filter { it.all(Char::isDigit) }.map { id -> async(kotlinx.coroutines.Dispatchers.IO) {
                gate.withPermit { events(fetch("https://site.api.espn.com/apis/site/v2/sports/soccer/all/teams/$id/schedule?fixture=true", 6 * 3600_000L)) }
            } }.awaitAll().flatten()
        }
        val api = ApiSportsClient(ctx)
        val zone = ZoneId.systemDefault()
        val extra = if (favorites.any { it.startsWith("af_") }) {
            val today = api.fetchFixtures(null, zone).getOrDefault(emptyList())
            today.filter { it.homeTeam.id in favorites || it.awayTeam.id in favorites } +
                favorites.filter { it.startsWith("af_") }.mapNotNull { api.nextFixture(it, zone) }
        } else emptyList()
        val apiEvents = extra.map { m ->
            fun side(t: com.example.mintline.model.Team, score: Int?, homeAway: String) = JSONObject()
                .put("homeAway", homeAway).put("score", score?.toString()).put("team", JSONObject()
                    .put("id", t.id).put("displayName", t.name).put("logo", t.crestUrl))
            JSONObject().put("id", m.id).put("date", m.dateIso).put("league", JSONObject().put("slug", m.leagueId))
                .put("competitions", JSONArray().put(JSONObject()
                    .put("status", JSONObject().put("type", JSONObject().put("state", if (m.isLive) "in" else if (m.status.isFinished) "post" else "pre"))
                        .put("displayClock", m.minute?.let { "$it'" } ?: "LIVE"))
                    .put("competitors", JSONArray().put(side(m.homeTeam, m.homeScore, "home")).put(side(m.awayTeam, m.awayScore, "away")))))
        }
        val selected = selectWidgetEvents(live + schedules + apiEvents, favorites, now)
        entries = selected.mapIndexedNotNull { index, event ->
            card(event, now, index, selected.size)?.let { event.optString("id") to it }
        }
    }

    private fun card(event: JSONObject, now: Long, index: Int, count: Int): RemoteViews? {
        val (home, away) = WidgetData.sides(event) ?: return null
        val comp = event.optJSONArray("competitions")?.optJSONObject(0) ?: return null
        val live = comp.optJSONObject("status")?.optJSONObject("type")?.optString("state") == "in"
        val league = FootballCatalog.leagueBySlug(event.optJSONObject("league")?.optString("slug"))
        val kickoff = WidgetData.parseIso(event.optString("date"))?.time ?: now
        return RemoteViews(ctx.packageName, R.layout.widget_next_match).apply {
            setTextViewText(R.id.nm_title, if (live) "● LIVE" else "Next")
            setTextViewText(R.id.nm_home, home.name); setTextViewText(R.id.nm_away, away.name)
            setTextViewText(R.id.nm_time, if (live) "${home.score ?: "–"} - ${away.score ?: "–"}" else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(kickoff)))
            setTextViewText(R.id.nm_date, if (live) "Live score" else SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(kickoff)))
            setTextViewText(R.id.nm_league, league?.name ?: event.optJSONObject("league")?.optString("name").orEmpty())
            setTextViewText(R.id.nm_venue, comp.optJSONObject("venue")?.optString("fullName").orEmpty())
            setTextViewText(R.id.nm_minute, if (live) comp.optJSONObject("status")?.optString("displayClock").orEmpty() else SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(kickoff)))
            setTextViewText(R.id.nm_dots, (0 until count.coerceAtMost(14)).joinToString(" ") { if (it == index % 14) "●" else "·" })
            setTextViewText(R.id.nm_updated, "${if (staleSince != null) "Cached" else "Updated"} ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(staleSince ?: now))}")
            val homeLogo = WidgetData.bitmap(home.logo)
            val awayLogo = WidgetData.bitmap(away.logo)
            homeLogo?.let { setImageViewBitmap(R.id.nm_home_logo, it) }
            awayLogo?.let { setImageViewBitmap(R.id.nm_away_logo, it) }
            setImageViewBitmap(R.id.nm_frost, frostedBackground(homeLogo, awayLogo))
            WidgetData.bitmap(league?.logoUrl)?.let { setImageViewBitmap(R.id.nm_league_logo, it) }
            setOnClickFillInIntent(R.id.widget_root, Intent().putExtra("nav_match_id", event.optString("id")))
        }
    }
    override fun onCreate() {}
    override fun onDestroy() { entries = emptyList() }
    override fun getCount() = entries.size
    override fun getViewAt(position: Int): RemoteViews? = entries.getOrNull(position)?.second
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount() = 1
    override fun getItemId(position: Int) = position.toLong()
    override fun hasStableIds() = false
}
