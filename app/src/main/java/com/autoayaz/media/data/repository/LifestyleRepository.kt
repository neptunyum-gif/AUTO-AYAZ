package com.autoayaz.media.data.repository

import com.autoayaz.media.data.model.NextPrayerStatus
import com.autoayaz.media.data.model.PrayerTimes
import com.autoayaz.media.data.model.TurkishCity
import com.autoayaz.media.data.model.WeatherInfo
import com.autoayaz.media.data.network.HttpClientProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

class LifestyleRepository {

    suspend fun fetchWeather(city: TurkishCity): Result<WeatherInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day" +
                    "&daily=temperature_2m_max,temperature_2m_min&timezone=Europe%%2FIstanbul",
                city.latitude,
                city.longitude
            )
            val root = JSONObject(HttpClientProvider.getText(url))
            val current = root.getJSONObject("current")
            val daily = root.optJSONObject("daily")
            val code = current.optInt("weather_code", 0)
            WeatherInfo(
                cityName = city.name,
                temperatureC = current.optDouble("temperature_2m", 0.0),
                apparentTempC = current.optDouble("apparent_temperature", 0.0),
                humidityPercent = current.optInt("relative_humidity_2m", 0),
                windSpeedKmh = current.optDouble("wind_speed_10m", 0.0),
                weatherCode = code,
                descriptionTr = mapWmoCodeToTurkish(code),
                isDay = current.optInt("is_day", 1) == 1,
                minTempC = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, 0.0) ?: 0.0,
                maxTempC = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, 0.0) ?: 0.0
            )
        }
    }

    /**
     * Diyanet İşleri Başkanlığı hesaplama metodu (method=13) ile namaz vakitlerini çeker.
     */
    suspend fun fetchPrayerTimes(city: TurkishCity): Result<PrayerTimes> = withContext(Dispatchers.IO) {
        runCatching {
            val url = String.format(
                Locale.US,
                "https://api.aladhan.com/v1/timings?latitude=%.4f&longitude=%.4f&method=13",
                city.latitude,
                city.longitude
            )
            val root = JSONObject(HttpClientProvider.getText(url))
            val data = root.getJSONObject("data")
            val timings = data.getJSONObject("timings")
            val date = data.optJSONObject("date")
            val readable = date?.optString("readable", "").orEmpty()
            val hijriObj = date?.optJSONObject("hijri")
            val hijriLabel = if (hijriObj != null) {
                val day = hijriObj.optString("day")
                val month = hijriObj.optJSONObject("month")?.optString("en").orEmpty()
                val year = hijriObj.optString("year")
                "$day $month $year".trim()
            } else {
                ""
            }
            PrayerTimes(
                cityName = city.name,
                dateLabel = readable,
                hijriLabel = hijriLabel,
                imsak = cleanTime(timings.optString("Fajr")),
                gunes = cleanTime(timings.optString("Sunrise")),
                ogle = cleanTime(timings.optString("Dhuhr")),
                ikindi = cleanTime(timings.optString("Asr")),
                aksam = cleanTime(timings.optString("Maghrib")),
                yatsi = cleanTime(timings.optString("Isha"))
            )
        }
    }

    companion object {
        private fun cleanTime(raw: String): String =
            raw.substringBefore(' ').trim()

        fun mapWmoCodeToTurkish(code: Int): String = when (code) {
            0 -> "Açık"
            1 -> "Az Bulutlu"
            2 -> "Parçalı Bulutlu"
            3 -> "Çok Bulutlu"
            45, 48 -> "Sisli"
            51, 53, 55 -> "Çiseleme"
            56, 57 -> "Dondurucu Çiseleme"
            61 -> "Hafif Yağmurlu"
            63 -> "Yağmurlu"
            65 -> "Kuvvetli Yağmurlu"
            66, 67 -> "Dondurucu Yağmur"
            71, 73, 75 -> "Kar Yağışlı"
            77 -> "Kar Tanesi"
            80, 81, 82 -> "Sağanak Yağışlı"
            85, 86 -> "Kar Sağanağı"
            95 -> "Gök Gürültülü Fırtına"
            96, 99 -> "Dolu ve Fırtına"
            else -> "Değişken"
        }

        fun calculateNextPrayer(
            times: PrayerTimes,
            nowHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            nowMinute: Int = Calendar.getInstance().get(Calendar.MINUTE)
        ): NextPrayerStatus {
            val nowTotal = nowHour * 60 + nowMinute
            val ordered = times.orderedEntries()
            for ((name, timeStr) in ordered) {
                val mins = parseMinutesOfDay(timeStr) ?: continue
                if (mins > nowTotal) {
                    return NextPrayerStatus(name, timeStr, mins - nowTotal)
                }
            }
            val tomorrowImsak = parseMinutesOfDay(times.imsak) ?: (5 * 60)
            val remaining = (24 * 60 - nowTotal) + tomorrowImsak
            return NextPrayerStatus("İmsak", times.imsak, remaining)
        }

        internal fun parseMinutesOfDay(timeStr: String): Int? {
            val parts = timeStr.trim().split(":")
            if (parts.size < 2) return null
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            if (h !in 0..23 || m !in 0..59) return null
            return h * 60 + m
        }
    }
}
