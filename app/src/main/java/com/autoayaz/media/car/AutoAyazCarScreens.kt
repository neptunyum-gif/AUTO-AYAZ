package com.autoayaz.media.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.autoayaz.media.AutoAyazApp
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.TurkishCities
import com.autoayaz.media.data.repository.LifestyleRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AutoAyazDashboardCarScreen(carContext: CarContext) : Screen(carContext) {

    private val app = carContext.applicationContext as AutoAyazApp

    override fun onGetTemplate(): Template {
        val snap = app.container.playbackBridge.snapshot.value
        val weather = app.container.weather.value
        val prayer = app.container.prayerTimes.value
        val nextPrayer = prayer?.let { LifestyleRepository.calculateNextPrayer(it) }

        val listBuilder = ItemList.Builder()

        val nowTitle = snap.current?.title ?: "Şimdi Çalmıyor"
        val nowSubtitle = if (snap.isPlaying) {
            "Oynatılıyor • ${snap.current?.subtitle.orEmpty()}"
        } else {
            "Oynatmak veya duraklatmak için dokunun"
        }
        listBuilder.addItem(
            Row.Builder()
                .setTitle(nowTitle)
                .addText(nowSubtitle)
                .setOnClickListener {
                    app.container.playbackBridge.togglePlayPause()
                    invalidate()
                }
                .build()
        )

        val weatherText = weather?.let {
            "${it.cityName}: ${it.temperatureC.toInt()}°C • ${it.descriptionTr}"
        } ?: "Hava durumu yükleniyor..."
        listBuilder.addItem(
            Row.Builder()
                .setTitle("Hava Durumu")
                .addText(weatherText)
                .setBrowsable(true)
                .setOnClickListener { screenManager.push(WeatherCarScreen(carContext)) }
                .build()
        )

        val prayerText = nextPrayer?.let {
            "${it.name} ${it.timeText} (${it.formattedRemaining()})"
        } ?: "Namaz vakitleri yükleniyor..."
        listBuilder.addItem(
            Row.Builder()
                .setTitle("Namaz Vakitleri")
                .addText(prayerText)
                .setBrowsable(true)
                .setOnClickListener { screenManager.push(PrayerTimesCarScreen(carContext)) }
                .build()
        )

        listBuilder.addItem(
            Row.Builder()
                .setTitle("Canlı Radyo")
                .addText("${app.container.cachedRadio.value.size} istasyon hazır")
                .setBrowsable(true)
                .setOnClickListener {
                    screenManager.push(
                        MediaListCarScreen(carContext, "Canlı Radyo", app.container.cachedRadio.value)
                    )
                }
                .build()
        )

        listBuilder.addItem(
            Row.Builder()
                .setTitle("IPTV Kanalları")
                .addText("${app.container.cachedIptv.value.size} kanal yüklü")
                .setBrowsable(true)
                .setOnClickListener {
                    screenManager.push(
                        MediaListCarScreen(carContext, "IPTV Kanalları", app.container.cachedIptv.value)
                    )
                }
                .build()
        )

        listBuilder.addItem(
            Row.Builder()
                .setTitle("Favoriler & Son Oynatılanlar")
                .addText("Hızlı erişim listesi")
                .setBrowsable(true)
                .setOnClickListener {
                    app.container.scope.launch {
                        val favs = app.container.preferences.favoritesFlow.first()
                        val recents = app.container.preferences.recentsFlow.first()
                        val merged = (favs + recents).distinctBy { it.id }
                        screenManager.push(
                            MediaListCarScreen(carContext, "Favoriler", merged)
                        )
                    }
                }
                .build()
        )

        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle(if (snap.isPlaying) "Duraklat" else "Oynat")
                    .setOnClickListener {
                        app.container.playbackBridge.togglePlayPause()
                        invalidate()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Sonraki")
                    .setOnClickListener {
                        app.container.playbackBridge.skipNext()
                        invalidate()
                    }
                    .build()
            )
            .build()

        return ListTemplate.Builder()
            .setSingleList(listBuilder.build())
            .setTitle("AUTO-AYAZ")
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(actionStrip)
            .build()
    }
}

