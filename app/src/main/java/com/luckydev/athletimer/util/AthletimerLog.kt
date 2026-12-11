package com.luckydev.athletimer.util

import android.util.Log
import kotlinx.coroutines.CancellationException

object AthletimerLog {
    const val TAG = "Athletimer"

    fun rethrowIfCancellation(throwable: Throwable) {
        if (throwable is CancellationException) {
            throw throwable
        }
    }

    fun w(component: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            rethrowIfCancellation(throwable)
        }
        try {
            if (throwable != null) {
                Log.w(TAG, "[$component] $message", throwable)
            } else {
                Log.w(TAG, "[$component] $message")
            }
        } catch (_: RuntimeException) {
            // Unmocked android.util.Log in pure JVM unit tests
            val suffix = throwable?.let { ": ${it::class.java.simpleName}: ${it.message}" }.orEmpty()
            System.err.println("$TAG [$component] $message$suffix")
        }
    }
}
