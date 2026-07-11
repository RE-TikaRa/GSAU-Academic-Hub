package com.tika.acadhub

import android.app.Application
import com.google.android.material.color.DynamicColors

class AcadHubApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
    }
}
