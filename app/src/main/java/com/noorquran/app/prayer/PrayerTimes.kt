package com.noorquran.app.prayer

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline prayer-time calculation (standard solar-position method, as used by
 * PrayTimes / NOAA). No network, no bundled timetable: times are computed
 * from latitude/longitude, date, calculation method and Asr shadow factor.
 * The user is told in-app to verify against their local mosque timetable.
 */
data class PrayerMethod(
    val id: String,
    val nameAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double, // negative => minutes after Maghrib
)

val PRAYER_METHODS = listOf(
    PrayerMethod("mwl", "رابطة العالم الإسلامي", 18.0, 17.0),
    PrayerMethod("egypt", "الهيئة المصرية العامة للمساحة", 19.5, 17.5),
    PrayerMethod("makkah", "أم القرى — مكة المكرمة", 18.5, -90.0),
    PrayerMethod("karachi", "جامعة العلوم الإسلامية — كراتشي", 18.0, 18.0),
    PrayerMethod("isna", "أمريكا الشمالية ISNA", 15.0, 15.0),
    PrayerMethod("gulf", "الخليج", 19.5, -90.0)
)

data class DayPrayers(
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime
) {
    fun asList(): List<Pair<String, LocalTime>> = listOf(
        "الفجر" to fajr, "الشروق" to sunrise, "الظهر" to dhuhr,
        "العصر" to asr, "المغرب" to maghrib, "العشاء" to isha
    )
}

object PrayerCalc {
    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun fixAngle(a: Double): Double {
        var x = a % 360.0
        if (x < 0) x += 360.0
        return x
    }
    private fun fixHour(h: Double): Double {
        var x = h % 24.0
        if (x < 0) x += 24.0
        return x
    }

    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    /** Sun declination (deg) and equation of time (hours) for Julian day. */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        var eqt = q / 15.0 - ra
        if (eqt > 12) eqt -= 24
        if (eqt < -12) eqt += 24
        return decl to eqt
    }

    private fun midDay(jd: Double, t: Double): Double {
        val (_, eqt) = sunPosition(jd + t)
        return fixHour(12 - eqt)
    }

    /** Hour angle time for sun altitude [angle] deg (negative below horizon). */
    private fun sunAngleTime(
        jd: Double, angle: Double, t: Double, lat: Double, morning: Boolean
    ): Double {
        val (decl, _) = sunPosition(jd + t)
        val noon = midDay(jd, t)
        val cosH = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) /
            (cos(rad(decl)) * cos(rad(lat)))
        if (cosH < -1 || cosH > 1) return Double.NaN
        val h = deg(acos(cosH)) / 15.0
        return if (morning) noon - h else noon + h
    }

    private fun asrTime(jd: Double, factor: Double, t: Double, lat: Double): Double {
        val (decl, _) = sunPosition(jd + t)
        val angle = -deg(atan(1.0 / (factor + tan(rad(Math.abs(lat - decl))))))
        return sunAngleTime(jd, angle, t, lat, morning = false)
    }

    /**
     * @param asrFactor 1 = جمهور (شافعي/مالكي/حنبلي), 2 = حنفي
     * @param zone time zone whose offset applies on [date]
     */
    fun compute(
        date: LocalDate, lat: Double, lon: Double,
        method: PrayerMethod, asrFactor: Double, zone: ZoneId
    ): DayPrayers {
        val tzHours = zone.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - lon / (15.0 * 24.0)
        // Two passes for accuracy (portion-of-day estimates).
        var fajr = 5.0; var sunrise = 6.0; var dhuhr = 12.0
        var asr = 15.0; var maghrib = 18.0; var isha = 19.0
        repeat(2) {
            fajr = sunAngleTime(jd, method.fajrAngle, fajr / 24, lat, true)
            sunrise = sunAngleTime(jd, 0.833, sunrise / 24, lat, true)
            dhuhr = midDay(jd, dhuhr / 24)
            asr = asrTime(jd, asrFactor, asr / 24, lat)
            maghrib = sunAngleTime(jd, 0.833, maghrib / 24, lat, false)
            isha = if (method.ishaAngle < 0) maghrib + (-method.ishaAngle) / 60.0
            else sunAngleTime(jd, method.ishaAngle, isha / 24, lat, false)
        }
        fun toLocal(h: Double): LocalTime {
            if (h.isNaN()) return LocalTime.MIDNIGHT
            val adjusted = fixHour(h + tzHours - lon / 15.0)
            val totalMinutes = Math.round(adjusted * 60).toInt() % (24 * 60)
            return LocalTime.of(totalMinutes / 60, totalMinutes % 60)
        }
        return DayPrayers(
            toLocal(fajr), toLocal(sunrise), toLocal(dhuhr),
            toLocal(asr), toLocal(maghrib), toLocal(isha)
        )
    }

    /** Initial bearing (deg from true north) from a point to the Kaaba. */
    fun qiblaBearing(lat: Double, lon: Double): Double {
        val kaabaLat = 21.422487
        val kaabaLon = 39.826206
        val dLon = rad(kaabaLon - lon)
        val y = sin(dLon)
        val x = cos(rad(lat)) * tan(rad(kaabaLat)) - sin(rad(lat)) * cos(dLon)
        return fixAngle(deg(atan2(y, x)))
    }

    fun distanceToKaabaKm(lat: Double, lon: Double): Double {
        val r = 6371.0
        val dLat = rad(21.422487 - lat)
        val dLon = rad(39.826206 - lon)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rad(lat)) * cos(rad(21.422487)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * asin(kotlin.math.sqrt(a))
    }
}

data class CityPreset(val nameAr: String, val lat: Double, val lon: Double, val zone: String)

val CITY_PRESETS = listOf(
    CityPreset("الخرطوم — السودان", 15.5007, 32.5599, "Africa/Khartoum"),
    CityPreset("أم درمان — السودان", 15.6445, 32.4777, "Africa/Khartoum"),
    CityPreset("بورتسودان — السودان", 19.6158, 37.2164, "Africa/Khartoum"),
    CityPreset("ود مدني — السودان", 14.4012, 33.5199, "Africa/Khartoum"),
    CityPreset("الأبيض — السودان", 13.1840, 30.2167, "Africa/Khartoum"),
    CityPreset("نيالا — السودان", 12.0489, 24.8807, "Africa/Khartoum"),
    CityPreset("مكة المكرمة", 21.4225, 39.8262, "Asia/Riyadh"),
    CityPreset("المدينة المنورة", 24.4672, 39.6111, "Asia/Riyadh"),
    CityPreset("الرياض", 24.7136, 46.6753, "Asia/Riyadh"),
    CityPreset("القاهرة", 30.0444, 31.2357, "Africa/Cairo"),
    CityPreset("دبي", 25.2048, 55.2708, "Asia/Dubai"),
    CityPreset("الدوحة", 25.2854, 51.5310, "Asia/Qatar")
)

fun zoneOrDefault(id: String?): ZoneId =
    try {
        if (id.isNullOrBlank()) ZoneId.systemDefault() else ZoneId.of(id)
    } catch (e: Exception) {
        ZoneOffset.UTC
    }
