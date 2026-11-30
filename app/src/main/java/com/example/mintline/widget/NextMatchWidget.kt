package com.example.mintline.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import com.example.mintline.MainActivity
import com.example.mintline.R
import com.example.mintline.data.FootballCatalog
import com.example.mintline.data.provider.ApiSportsClient
import com.example.mintline.data.timezone.TimeZoneManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Native, size-aware scorecard. Every control has a real action; no animated stack. */
class NextMatchWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refresh(context, ids, false)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        render(context, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            PAGE -> {
                val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
                if (id !in ids(context)) return
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("selected_$id", intent.getStringExtra("match")).apply()
                render(context, id)
            }
            REFRESH, Intent.ACTION_BOOT_COMPLETED -> refresh(context, ids(context), intent.getBooleanExtra("force", false))
        }
    }

    private fun refresh(ctx: Context, ids: IntArray, force: Boolean) {
        if (ids.isEmpty()) return
        val pending = goAsync()
        // Show cached scores immediately; network work never blocks page taps or resizing.
        ids.forEach { render(ctx, it) }
        WidgetData.scope.launch {
            try {
                runCatching {
                    val loader = MatchWidgetDataLoader(ctx.applicationContext, force)
                    val events = loader.load()
                    events.forEach { e ->
                        WidgetData.sides(e)?.let { (h, a) ->
                            cacheCrest(ctx, h.logo); cacheCrest(ctx, a.logo)
                        }
                    }
                    synchronized(CACHE_LOCK) {
                        runCatching { File(ctx.cacheDir, CACHE).writeText(JSONArray(events).toString()) }
                    }
                    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putLong("checked", loader.staleSince ?: System.currentTimeMillis())
                        .putBoolean("stale", loader.staleSince != null).apply()
                    ids.forEach { render(ctx, it) }
                }
            } finally { pending.finish() }
        }
        runCatching {
            ctx.getSystemService(AlarmManager::class.java).setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 60_000, 60_000, refreshIntent(ctx, false))
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(refreshIntent(context, false))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { editor.remove("selected_$it") }; editor.apply()
    }

    companion object {
        private const val PREFS = "mintline_widget"
        private const val CACHE = "match_widget_events.json"
        private val CACHE_LOCK = Any()
        private const val PAGE = "com.example.mintline.widget.PAGE"
        private const val REFRESH = "com.example.mintline.widget.REFRESH"
        private fun ids(ctx: Context) = AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, NextMatchWidget::class.java))
        private fun refreshIntent(ctx: Context, force: Boolean) = PendingIntent.getBroadcast(ctx, if (force) 1 else 0,
            Intent(ctx, NextMatchWidget::class.java).setAction(REFRESH).putExtra("force", force),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        private fun crestFile(ctx: Context, url: String) = File(ctx.cacheDir,
            "widget_crest_" + MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) } + ".png")
        private fun cacheCrest(ctx: Context, url: String?) {
            if (url.isNullOrBlank()) return
            val file = crestFile(ctx, url)
            if (file.exists()) return
            runCatching {
                WidgetData.bitmap(url)?.let { bitmap -> file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            }
        }
        private fun crest(ctx: Context, url: String?): Bitmap? = url?.takeIf { it.isNotBlank() }?.let {
            runCatching { BitmapFactory.decodeFile(crestFile(ctx, it).path) }.getOrNull()
        }

        private fun render(ctx: Context, id: Int) {
            runCatching { renderSafe(ctx, id) }
        }

        private fun renderSafe(ctx: Context, id: Int) {
            val manager = AppWidgetManager.getInstance(ctx)
            val options = manager.getAppWidgetOptions(id)
            val landscape = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val width = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160)
            val height = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 140)
            val layout = when (widgetLayout(width, height)) {
                WidgetLayout.SHORT -> R.layout.widget_score_short
                WidgetLayout.WIDE -> R.layout.widget_score_wide
                WidgetLayout.COMPACT -> R.layout.widget_score_compact
            }
            val views = RemoteViews(ctx.packageName, layout)
            views.setOnClickPendingIntent(R.id.widget_root, WidgetData.openAppIntent(ctx))
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshIntent(ctx, true))
            val events = synchronized(CACHE_LOCK) {
                runCatching {
                    val a = JSONArray(File(ctx.cacheDir, CACHE).readText())
                    (0 until a.length()).map { a.getJSONObject(it) }
                }.getOrDefault(emptyList())
            }
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val selected = prefs.getString("selected_$id", null)
            val index = events.indexOfFirst { it.optString("id") == selected }.coerceAtLeast(0)
            val event = events.getOrNull(index)
            if (event != null) bind(ctx, views, event, index, events, id, width, height)
            else {
                views.setTextViewText(R.id.nm_status, "No fixtures · tap to choose teams")
                views.setTextViewText(R.id.nm_home, "Your team")
                views.setTextViewText(R.id.nm_away, "Next match")
                views.setTextViewText(R.id.nm_home_score, "–")
                views.setTextViewText(R.id.nm_away_score, "–")
                views.removeAllViews(R.id.widget_pages)
            }
            manager.updateAppWidget(id, views)
        }

        private fun bind(ctx: Context, views: RemoteViews, event: JSONObject, index: Int, events: List<JSONObject>, widgetId: Int, width: Int, height: Int) {
            val (home, away) = WidgetData.sides(event) ?: return
            val status = event.optJSONArray("competitions")?.optJSONObject(0)?.optJSONObject("status")
            val live = status?.optJSONObject("type")?.optString("state") == "in"
            val clock = status?.optString("displayClock").orEmpty().ifBlank { "Live" }
            val kickoff = WidgetData.parseIso(event.optString("date"))?.time
            val zone = TimeZoneManager(ctx).timeZone.value
            val date = kickoff?.let { SimpleDateFormat("EEE HH:mm", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone(zone.id) }.format(Date(it)) }.orEmpty()
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val cached = prefs.getBoolean("stale", false)
            views.setTextViewText(R.id.nm_status, if (live) "${if (cached) "Cached" else "● LIVE"} · $clock" else date)
            views.setTextColor(R.id.nm_status, if (live && !cached) 0xFFB8F3C4.toInt() else 0xFFBBC6D4.toInt())
            views.setTextViewText(R.id.nm_home, home.name)
            views.setTextViewText(R.id.nm_away, away.name)
            views.setContentDescription(R.id.widget_match, "${home.name} versus ${away.name}. Open match details")
            if (height < 115 && width < 180) {
                views.setViewVisibility(R.id.nm_home, android.view.View.GONE)
                views.setViewVisibility(R.id.nm_away, android.view.View.GONE)
                views.setTextViewText(R.id.nm_status, if (live) clock else date.substringAfter(' '))
            }
            views.setTextViewText(R.id.nm_home_score, if (live) home.score ?: "–" else "–")
            views.setTextViewText(R.id.nm_away_score, if (live) away.score ?: "–" else "–")
            crest(ctx, home.logo)?.let { views.setImageViewBitmap(R.id.nm_home_logo, it) }
            crest(ctx, away.logo)?.let { views.setImageViewBitmap(R.id.nm_away_logo, it) }
            val slug = event.optJSONObject("league")?.optString("slug").orEmpty()
            val open = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("nav_match_id", event.optString("id")).putExtra("nav_league_id", slug.ifBlank { "all" })
            val pending = PendingIntent.getActivity(ctx, ("widget$widgetId:" + event.optString("id")).hashCode(), open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_match, pending)
            views.removeAllViews(R.id.widget_pages)
            val visibleDots = ((width - if (height < 115) 70 else 24) / 20).coerceIn(2, 7)
            val start = (index - visibleDots / 2).coerceIn(0, (events.size - visibleDots).coerceAtLeast(0))
            events.drop(start).take(visibleDots).forEachIndexed { offset, e ->
                val position = start + offset
                val dot = RemoteViews(ctx.packageName, R.layout.widget_page_dot)
                dot.setTextViewText(R.id.widget_dot, if (position == index) "●" else "•")
                dot.setTextColor(R.id.widget_dot, if (position == index) 0xFFF1F6FF.toInt() else 0xFF637286.toInt())
                dot.setContentDescription(R.id.widget_dot, "Show match ${position + 1} of ${events.size}")
                val page = Intent(ctx, NextMatchWidget::class.java).setAction(PAGE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId).putExtra("match", e.optString("id"))
                dot.setOnClickPendingIntent(R.id.widget_dot, PendingIntent.getBroadcast(ctx, ("$widgetId:" + e.optString("id")).hashCode(), page,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                views.addView(R.id.widget_pages, dot)
            }
        }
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

private class MatchWidgetDataLoader(private val ctx: Context, private val force: Boolean = false) {
    private val gate = Semaphore(4)
    var staleSince: Long? = null
        private set
    private fun fetch(url: String, ttl: Long): JSONObject? {
        val key = MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        val file = File(ctx.cacheDir, "widget_$key.json")
        if (file.exists() && System.currentTimeMillis() - file.lastModified() < ttl) return runCatching { JSONObject(file.readText()) }.getOrNull()
        return WidgetData.json(url)?.also { runCatching { file.writeText(it.toString()) } }
            ?: if (file.exists()) {
                staleSince = minOf(staleSince ?: Long.MAX_VALUE, file.lastModified())
                runCatching { JSONObject(file.readText()) }.getOrNull()
            } else null
    }
    private fun events(j: JSONObject?): List<JSONObject> = j?.optJSONArray("events")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.orEmpty()

    suspend fun load(): List<JSONObject> {
        staleSince = null
        val favorites = WidgetData.favoriteTeamIds(ctx)
        val now = System.currentTimeMillis()
        val board = fetch("https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard", if (force) 0 else 30_000)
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
        val zone = TimeZoneManager(ctx).timeZone.value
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
        return selectWidgetEvents(live + schedules + apiEvents, favorites, now)
    }
}
