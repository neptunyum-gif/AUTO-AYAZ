package com.autoayaz.media.data.model

object TurkishCities {
    val all: List<TurkishCity> = listOf(
        TurkishCity("İstanbul", 34, 41.0082, 28.9784),
        TurkishCity("Ankara", 6, 39.9334, 32.8597),
        TurkishCity("İzmir", 35, 38.4237, 27.1428),
        TurkishCity("Bursa", 16, 40.1885, 29.0610),
        TurkishCity("Antalya", 7, 36.8969, 30.7133),
        TurkishCity("Adana", 1, 37.0000, 35.3213),
        TurkishCity("Konya", 42, 37.8746, 32.4932),
        TurkishCity("Gaziantep", 27, 37.0662, 37.3833),
        TurkishCity("Şanlıurfa", 63, 37.1674, 38.7955),
        TurkishCity("Kocaeli", 41, 40.8533, 29.8815),
        TurkishCity("Mersin", 33, 36.8121, 34.6415),
        TurkishCity("Diyarbakır", 21, 37.9144, 40.2306),
        TurkishCity("Hatay", 31, 36.2021, 36.1604),
        TurkishCity("Manisa", 45, 38.6191, 27.4289),
        TurkishCity("Kayseri", 38, 38.7312, 35.4787),
        TurkishCity("Samsun", 55, 41.2867, 36.3300),
        TurkishCity("Balıkesir", 10, 39.6484, 27.8826),
        TurkishCity("Kahramanmaraş", 46, 37.5753, 36.9228),
        TurkishCity("Van", 65, 38.4891, 43.4089),
        TurkishCity("Aydın", 9, 37.8560, 27.8416),
        TurkishCity("Denizli", 20, 37.7765, 29.0864),
        TurkishCity("Sakarya", 54, 40.7569, 30.3781),
        TurkishCity("Tekirdağ", 59, 40.9833, 27.5167),
        TurkishCity("Muğla", 48, 37.2153, 28.3636),
        TurkishCity("Eskişehir", 26, 39.7767, 30.5206),
        TurkishCity("Trabzon", 61, 41.0015, 39.7178),
        TurkishCity("Erzurum", 25, 39.9043, 41.2679),
        TurkishCity("Malatya", 44, 38.3552, 38.3095),
        TurkishCity("Ordu", 52, 40.9839, 37.8764),
        TurkishCity("Elazığ", 23, 38.6810, 39.2264),
        TurkishCity("Sivas", 58, 39.7477, 37.0179),
        TurkishCity("Çanakkale", 17, 40.1553, 26.4142),
        TurkishCity("Edirne", 22, 41.6818, 26.5623),
        TurkishCity("Rize", 53, 41.0201, 40.5234),
        TurkishCity("Afyonkarahisar", 3, 38.7507, 30.5567),
        TurkishCity("Kars", 36, 40.6013, 43.0975),
        TurkishCity("Mardin", 47, 37.3212, 40.7245)
    ).sortedBy { it.name }

    val defaultCity: TurkishCity = all.first { it.name == "İstanbul" }

    fun findByName(name: String): TurkishCity =
        all.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: defaultCity
}
