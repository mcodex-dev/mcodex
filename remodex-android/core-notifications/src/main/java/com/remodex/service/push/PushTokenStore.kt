package com.remodex.service.push

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushTokenStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun storeToken(token: String) {
        val normalizedToken = token.trim()
        if (normalizedToken.isEmpty()) {
            return
        }

        preferences.edit()
            .putString(KEY_FCM_TOKEN, normalizedToken)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    fun latestToken(): String? = preferences.getString(KEY_FCM_TOKEN, null)

    companion object {
        private const val PREFERENCES_NAME = "remodex.push"
        private const val KEY_FCM_TOKEN = "fcm_token"
        private const val KEY_UPDATED_AT = "updated_at"
    }
}
