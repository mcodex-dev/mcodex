package com.remodex

import android.app.Application
import com.remodex.billing.BillingManager
import dagger.hilt.android.HiltAndroidApp
import io.sentry.android.core.SentryAndroid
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

        if (BuildConfig.SENTRY_DSN.isNotBlank()) {
            SentryAndroid.init(this) { options ->
                options.dsn = BuildConfig.SENTRY_DSN
            }
            Timber.tag("PairingDebug").d("Sentry pairing diagnostics enabled")
        } else {
            Timber.tag("PairingDebug").d("Sentry pairing diagnostics disabled; no DSN configured")
        }

        billingManager.initialize()

        Timber.d("RemodexApplication initialized")
    }
}
