package com.ys.clock.data

import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/**
 * Display names for the time zones offered by the world clock picker.
 *
 * The list is curated for the cities people actually add; anything else is
 * derived from the zone id so the picker still covers the whole planet.
 */
object Cities {

    private val names = mapOf(
        "Asia/Dhaka" to "Dhaka, Bangladesh",
        "Asia/Kolkata" to "New Delhi, India",
        "Asia/Calcutta" to "Kolkata, India",
        "Asia/Karachi" to "Karachi, Pakistan",
        "Asia/Kathmandu" to "Kathmandu, Nepal",
        "Asia/Colombo" to "Colombo, Sri Lanka",
        "Asia/Kabul" to "Kabul, Afghanistan",
        "Asia/Yangon" to "Yangon, Myanmar",
        "Asia/Bangkok" to "Bangkok, Thailand",
        "Asia/Jakarta" to "Jakarta, Indonesia",
        "Asia/Singapore" to "Singapore",
        "Asia/Kuala_Lumpur" to "Kuala Lumpur, Malaysia",
        "Asia/Manila" to "Manila, Philippines",
        "Asia/Ho_Chi_Minh" to "Ho Chi Minh City, Vietnam",
        "Asia/Hong_Kong" to "Hong Kong",
        "Asia/Macau" to "Macao",
        "Asia/Taipei" to "Taipei",
        "Asia/Shanghai" to "Beijing, China",
        "Asia/Chongqing" to "Chongqing, China",
        "Asia/Tokyo" to "Tokyo, Japan",
        "Asia/Seoul" to "Seoul, South Korea",
        "Asia/Pyongyang" to "Pyongyang, North Korea",
        "Asia/Dubai" to "Dubai, UAE",
        "Asia/Abu_Dhabi" to "Abu Dhabi, UAE",
        "Asia/Riyadh" to "Riyadh, Saudi Arabia",
        "Asia/Qatar" to "Doha, Qatar",
        "Asia/Kuwait" to "Kuwait City, Kuwait",
        "Asia/Bahrain" to "Manama, Bahrain",
        "Asia/Muscat" to "Muscat, Oman",
        "Asia/Tehran" to "Tehran, Iran",
        "Asia/Baghdad" to "Baghdad, Iraq",
        "Asia/Jerusalem" to "Jerusalem",
        "Asia/Beirut" to "Beirut, Lebanon",
        "Asia/Amman" to "Amman, Jordan",
        "Asia/Damascus" to "Damascus, Syria",
        "Asia/Istanbul" to "Istanbul, Türkiye",
        "Asia/Baku" to "Baku, Azerbaijan",
        "Asia/Tbilisi" to "Tbilisi, Georgia",
        "Asia/Yerevan" to "Yerevan, Armenia",
        "Asia/Almaty" to "Almaty, Kazakhstan",
        "Asia/Tashkent" to "Tashkent, Uzbekistan",
        "Asia/Bishkek" to "Bishkek, Kyrgyzstan",
        "Asia/Dushanbe" to "Dushanbe, Tajikistan",
        "Asia/Ulaanbaatar" to "Ulaanbaatar, Mongolia",
        "Asia/Phnom_Penh" to "Phnom Penh, Cambodia",
        "Asia/Vientiane" to "Vientiane, Laos",
        "Asia/Brunei" to "Bandar Seri Begawan, Brunei",
        "Asia/Male" to "Malé, Maldives",
        "Asia/Thimphu" to "Thimphu, Bhutan",
        "Europe/London" to "London, United Kingdom",
        "Europe/Dublin" to "Dublin, Ireland",
        "Europe/Paris" to "Paris, France",
        "Europe/Berlin" to "Berlin, Germany",
        "Europe/Madrid" to "Madrid, Spain",
        "Europe/Lisbon" to "Lisbon, Portugal",
        "Europe/Rome" to "Rome, Italy",
        "Europe/Amsterdam" to "Amsterdam, Netherlands",
        "Europe/Brussels" to "Brussels, Belgium",
        "Europe/Vienna" to "Vienna, Austria",
        "Europe/Zurich" to "Zurich, Switzerland",
        "Europe/Stockholm" to "Stockholm, Sweden",
        "Europe/Oslo" to "Oslo, Norway",
        "Europe/Copenhagen" to "Copenhagen, Denmark",
        "Europe/Helsinki" to "Helsinki, Finland",
        "Europe/Warsaw" to "Warsaw, Poland",
        "Europe/Prague" to "Prague, Czechia",
        "Europe/Budapest" to "Budapest, Hungary",
        "Europe/Athens" to "Athens, Greece",
        "Europe/Bucharest" to "Bucharest, Romania",
        "Europe/Sofia" to "Sofia, Bulgaria",
        "Europe/Belgrade" to "Belgrade, Serbia",
        "Europe/Zagreb" to "Zagreb, Croatia",
        "Europe/Kyiv" to "Kyiv, Ukraine",
        "Europe/Kiev" to "Kyiv, Ukraine",
        "Europe/Moscow" to "Moscow, Russia",
        "Europe/Minsk" to "Minsk, Belarus",
        "Europe/Riga" to "Riga, Latvia",
        "Europe/Vilnius" to "Vilnius, Lithuania",
        "Europe/Tallinn" to "Tallinn, Estonia",
        "Europe/Chisinau" to "Chișinău, Moldova",
        "Europe/Malta" to "Valletta, Malta",
        "Europe/Reykjavik" to "Reykjavík, Iceland",
        "America/New_York" to "New York, United States",
        "America/Chicago" to "Chicago, United States",
        "America/Denver" to "Denver, United States",
        "America/Phoenix" to "Phoenix, United States",
        "America/Los_Angeles" to "Los Angeles, United States",
        "America/Anchorage" to "Anchorage, United States",
        "Pacific/Honolulu" to "Honolulu, United States",
        "America/Toronto" to "Toronto, Canada",
        "America/Vancouver" to "Vancouver, Canada",
        "America/Edmonton" to "Edmonton, Canada",
        "America/Winnipeg" to "Winnipeg, Canada",
        "America/Mexico_City" to "Mexico City, Mexico",
        "America/Bogota" to "Bogotá, Colombia",
        "America/Lima" to "Lima, Peru",
        "America/Santiago" to "Santiago, Chile",
        "America/Sao_Paulo" to "São Paulo, Brazil",
        "America/Argentina/Buenos_Aires" to "Buenos Aires, Argentina",
        "America/Caracas" to "Caracas, Venezuela",
        "America/Panama" to "Panama City, Panama",
        "America/Havana" to "Havana, Cuba",
        "America/Jamaica" to "Kingston, Jamaica",
        "America/Guatemala" to "Guatemala City, Guatemala",
        "America/La_Paz" to "La Paz, Bolivia",
        "America/Montevideo" to "Montevideo, Uruguay",
        "America/Asuncion" to "Asunción, Paraguay",
        "America/Quito" to "Quito, Ecuador",
        "Africa/Cairo" to "Cairo, Egypt",
        "Africa/Lagos" to "Lagos, Nigeria",
        "Africa/Nairobi" to "Nairobi, Kenya",
        "Africa/Johannesburg" to "Johannesburg, South Africa",
        "Africa/Casablanca" to "Casablanca, Morocco",
        "Africa/Algiers" to "Algiers, Algeria",
        "Africa/Tunis" to "Tunis, Tunisia",
        "Africa/Tripoli" to "Tripoli, Libya",
        "Africa/Khartoum" to "Khartoum, Sudan",
        "Africa/Addis_Ababa" to "Addis Ababa, Ethiopia",
        "Africa/Accra" to "Accra, Ghana",
        "Africa/Dakar" to "Dakar, Senegal",
        "Africa/Kampala" to "Kampala, Uganda",
        "Africa/Dar_es_Salaam" to "Dar es Salaam, Tanzania",
        "Africa/Luanda" to "Luanda, Angola",
        "Africa/Harare" to "Harare, Zimbabwe",
        "Africa/Maputo" to "Maputo, Mozambique",
        "Australia/Sydney" to "Sydney, Australia",
        "Australia/Melbourne" to "Melbourne, Australia",
        "Australia/Brisbane" to "Brisbane, Australia",
        "Australia/Perth" to "Perth, Australia",
        "Australia/Adelaide" to "Adelaide, Australia",
        "Pacific/Auckland" to "Auckland, New Zealand",
        "Pacific/Fiji" to "Suva, Fiji",
        "Pacific/Guam" to "Hagåtña, Guam",
        "Pacific/Tahiti" to "Papeete, Tahiti",
        "Atlantic/Reykjavik" to "Reykjavík, Iceland",
        "UTC" to "UTC",
    )

