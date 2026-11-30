package com.example.mintline.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.mintline.MainActivity
import com.example.mintline.R
import com.example.mintline.data.timezone.TimeZoneManager
import com.example.mintline.model.Match
import com.example.mintline.model.MatchIncident

/**
 * Manages match alerts, kickoff reminders, and score notifications.
 */
object MatchNotificationManager {

    const val CHANNEL_ID = "mintline_matches"
    const val CHANNEL_NAME = "Match Alerts & Kickoffs"
    const val ACTION_MATCH_REMINDER = "com.example.mintline.ACTION_MATCH_REMINDER"

    const val EXTRA_MATCH_ID = "extra_match_id"
    const val EXTRA_HOME_TEAM = "extra_home_team"
    const val EXTRA_AWAY_TEAM = "extra_away_team"
    const val EXTRA_LEAGUE_NAME = "extra_league_name"
    const val EXTRA_KICKOFF_TIME = "extra_kickoff_time"
    const val EXTRA_KICKOFF_MILLIS = "extra_kickoff_millis"
    const val EXTRA_HOME_ID = "extra_home_id"
    const val EXTRA_AWAY_ID = "extra_away_id"
    const val EXTRA_LEAGUE_ID = "extra_league_id"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for match kickoffs and favorite team scores"
                enableVibration(true)
                setShowBadge(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Schedules a kickoff reminder alarm for an upcoming match (e.g. 15 minutes before kickoff).
     */
    fun scheduleMatchReminder(
        context: Context,
        match: Match,
        minutesBefore: Int = 15
    ) {
        val kickoffMillis = TimeZoneManager.getKickoffEpochMillis(match.dateIso) ?: return
        val now = System.currentTimeMillis()

        if (match.status != com.example.mintline.model.MatchStatus.SCHEDULED) return
        val reminders = context.getSharedPreferences("mintline_reminders", Context.MODE_PRIVATE)
        val reminderMillis = kickoffReminderAt(kickoffMillis, now, reminders.getLong("sent_${match.id}", 0), minutesBefore) ?: return

        val intent = Intent(context, MatchAlarmReceiver::class.java).apply {
            action = ACTION_MATCH_REMINDER
            putExtra(EXTRA_MATCH_ID, match.id)
            putExtra(EXTRA_HOME_TEAM, match.homeTeam.name)
            putExtra(EXTRA_AWAY_TEAM, match.awayTeam.name)
            putExtra(EXTRA_LEAGUE_NAME, match.leagueName)
            putExtra(EXTRA_KICKOFF_TIME, match.kickoffFormatted)
            putExtra(EXTRA_KICKOFF_MILLIS, kickoffMillis)
            putExtra(EXTRA_HOME_ID, match.homeTeam.id)
            putExtra(EXTRA_AWAY_ID, match.awayTeam.id)
            putExtra(EXTRA_LEAGUE_ID, match.leagueId)
        }

        reminders.edit().putString("alarm_${match.id}", intent.toUri(Intent.URI_INTENT_SCHEME)).apply()
        // If favourites are chosen inside the 15-minute window, remind immediately once.
        setReminderAlarm(context, intent, match.id, reminderMillis)
    }

    private fun setReminderAlarm(context: Context, intent: Intent, matchId: String, reminderMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            matchId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderMillis, pendingIntent)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, reminderMillis, pendingIntent)
            }
        } catch (e: SecurityException) {
            // Fallback for restricted exact alarm permissions
            alarmManager.set(AlarmManager.RTC_WAKEUP, reminderMillis, pendingIntent)
        }
    }

    fun restoreReminders(context: Context) {
        if (!LiveMatchService.alertsEnabled(context)) return
        val prefs = context.getSharedPreferences("mintline_reminders", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        prefs.all.filterKeys { it.startsWith("alarm_") }.forEach { (key, value) ->
            val intent = runCatching { Intent.parseUri(value as String, Intent.URI_INTENT_SCHEME) }.getOrNull()
            val kickoff = intent?.getLongExtra(EXTRA_KICKOFF_MILLIS, 0) ?: 0
            if (intent != null && kickoff > now) {
                setReminderAlarm(context, intent, key.removePrefix("alarm_"), maxOf(kickoff - 15 * 60_000, now + 1000))
            } else prefs.edit().remove(key).apply()
        }
    }

    /**
     * Cancels a scheduled kickoff reminder for a match.
     */
    fun cancelMatchReminder(context: Context, matchId: String) {
        context.getSharedPreferences("mintline_reminders", Context.MODE_PRIVATE).edit().remove("alarm_$matchId").apply()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MatchAlarmReceiver::class.java).apply {
            action = ACTION_MATCH_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            matchId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    /**
     * Posts a notification for kickoff or upcoming match.
     */
    fun postKickoffNotification(
        context: Context,
        matchId: String,
        homeTeam: String,
        awayTeam: String,
        leagueName: String,
        kickoffTime: String,
        kickoffMillis: Long = 0,
        leagueId: String = "all",
    ) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("nav_match_id", matchId)
            putExtra("nav_lineup", true)
            putExtra("nav_league_id", leagueId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            matchId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val left = ((kickoffMillis - System.currentTimeMillis()) / 60_000.0).let { kotlin.math.ceil(it).toInt().coerceAtLeast(1) }
        val countdown = if (kickoffMillis > 0) "$left minutes until kickoff" else "Kickoff at $kickoffTime"
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⚽ $homeTeam vs $awayTeam")
            .setContentText("$countdown · Check line-ups")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$countdown · $leagueName\nKickoff at $kickoffTime. Check your team's starting line-up."))
            .setWhen(kickoffMillis.takeIf { it > 0 } ?: System.currentTimeMillis())
            .setUsesChronometer(kickoffMillis > 0)
            .setChronometerCountDown(true)
            .addAction(0, "Check line-ups", pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val notificationManager = NotificationManagerCompat.from(context)
        try {
            notificationManager.notify(matchId.hashCode(), builder.build())
        } catch (e: SecurityException) {
            // Notification permission denied on Android 13+
        }
    }

    /**
     * Posts a live goal event notification.
     */
    fun postGoalNotification(
        context: Context,
        match: Match,
        incident: MatchIncident
    ) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("nav_match_id", match.id)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            match.id.hashCode() + 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val homeScore = match.homeScore ?: 0
        val awayScore = match.awayScore ?: 0
        val scorer = incident.primaryPlayer

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⚽ GOAL! ${match.homeTeam.name} $homeScore - $awayScore ${match.awayTeam.name}")
            .setContentText("$scorer (${incident.minute}') • ${match.leagueName}")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val notificationManager = NotificationManagerCompat.from(context)
        try {
            notificationManager.notify(match.id.hashCode() + 1, builder.build())
        } catch (e: SecurityException) {
            // Notification permission denied
        }
    }
}
