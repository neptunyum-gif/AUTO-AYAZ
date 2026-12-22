package com.autoayaz.media.data.model

data class WeatherInfo(
    val cityName: String,
    val temperatureC: Double,
    val apparentTempC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val descriptionTr: String,
    val isDay: Boolean,
    val minTempC: Double,
    val maxTempC: Double,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

data class PrayerTimes(
    val cityName: String,
    val dateLabel: String,
    val hijriLabel: String,
    val imsak: String,
    val gunes: String,
    val ogle: String,
    val ikindi: String,
    val aksam: String,
    val yatsi: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun orderedEntries(): List<Pair<String, String>> = listOf(
        "İmsak" to imsak,
        "Güneş" to gunes,
        "Öğle" to ogle,
        "İkindi" to ikindi,
        "Akşam" to aksam,
        "Yatsı" to yatsi
    )
}

data class NextPrayerStatus(
    val name: String,
    val timeText: String,
    val remainingMinutes: Int
) {
    fun formattedRemaining(): String {
        val hours = remainingMinutes / 60
        val mins = remainingMinutes % 60
        return when {
            hours > 0 -> "$hours sa $mins dk"
            mins > 0 -> "$mins dk"
            else -> "Şimdi"
        }
    }
}

data class TurkishCity(
    val name: String,
    val plateCode: Int,
    val latitude: Double,
    val longitude: Double
)
