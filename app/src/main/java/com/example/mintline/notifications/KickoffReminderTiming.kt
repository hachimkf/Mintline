package com.example.mintline.notifications

internal fun kickoffReminderAt(kickoff: Long, now: Long, alreadySentFor: Long, minutesBefore: Int = 15): Long? {
    if (kickoff <= now || alreadySentFor == kickoff) return null
    return maxOf(kickoff - minutesBefore * 60_000L, now + 1000)
}
