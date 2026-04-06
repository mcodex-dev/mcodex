package com.remodex.security

import timber.log.Timber

internal object SecurityLog {
    private const val TAG = "CoreCrypto"

    fun w(message: String, vararg args: Any?) {
        Timber.tag(TAG).w(message, *args)
    }

    fun w(throwable: Throwable, message: String, vararg args: Any?) {
        Timber.tag(TAG).w(throwable, message, *args)
    }

    fun redact(value: String?): String {
        if (value.isNullOrBlank()) {
            return "<redacted>"
        }

        return when {
            value.length <= 8 -> "<redacted:${value.length}>"
            else -> value.take(4) + "…" + value.takeLast(4)
        }
    }
}
