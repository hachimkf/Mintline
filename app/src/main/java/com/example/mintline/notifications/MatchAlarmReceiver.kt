package com.example.mintline.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MatchAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED") {
            MatchNotificationManager.restoreReminders(context)
            return
        }
        if (!LiveMatchService.alertsEnabled(context)) return // respects the Settings switch
        if (intent.action == MatchNotificationManager.ACTION_MATCH_REMINDER) {
            val matchId = intent.getStringExtra(MatchNotificationManager.EXTRA_MATCH_ID) ?: return
            val homeTeam = intent.getStringExtra(MatchNotificationManager.EXTRA_HOME_TEAM) ?: "Home"
            val awayTeam = intent.getStringExtra(MatchNotificationManager.EXTRA_AWAY_TEAM) ?: "Away"
            val leagueName = intent.getStringExtra(MatchNotificationManager.EXTRA_LEAGUE_NAME) ?: "Match"
            val kickoffTime = intent.getStringExtra(MatchNotificationManager.EXTRA_KICKOFF_TIME) ?: ""

            val kickoff = intent.getLongExtra(MatchNotificationManager.EXTRA_KICKOFF_MILLIS, 0)
            if (kickoff > 0 && kickoff <= System.currentTimeMillis()) return
            val favorites = com.example.mintline.data.FavoritesManager(context).favoritesFlow.value
            val homeId = intent.getStringExtra(MatchNotificationManager.EXTRA_HOME_ID)
            val awayId = intent.getStringExtra(MatchNotificationManager.EXTRA_AWAY_ID)
            if (matchId !in favorites.matchIds && homeId !in favorites.teamIds && awayId !in favorites.teamIds) return
            val reminders = context.getSharedPreferences("mintline_reminders", Context.MODE_PRIVATE)
            if (kickoff > 0 && reminders.getLong("sent_$matchId", 0) == kickoff) return
            reminders.edit().putLong("sent_$matchId", kickoff).remove("alarm_$matchId").apply()
            // Start the live scorecard + goal alerts for this game right away (polls until full time).
            LiveMatchService.follow(context, matchId, intent.getStringExtra(MatchNotificationManager.EXTRA_LEAGUE_ID) ?: "all")
            MatchNotificationManager.postKickoffNotification(
                context = context,
                matchId = matchId,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                leagueName = leagueName,
                kickoffTime = kickoffTime,
                kickoffMillis = kickoff,
                leagueId = intent.getStringExtra(MatchNotificationManager.EXTRA_LEAGUE_ID) ?: "all"
            )
        }
    }
}
