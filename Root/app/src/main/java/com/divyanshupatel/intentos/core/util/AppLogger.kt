package com.divyanshupatel.intentos.core.util

import android.util.Log
import com.divyanshupatel.intentos.BuildConfig

/**
 * IntentOS Logger with level-based toggle. In debug builds: all logs shown (VERBOSE and above). In
 * release builds: only WARN and above.
 *
 * Usage: AppLogger.d("MyTag", "Some debug info") AppLogger.e("MyTag", "Error occurred", exception)
 */
object AppLogger {

    enum class Level(val priority: Int) {
        VERBOSE(Log.VERBOSE),
        DEBUG(Log.DEBUG),
        INFO(Log.INFO),
        WARN(Log.WARN),
        ERROR(Log.ERROR)
    }

    // In debug: show everything. In release: WARN+
    private val minLevel: Level = if (BuildConfig.DEBUG) Level.VERBOSE else Level.WARN

    private fun shouldLog(level: Level): Boolean = level.priority >= minLevel.priority

    /** Verbose — finest detail, only in debug */
    fun v(tag: String, message: String) {
        if (shouldLog(Level.VERBOSE)) Log.v("IntentOS/$tag", message)
    }

    /** Debug — development-time diagnostics */
    fun d(tag: String, message: String) {
        if (shouldLog(Level.DEBUG)) Log.d("IntentOS/$tag", message)
    }

    /** Info — notable events (screen transitions, API calls) */
    fun i(tag: String, message: String) {
        if (shouldLog(Level.INFO)) Log.i("IntentOS/$tag", message)
    }

    /** Warn — recoverable issues */
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        if (shouldLog(Level.WARN)) {
            if (throwable != null) Log.w("IntentOS/$tag", message, throwable)
            else Log.w("IntentOS/$tag", message)
        }
    }

    /** Error — failures that need attention */
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (shouldLog(Level.ERROR)) {
            if (throwable != null) Log.e("IntentOS/$tag", message, throwable)
            else Log.e("IntentOS/$tag", message)
        }
    }
}
