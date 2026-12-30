package com.imtrinity94.hingetimes.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/** Sunrise, sunset and the moon, worked out on the phone. */
object Almanac {

    /** Sunrise and sunset in the city's own time. Null when the sun doesn't rise or set that day. */
    fun sun(date: LocalDate, lat: Double, lon: Double, zone: ZoneId): Pair<LocalTime, LocalTime>? {
        val rise = sunEvent(date, lat, lon, rising = true) ?: return null
        val set = sunEvent(date, lat, lon, rising = false) ?: return null
        return rise.atZone(zone).toLocalTime() to set.atZone(zone).toLocalTime()
    }

    /** NOAA's formula for the moment the sun's upper edge crosses the horizon; good to about a minute. */
    private fun sunEvent(date: LocalDate, lat: Double, lon: Double, rising: Boolean): Instant? {
        var minutes = 720.0 - 4 * lon // solar noon, near enough to start from
        repeat(3) {
            val t = ((date.toEpochDay() + 2440587.5 + minutes / 1440.0) - 2451545.0) / 36525.0
            val meanLon = rad((280.46646 + t * (36000.76983 + t * 0.0003032)).mod(360.0))
            val anomaly = rad(357.52911 + t * (35999.05029 - 0.0001537 * t))
            val ecc = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
            val centre = sin(anomaly) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
                sin(2 * anomaly) * (0.019993 - 0.000101 * t) + sin(3 * anomaly) * 0.000289
            val omega = rad(125.04 - 1934.136 * t)
            val apparent = rad(Math.toDegrees(meanLon) + centre - 0.00569 - 0.00478 * sin(omega))
            val tilt = rad(23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0 + 0.00256 * cos(omega))
            val decl = kotlin.math.asin(sin(tilt) * sin(apparent))
            val y = tan(tilt / 2).let { it * it }
            val eqTime = 4 * Math.toDegrees(
                y * sin(2 * meanLon) - 2 * ecc * sin(anomaly) + 4 * ecc * y * sin(anomaly) * cos(2 * meanLon) -
                    0.5 * y * y * sin(4 * meanLon) - 1.25 * ecc * ecc * sin(2 * anomaly)
            )
            val cosHour = cos(rad(90.833)) / (cos(rad(lat)) * cos(decl)) - tan(rad(lat)) * tan(decl)
            if (cosHour < -1 || cosHour > 1) return null
            val hour = Math.toDegrees(acos(cosHour))
            minutes = 720 - 4 * (lon + if (rising) hour else -hour) - eqTime
        }
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().plusSeconds((minutes * 60).roundToLong())
    }

    private fun rad(d: Double) = d * PI / 180

    /** [age]: 0 = new moon, 0.5 = full moon, up to 1. */
    data class Moon(val age: Double, val name: String)

    private const val MONTH = 29.530588853

    /** The moon at midday (UTC) on [date], from the mean length of a lunar month; good to about half a day. */
    fun moon(date: LocalDate): Moon {
        // New moon of 6 January 2000, 18:14 UTC.
        val days = date.toEpochDay() + 0.5 - 10962.7597
        val age = days / MONTH - floor(days / MONTH)
        val name = when ((age * 8 + 0.5).toInt() % 8) {
            0 -> "new"
            1 -> "waxing crescent"
            2 -> "first quarter"
            3 -> "waxing gibbous"
            4 -> "full"
            5 -> "waning gibbous"
            6 -> "last quarter"
            else -> "waning crescent"
        }
        return Moon(age, name)
    }
}
