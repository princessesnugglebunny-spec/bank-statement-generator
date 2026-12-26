package com.desiigna.statement.core.weather

import kotlin.math.roundToInt

/** Weather as Pirax understands it (ported from tumbil). */
enum class WeatherCondition(val label: String) {
    CLEAR("clear"),
    PARTLY_CLOUDY("partly cloudy"),
    CLOUDY("cloudy"),
    FOG("fog"),
    DRIZZLE("drizzle"),
    RAIN("rain"),
    THUNDER("storm"),
    SNOW("snow"),
}

/** Time of day for the background. */
enum class DayPhase { DAWN, DAY, DUSK, NIGHT }

/** A weather reading. */
data class WeatherReading(
    val temperatureC: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val windKph: Double,
) {
    /** Short line such as `19° clear`. */
    fun summary(): String = "${temperatureC.roundToInt()}\u00b0 ${condition.label}"
}

/**
 * Maps weather codes and decides the background mood.
 * Pure: no network, no Android, no colours.
 */
object WeatherRules {

    /** WMO weather code to a condition. */
    fun conditionFrom(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition.CLEAR
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDER
        else -> WeatherCondition.CLOUDY
    }

    /** Phase of the day from the local hour and the server's day flag. */
    fun phaseAt(hour: Int, isDay: Boolean): DayPhase {
        require(hour in 0..23) { "Hour must be 0..23" }
        if (!isDay) return DayPhase.NIGHT
        return when (hour) {
            in 5..7 -> DayPhase.DAWN
            in 8..16 -> DayPhase.DAY
            in 17..19 -> DayPhase.DUSK
            else -> DayPhase.NIGHT
        }
    }
}
