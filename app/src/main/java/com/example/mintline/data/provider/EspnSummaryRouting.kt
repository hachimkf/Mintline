package com.example.mintline.data.provider

/** Mintline can group ESPN events under another provider's competition ID. */
internal fun espnSummaryLeague(league: String): String =
    if (league.startsWith("af.") || league.startsWith("s365.") || league == "other") "all" else league
