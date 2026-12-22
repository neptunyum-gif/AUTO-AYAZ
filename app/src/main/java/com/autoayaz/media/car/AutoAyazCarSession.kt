package com.autoayaz.media.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session

class AutoAyazCarSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen =
        AutoAyazDashboardCarScreen(carContext)
}