    private val preferred = listOf(
        "Asia/Dhaka", "Asia/Kolkata", "Asia/Karachi", "Asia/Dubai", "Asia/Riyadh",
        "Asia/Bangkok", "Asia/Singapore", "Asia/Hong_Kong", "Asia/Shanghai", "Asia/Tokyo",
        "Asia/Seoul", "Asia/Jakarta", "Asia/Manila", "Asia/Kathmandu", "Asia/Colombo",
        "Europe/London", "Europe/Paris", "Europe/Berlin", "Europe/Rome", "Europe/Madrid",
        "Europe/Moscow", "Europe/Istanbul", "Europe/Amsterdam", "Europe/Stockholm",
        "America/New_York", "America/Chicago", "America/Denver", "America/Los_Angeles",
        "America/Toronto", "America/Mexico_City", "America/Sao_Paulo", "America/Bogota",
        "Africa/Cairo", "Africa/Lagos", "Africa/Nairobi", "Africa/Johannesburg",
        "Australia/Sydney", "Australia/Perth", "Pacific/Auckland", "Pacific/Honolulu",
        "UTC",
    )

    /** Human readable "City, Country". */
    fun label(zoneId: String): String = names[zoneId] ?: deriveLabel(zoneId)

    fun cityOnly(zoneId: String): String = label(zoneId).substringBefore(',')

