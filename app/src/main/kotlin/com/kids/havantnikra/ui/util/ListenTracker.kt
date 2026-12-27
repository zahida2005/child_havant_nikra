package com.kids.havantnikra.ui.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Marker values for stories whose read-aloud (TTS) was used. */
enum class ListenMark { BEFORE_FIRST_ANSWER, AFTER_FIRST_ANSWER }

/**
 * Remembers (persistently) which stories were listened to via read-aloud.
 * BEFORE_FIRST_ANSWER (purple) is sticky and wins over AFTER_FIRST_ANSWER (light blue).
 */
class ListenTracker(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("listen_marks", Context.MODE_PRIVATE)

    private val _marks = MutableStateFlow(load())
    val marks: StateFlow<Map<String, ListenMark>> = _marks.asStateFlow()

    private fun load(): Map<String, ListenMark> =
        prefs.all.mapNotNull { (k, v) ->
            when (v as? String) {
                "P" -> k to ListenMark.BEFORE_FIRST_ANSWER
                "C" -> k to ListenMark.AFTER_FIRST_ANSWER
                else -> null
            }
        }.toMap()

    fun record(storyId: String, answeredFirstQuestion: Boolean) {
        if (storyId.isBlank()) return
        val existing = _marks.value[storyId]
        val newMark = if (answeredFirstQuestion) {
            existing ?: ListenMark.AFTER_FIRST_ANSWER
        } else {
            ListenMark.BEFORE_FIRST_ANSWER
        }
        if (newMark == existing) return
        prefs.edit().putString(storyId, if (newMark == ListenMark.BEFORE_FIRST_ANSWER) "P" else "C").apply()
        _marks.value = _marks.value + (storyId to newMark)
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _marks.value = emptyMap()
    }
}
