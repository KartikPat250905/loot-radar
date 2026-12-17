package com.radarlabs.freegameradar.util

import android.util.Log

actual object Logger {
    actual fun d(tag: String, message: String) {
        try {
            Log.d(tag, message)
        } catch (e: Throwable) {
            println("[$tag] $message")
        }
    }

    actual fun e(tag: String, message: String, throwable: Throwable?) {
        try {
            Log.e(tag, message, throwable)
        } catch (e: Throwable) {
            println("[$tag] $message ${throwable?.message ?: ""}")
        }
    }
}
