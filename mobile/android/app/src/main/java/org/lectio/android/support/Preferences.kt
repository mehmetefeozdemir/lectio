package org.lectio.android.support

import android.content.Context
import androidx.core.content.edit

/**
 * Small choices kept on this device only (not in the library, whose format
 * the desktop shares): whether the welcome tour was seen, and whether the
 * Back button asks before closing Lectio.
 */
class LectioPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var askBeforeClosing: Boolean
        get() = prefs.getBoolean(ASK_BEFORE_CLOSING, true)
        set(value) = prefs.edit { putBoolean(ASK_BEFORE_CLOSING, value) }

    var hasSeenWelcome: Boolean
        get() = prefs.getBoolean(SEEN_WELCOME, false)
        set(value) = prefs.edit { putBoolean(SEEN_WELCOME, value) }

    private companion object {
        const val FILE = "lectio"
        const val ASK_BEFORE_CLOSING = "askBeforeClosing"
        const val SEEN_WELCOME = "seenWelcome"
    }
}
