package com.example.mintline.data

import com.example.mintline.model.Competition

/**
 * Static knowledge about ESPN soccer competitions and popular teams.
 *
 * ESPN's combined "all" scoreboard only tags each event with a numeric league
 * id (inside its uid, e.g. "s:600~l:775~e:…"), so this table turns that id
 * into a readable name, logo and an importance rank used to order the feed.
 */
data class LeagueInfo(
    val slug: String,
    val espnId: String,
    val name: String,
    val country: String,
    val logoNumber: String,
    val rank: Int,
    val isCup: Boolean = false,
    val isWomen: Boolean = false,
) {
    /** "flag:xxx" uses the country's flag when ESPN has no competition logo. */
    val logoUrl: String get() = if (logoNumber.startsWith("flag:"))
        "https://a.espncdn.com/i/teamlogos/countries/500/${logoNumber.removePrefix("flag:")}.png"
    else if (logoNumber.startsWith("https://")) logoNumber
    else "https://a.espncdn.com/i/leaguelogos/soccer/500/$logoNumber.png"
}

data class TeamPick(
    val espnId: String,
    val name: String,
    val logoUrl: String,
)

object FootballCatalog {

    const val OTHER_ID = "other"

    /** Ordered by importance: rank decides the order of league groups on Home. */
    val leagues: List<LeagueInfo> = listOf(
        LeagueInfo("fifa.world", "606", "FIFA World Cup", "World", "4", 1, isCup = true),
        LeagueInfo("uefa.champions", "775", "Champions League", "Europe", "2", 2, isCup = true),
        LeagueInfo("uefa.euro", "781", "EURO", "Europe", "74", 3, isCup = true),
        LeagueInfo("conmebol.america", "780", "Copa América", "South America", "83", 4, isCup = true),
        LeagueInfo("eng.1", "700", "Premier League", "England", "23", 5),
        LeagueInfo("esp.1", "740", "LaLiga", "Spain", "15", 6),
        LeagueInfo("ita.1", "730", "Serie A", "Italy", "12", 7),
        LeagueInfo("ger.1", "720", "Bundesliga", "Germany", "10", 8),
        LeagueInfo("fra.1", "710", "Ligue 1", "France", "9", 9),
        LeagueInfo("uefa.europa", "776", "Europa League", "Europe", "2310", 10, isCup = true),
        LeagueInfo("caf.nations", "3908", "Africa Cup of Nations", "Africa", "76", 11, isCup = true),
        LeagueInfo("fifa.cwc", "5501", "Club World Cup", "World", "1932", 12, isCup = true),
        LeagueInfo("uefa.nations", "2395", "Nations League", "Europe", "2395", 13, isCup = true),
        LeagueInfo("fifa.worldq.uefa", "786", "WC Qualifiers · UEFA", "Europe", "67", 14, isCup = true),
        LeagueInfo("fifa.worldq.conmebol", "787", "WC Qualifiers · CONMEBOL", "South America", "65", 15, isCup = true),
        LeagueInfo("fifa.worldq.caf", "790", "WC Qualifiers · CAF", "Africa", "63", 16, isCup = true),
        LeagueInfo("fifa.worldq.afc", "789", "WC Qualifiers · AFC", "Asia", "62", 17, isCup = true),
        LeagueInfo("fifa.worldq.concacaf", "788", "WC Qualifiers · Concacaf", "North America", "64", 18, isCup = true),
        LeagueInfo("uefa.europa.conf", "20296", "Conference League", "Europe", "20296", 19, isCup = true),
        LeagueInfo("conmebol.libertadores", "783", "Copa Libertadores", "South America", "58", 20, isCup = true),
        LeagueInfo("eng.fa", "3918", "FA Cup", "England", "40", 21, isCup = true),
        LeagueInfo("esp.copa_del_rey", "3951", "Copa del Rey", "Spain", "80", 22, isCup = true),
        LeagueInfo("ita.coppa_italia", "3956", "Coppa Italia", "Italy", "2192", 23, isCup = true),
        LeagueInfo("ger.dfb_pokal", "3954", "DFB-Pokal", "Germany", "2061", 24, isCup = true),
        LeagueInfo("fra.coupe_de_france", "3952", "Coupe de France", "France", "182", 25, isCup = true),
        LeagueInfo("eng.league_cup", "3920", "Carabao Cup", "England", "41", 26, isCup = true),
        LeagueInfo("por.1", "715", "Liga Portugal", "Portugal", "14", 27),
        LeagueInfo("ned.1", "725", "Eredivisie", "Netherlands", "11", 28),
        LeagueInfo("ksa.1", "21231", "Saudi Pro League", "Saudi Arabia", "2488", 29),
        LeagueInfo("tur.1", "3946", "Süper Lig", "Türkiye", "18", 30),
        LeagueInfo("usa.1", "770", "MLS", "USA", "19", 31),
        LeagueInfo("mex.1", "760", "Liga MX", "Mexico", "22", 32),
        LeagueInfo("bra.1", "630", "Brasileirão", "Brazil", "85", 33),
        LeagueInfo("arg.1", "745", "Liga Profesional", "Argentina", "1", 34),
        LeagueInfo("sco.1", "735", "Scottish Premiership", "Scotland", "45", 35),
        LeagueInfo("bel.1", "3901", "Belgian Pro League", "Belgium", "6", 36),
        LeagueInfo("eng.2", "3914", "Championship", "England", "24", 37),
        LeagueInfo("fifa.friendly", "3922", "International Friendlies", "World", "53", 38),
        LeagueInfo("af.200", "af.200", "Botola Pro", "Morocco", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/557", 39),
        LeagueInfo("fifa.wwc", "795", "Women's World Cup", "World", "60", 40, isCup = true, isWomen = true),
        LeagueInfo("uefa.weuro", "17915", "Women's EURO", "Europe", "2381", 41, isCup = true, isWomen = true),
        LeagueInfo("uefa.wchampions", "19483", "Women's Champions League", "Europe", "2408", 42, isCup = true, isWomen = true),
        LeagueInfo("eng.w.1", "8097", "Women's Super League", "England", "2314", 43, isWomen = true),
        LeagueInfo("usa.nwsl", "8301", "NWSL (Women)", "USA", "2323", 44, isWomen = true),
        LeagueInfo("fifa.friendly.w", "3923", "Women's Friendlies", "World", "70", 45, isWomen = true),
        // Additional competitions from livescoreFootball (worldcup26.ir)
        LeagueInfo("eng.3", "3916", "League One", "England", "26", 46),
        LeagueInfo("eng.4", "3917", "League Two", "England", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/3", 47),
        LeagueInfo("eng.5", "3919", "National League", "England", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/4", 48),
        LeagueInfo("eng.trophy", "3921", "EFL Trophy", "England", "106", 49, isCup = true),
        LeagueInfo("eng.w.fa", "8098", "Women's FA Cup", "England", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/6217", 50, isCup = true, isWomen = true),
        LeagueInfo("esp.2", "3950", "LALIGA 2", "Spain", "16", 51),
        LeagueInfo("esp.w.1", "20444", "Liga F", "Spain", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/6220", 52, isWomen = true),
        LeagueInfo("esp.copa_de_la_reina", "20445", "Copa de la Reina", "Spain", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/6383", 53, isCup = true, isWomen = true),
        LeagueInfo("aut.1", "3904", "Austrian Bundesliga", "Austria", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/111", 54),
        LeagueInfo("jpn.1", "3935", "J.League", "Japan", "59", 55),
        LeagueInfo("conmebol.sudamericana", "5454", "Copa Sudamericana", "South America", "1208", 56, isCup = true),
        LeagueInfo("uefa.super_cup", "5462", "UEFA Super Cup", "Europe", "1272", 57, isCup = true),
        LeagueInfo("afc.champions", "3902", "AFC Champions League Elite", "Asia", "2200", 58, isCup = true),
        LeagueInfo("caf.champions", "2391", "CAF Champions League", "Africa", "2391", 59, isCup = true),
        LeagueInfo("concacaf.champions", "5699", "Concacaf Champions Cup", "North America", "2298", 60, isCup = true),
        LeagueInfo("ita.2", "3931", "Serie B", "Italy", "99", 61),
        LeagueInfo("ger.2", "3927", "2. Bundesliga", "Germany", "97", 62),
        LeagueInfo("fra.2", "3926", "Ligue 2", "France", "96", 63),
        LeagueInfo("esp.super_cup", "8102", "Supercopa de España", "Spain", "431", 64, isCup = true),
        LeagueInfo("ita.super_cup", "8103", "Supercoppa Italiana", "Italy", "flag:ita", 65, isCup = true),
        LeagueInfo("ger.super_cup", "8101", "German Supercup", "Germany", "flag:ger", 66, isCup = true),
        LeagueInfo("fra.super_cup", "8357", "Trophée des Champions", "France", "flag:fra", 67, isCup = true),
        LeagueInfo("eng.charity", "5329", "Community Shield", "England", "flag:eng", 68, isCup = true),
        LeagueInfo("concacaf.gold", "4004", "Gold Cup", "North America", "59", 69, isCup = true),
        LeagueInfo("afc.asian.cup", "20219", "AFC Asian Cup", "Asia", "2243", 70, isCup = true),
        LeagueInfo("fifa.olympics", "3924", "Olympic Football", "World", "71", 71, isCup = true),
        LeagueInfo("uefa.euro_u21", "5693", "EURO Under-21", "Europe", "2284", 72, isCup = true),
        LeagueInfo("fifa.worldq.ofc", "792", "WC Qualifiers · OFC", "Oceania", "66", 73, isCup = true),
        LeagueInfo("sui.1", "3944", "Swiss Super League", "Switzerland", "17", 74),
        LeagueInfo("gre.1", "3955", "Greek Super League", "Greece", "98", 75),
        LeagueInfo("den.1", "3913", "Danish Superliga", "Denmark", "flag:den", 76),
        LeagueInfo("nor.1", "3960", "Eliteserien", "Norway", "flag:nor", 77),
        LeagueInfo("swe.1", "3945", "Allsvenskan", "Sweden", "16", 78),
        LeagueInfo("rus.1", "3939", "Russian Premier League", "Russia", "106", 79),
        LeagueInfo("cze.1", "5347", "Czech First League", "Czechia", "flag:cze", 80),
        LeagueInfo("rou.1", "10747", "Romanian Liga 1", "Romania", "flag:rou", 81),
        LeagueInfo("isr.1", "10750", "Israeli Premier League", "Israel", "flag:isr", 82),
        LeagueInfo("ned.2", "3933", "Eerste Divisie", "Netherlands", "105", 83),
        LeagueInfo("chn.1", "8376", "Chinese Super League", "China", "2350", 84),
        LeagueInfo("aus.1", "3906", "A-League Men", "Australia", "1308", 85),
        LeagueInfo("ind.1", "8316", "Indian Super League", "India", "2334", 86),
        LeagueInfo("rsa.1", "3937", "South African Premiership", "South Africa", "flag:rsa", 87),
        LeagueInfo("nga.1", "8345", "Nigeria Premier League", "Nigeria", "flag:nga", 88),
        LeagueInfo("caf.confed", "18000", "CAF Confederation Cup", "Africa", "2391", 89, isCup = true),
        LeagueInfo("col.1", "650", "Colombian Primera A", "Colombia", "1543", 90),
        LeagueInfo("chi.1", "640", "Chilean Primera", "Chile", "86", 91),
        LeagueInfo("uru.1", "680", "Liga AUF Uruguaya", "Uruguay", "1592", 92),
        LeagueInfo("ecu.1", "660", "LigaPro Ecuador", "Ecuador", "1944", 93),
        LeagueInfo("per.1", "670", "Liga 1 Peru", "Peru", "1813", 94),
        LeagueInfo("par.1", "3934", "Paraguayan Primera", "Paraguay", "1892", 95),
        LeagueInfo("usa.open", "5337", "U.S. Open Cup", "USA", "69", 96, isCup = true),
        // API-Football tournaments ("af.<id>"): own sections, pages, tables and draws
        LeagueInfo("af.587", "af587", "FIFA U-17 World Cup", "World", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/5582", 10, isCup = true),
        LeagueInfo("af.490", "af490", "FIFA U-20 World Cup", "World", "https://media.api-sports.io/football/leagues/490.png", 10, isCup = true),
        LeagueInfo("af.19", "af19", "African Nations Championship", "Africa", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/6265", 30, isCup = true),
        LeagueInfo("af.36", "af36", "AFCON Qualifiers", "Africa", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/588", 31, isCup = true),
        LeagueInfo("af.14", "af14", "UEFA Youth League", "Europe", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/6297", 32, isCup = true),
        LeagueInfo("af.850", "af850", "EURO U-21 Qualifiers", "Europe", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/322", 73, isCup = true),
        LeagueInfo("af.914", "af914", "Maurice Revello Tournament", "World", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/6136", 74, isCup = true),
        LeagueInfo("af.200", "af200", "Botola Pro", "Morocco", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/557", 46),
        LeagueInfo("af.233", "af233", "Egyptian Premier League", "Egypt", "https://media.api-sports.io/football/leagues/233.png", 47),
        LeagueInfo("af.950", "af950", "FIFA U-17 Women's World Cup", "World", "https://imagecache.365scores.com/image/upload/f_png,w_128,h_128,c_limit,q_auto:eco,dpr_2/v1/Competitions/6085", 48, isCup = true, isWomen = true),
        LeagueInfo("af.920", "af920", "FIFA U-20 Women's World Cup", "World", "https://media.api-sports.io/football/leagues/920.png", 48, isCup = true, isWomen = true),
        LeagueInfo("af.922", "af922", "Women's AFCON", "Africa", "https://media.api-sports.io/football/leagues/922.png", 49, isCup = true, isWomen = true),
    )

    private val byEspnId = leagues.associateBy { it.espnId }
    private val bySlug = leagues.associateBy { it.slug }

    fun leagueByEspnId(id: String?): LeagueInfo? = id?.let { byEspnId[it] }
    fun leagueBySlug(slug: String?): LeagueInfo? = slug?.let { bySlug[it] }

    /** Rank for any league id used in the app (slug); unknown leagues sink to the bottom. */
    // 365Scores leagues (Arab world & Africa, "s365.<id>") sit after the big European leagues and cups
    fun rankOf(leagueId: String): Int = bySlug[leagueId]?.rank ?: if (leagueId.startsWith("s365.") || leagueId.startsWith("af.")) 50 else 1000

    /** Competitions shown in filters, the Leagues tab and the first-run picker. */
    fun competitions(): List<Competition> = leagues.sortedBy { it.rank }.map {
        Competition(id = it.slug, name = it.name, code = it.slug.substringBefore('.').uppercase(), logoUrl = it.logoUrl, country = it.country)
    }

    private fun club(id: String, name: String) =
        TeamPick(id, name, "https://a.espncdn.com/i/teamlogos/soccer/500/$id.png")

    private fun nation(id: String, name: String, code: String) =
        TeamPick(id, name, "https://a.espncdn.com/i/teamlogos/countries/500/$code.png")

    private fun botolaClub(id: String, name: String) =
        TeamPick("af_$id", name, "https://media.api-sports.io/football/teams/$id.png")

    /** Provider team ids, so favourites match live data directly. */
    val clubs: List<TeamPick> = listOf(
        club("86", "Real Madrid"),
        club("83", "Barcelona"),
        club("382", "Man City"),
        club("364", "Liverpool"),
        club("359", "Arsenal"),
        club("360", "Man United"),
        club("363", "Chelsea"),
        club("367", "Tottenham"),
        club("132", "Bayern Munich"),
        club("124", "Dortmund"),
        club("160", "PSG"),
        club("1068", "Atlético Madrid"),
        club("111", "Juventus"),
        club("110", "Inter"),
        club("103", "AC Milan"),
        club("114", "Napoli"),
        club("139", "Ajax"),
        club("1929", "Benfica"),
        club("437", "FC Porto"),
        club("817", "Al Nassr"),
        club("20232", "Inter Miami"),
        // Botola Pro 2026–27; API-Football supplies this league's matches.
        botolaClub("969", "AS FAR"),
        botolaClub("22218", "CODM Meknès"),
        botolaClub("964", "Difaâ El Jadida"),
        botolaClub("977", "FUS Rabat"),
        botolaClub("973", "Hassania Agadir"),
        botolaClub("974", "Ittihad Tanger"),
        botolaClub("971", "Kawkab Marrakech"),
        botolaClub("3453", "Maghreb Fès"),
        botolaClub("965", "Moghreb Tétouan"),
        botolaClub("976", "Raja Casablanca"),
        botolaClub("3449", "Renaissance Zemamra"),
        botolaClub("962", "RS Berkane"),
        botolaClub("18753", "US Amal Tiznit"),
        botolaClub("14806", "Union Touarga"),
        botolaClub("968", "Wydad Casablanca"),
        botolaClub("3458", "Wydad Témara"),
    )

    val nations: List<TeamPick> = listOf(
        nation("2869", "Morocco", "mar"),
        nation("205", "Brazil", "bra"),
        nation("202", "Argentina", "arg"),
        nation("478", "France", "fra"),
        nation("448", "England", "eng"),
        nation("164", "Spain", "esp"),
        nation("481", "Germany", "ger"),
        nation("482", "Portugal", "por"),
        nation("162", "Italy", "ita"),
        nation("449", "Netherlands", "ned"),
        nation("459", "Belgium", "bel"),
        nation("477", "Croatia", "cro"),
        nation("660", "United States", "usa"),
        nation("203", "Mexico", "mex"),
        nation("206", "Canada", "can"),
        nation("212", "Uruguay", "uru"),
        nation("208", "Colombia", "col"),
        nation("624", "Algeria", "alg"),
        nation("2620", "Egypt", "egy"),
        nation("654", "Senegal", "sen"),
        nation("659", "Tunisia", "tun"),
        nation("657", "Nigeria", "nga"),
        nation("4789", "Ivory Coast", "civ"),
        nation("655", "Saudi Arabia", "ksa"),
        nation("627", "Japan", "jpn"),
        nation("451", "South Korea", "kors"),
    )

    private val teamsById = (clubs + nations).associateBy { it.espnId }
    fun teamById(id: String): TeamPick? = teamsById[id]

    // ---------- continents (Saved tab grouping) ----------

    val CONTINENT_ORDER = listOf("Europe", "Africa", "Asia", "South America", "North America", "Oceania", "International")

    private val europe = setOf("Europe", "England", "Spain", "Italy", "Germany", "France", "Portugal", "Netherlands", "Belgium",
        "Scotland", "Türkiye", "Turkey", "Switzerland", "Austria", "Greece", "Denmark", "Norway", "Sweden", "Russia", "Czechia",
        "Romania", "Croatia", "Serbia", "Poland", "Ukraine")
    private val africa = setOf("Africa", "Morocco", "Egypt", "Algeria", "Tunisia", "Libya", "Sudan", "Nigeria", "Ghana", "Senegal",
        "Ivory Coast", "Cameroon", "South Africa", "South-Africa", "Kenya", "Angola", "Mali", "Mauritania", "Zambia", "Tanzania", "Uganda")
    private val asia = setOf("Asia", "Saudi Arabia", "Qatar", "UAE", "United Arab Emirates", "Kuwait", "Bahrain", "Oman", "Iraq",
        "Jordan", "Lebanon", "Syria", "Japan", "South Korea", "China", "India", "Israel", "Iran")
    private val southAmerica = setOf("South America", "Brazil", "Argentina", "Uruguay", "Colombia", "Chile", "Peru", "Ecuador", "Paraguay")
    private val northAmerica = setOf("North America", "USA", "United States", "Mexico", "Canada")

    fun continentOf(country: String?): String = when (country?.trim()) {
        null, "" -> "International"
        in europe -> "Europe"
        in africa -> "Africa"
        in asia -> "Asia"
        in southAmerica -> "South America"
        in northAmerica -> "North America"
        "Australia", "Oceania" -> "Oceania"
        else -> "International"
    }

    private val clubCountry = mapOf(
        "86" to "Spain", "83" to "Spain", "1068" to "Spain", "382" to "England", "364" to "England", "359" to "England",
        "360" to "England", "363" to "England", "367" to "England", "132" to "Germany", "124" to "Germany", "160" to "France",
        "111" to "Italy", "110" to "Italy", "103" to "Italy", "114" to "Italy", "139" to "Netherlands", "1929" to "Portugal",
        "437" to "Portugal", "817" to "Saudi Arabia", "20232" to "USA",
    )

    /** Continent of a favourite team (clubs by their league country, nations by themselves). */
    fun teamContinent(espnId: String): String =
        if (clubs.any { it.espnId == espnId && it.espnId.startsWith("af_") }) "Africa"
        else clubCountry[espnId]?.let { continentOf(it) } ?: continentOf(nations.firstOrNull { it.espnId == espnId }?.name)
}