    private fun deriveLabel(zoneId: String): String {
        if (zoneId.startsWith("GMT") || zoneId.startsWith("UTC") || zoneId.startsWith("+")) {
            return zoneId
        }
        val parts = zoneId.split('/')
        val city = parts.last().replace('_', ' ')
        val region = if (parts.size > 1) parts[parts.size - 2].replace('_', ' ') else ""
        return when (region) {
            "Argentina", "Indiana", "North_Dakota", "Kentucky" -> "$city, $region".replace("_", " ")
            else -> city
        }
    }

    /** All zones, preferred cities first, then everything else alphabetically. */
    fun allZones(): List<String> {
        val valid = ZoneId.getAvailableZoneIds().filter { !it.startsWith("SystemV") && !it.startsWith("Etc/GMT") }
        val head = preferred.filter { valid.contains(it) }
        val rest = valid.filterNot { head.contains(it) }.sortedBy { label(it) }
        return head + rest
    }

    fun search(query: String, limit: Int = 60): List<String> {
        if (query.isBlank()) return allZones().take(limit)
        val q = query.trim().lowercase(Locale.ENGLISH)
        return allZones().filter {
            label(it).lowercase(Locale.ENGLISH).contains(q) || it.lowercase(Locale.ENGLISH).contains(q)
        }.take(limit)
    }

    fun gmtOffset(zoneId: String, at: java.time.Instant = java.time.Instant.now()): String {
        val offset: ZoneOffset = ZoneId.of(zoneId).rules.getOffset(at)
        val total = offset.totalSeconds / 60
        val sign = if (total < 0) "-" else "+"
        val abs = kotlin.math.abs(total)
        return "GMT$sign${abs / 60}" + if (abs % 60 != 0) ":${(abs % 60).toString().padStart(2, '0')}" else ""
    }
}