class MediaListCarScreen(
    carContext: CarContext,
    private val screenTitle: String,
    private val items: List<MediaEntry>
) : Screen(carContext) {

    private val app = carContext.applicationContext as AutoAyazApp

    override fun onGetTemplate(): Template {
        val builder = ItemList.Builder()
        if (items.isEmpty()) {
            builder.setNoItemsMessage("Bu kategoride henüz içerik yok. Telefon uygulamasından ekleyebilirsiniz.")
        } else {
            items.take(6).forEach { entry ->
                builder.addItem(
                    Row.Builder()
                        .setTitle(entry.title)
                        .addText(entry.subtitle.ifBlank { entry.sourceType.labelTr })
                        .setOnClickListener {
                            app.container.playbackBridge.playEntry(entry, items)
                            screenManager.pop()
                        }
                        .build()
                )
            }
        }
        return ListTemplate.Builder()
            .setSingleList(builder.build())
            .setTitle(screenTitle)
            .setHeaderAction(Action.BACK)
            .build()
    }
}

class WeatherCarScreen(carContext: CarContext) : Screen(carContext) {

    private val app = carContext.applicationContext as AutoAyazApp

    override fun onGetTemplate(): Template {
        val weather = app.container.weather.value
        val pane = Pane.Builder()
        if (weather == null) {
            pane.setLoading(true)
        } else {
            pane.addRow(
                Row.Builder()
                    .setTitle("${weather.cityName} • ${weather.temperatureC.toInt()}°C")
                    .addText(weather.descriptionTr)
                    .build()
            )
            pane.addRow(
                Row.Builder()
                    .setTitle("Hissedilen & Min/Maks")
                    .addText("${weather.apparentTempC.toInt()}°C • ${weather.minTempC.toInt()}° / ${weather.maxTempC.toInt()}°")
                    .build()
            )
            pane.addRow(
                Row.Builder()
                    .setTitle("Nem & Rüzgar")
                    .addText("%${weather.humidityPercent} • ${weather.windSpeedKmh.toInt()} km/sa")
                    .build()
            )
        }
        pane.addAction(
            Action.Builder()
                .setTitle("Yenile")
                .setOnClickListener {
                    app.container.refreshLifestyle()
                    invalidate()
                }
                .build()
        )
        return PaneTemplate.Builder(pane.build())
            .setTitle("Hava Durumu")
            .setHeaderAction(Action.BACK)
            .build()
    }
}

class PrayerTimesCarScreen(carContext: CarContext) : Screen(carContext) {

    private val app = carContext.applicationContext as AutoAyazApp

    override fun onGetTemplate(): Template {
        val prayer = app.container.prayerTimes.value
        val pane = Pane.Builder()
        if (prayer == null) {
            pane.setLoading(true)
        } else {
            val next = LifestyleRepository.calculateNextPrayer(prayer)
            pane.addRow(
                Row.Builder()
                    .setTitle("${prayer.cityName} • Sonraki: ${next.name}")
                    .addText("${next.timeText} (${next.formattedRemaining()})")
                    .build()
            )
            pane.addRow(
                Row.Builder()
                    .setTitle("Sabah / Öğle")
                    .addText("İmsak ${prayer.imsak} • Güneş ${prayer.gunes} • Öğle ${prayer.ogle}")
                    .build()
            )
            pane.addRow(
                Row.Builder()
                    .setTitle("Akşam / Yatsı")
                    .addText("İkindi ${prayer.ikindi} • Akşam ${prayer.aksam} • Yatsı ${prayer.yatsi}")
                    .build()
            )
        }
        pane.addAction(
            Action.Builder()
                .setTitle("Yenile")
                .setOnClickListener {
                    app.container.refreshLifestyle()
                    invalidate()
                }
                .build()
        )
        pane.addAction(
            Action.Builder()
                .setTitle("Şehir Değiştir")
                .setOnClickListener {
                    screenManager.push(CityPickerCarScreen(carContext))
                }
                .build()
        )
        return PaneTemplate.Builder(pane.build())
            .setTitle("Namaz Vakitleri")
            .setHeaderAction(Action.BACK)
            .build()
    }
}

class CityPickerCarScreen(carContext: CarContext) : Screen(carContext) {

    private val app = carContext.applicationContext as AutoAyazApp

    override fun onGetTemplate(): Template {
        val builder = ItemList.Builder()
        listOf("İstanbul", "Ankara", "İzmir", "Bursa", "Antalya", "Konya").forEach { cityName ->
            val city = TurkishCities.findByName(cityName)
            builder.addItem(
                Row.Builder()
                    .setTitle(city.name)
                    .addText("Plaka ${city.plateCode}")
                    .setOnClickListener {
                        app.container.scope.launch {
                            app.container.preferences.setSelectedCity(city.name)
                            app.container.refreshLifestyle(city.name)
                            screenManager.pop()
                        }
                    }
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setSingleList(builder.build())
            .setTitle("Şehir Seç")
            .setHeaderAction(Action.BACK)
            .build()
    }
}
