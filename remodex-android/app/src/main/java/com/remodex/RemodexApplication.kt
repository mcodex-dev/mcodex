package com.remodex

import android.app.Application
import com.remodex.billing.BillingManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import timber.log.Timber

@HiltAndroidApp
class RemodexApplication : Application() {

    @Inject
    lateinit var billingManager: BillingManager

    override fun onCreate() {
        super.onCreate()
        
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        billingManager.initialize()
        
        Timber.d("RemodexApplication initialized")
    }
}
