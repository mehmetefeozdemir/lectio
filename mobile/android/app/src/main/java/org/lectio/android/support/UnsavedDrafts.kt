package org.lectio.android.support

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The lectures with a note being written but not added yet. The draft lives
 * only in memory, so closing Lectio would lose it: the Back button asks first
 * while this isn't empty.
 */
class UnsavedDrafts {
    private val _sessions = MutableStateFlow<Set<String>>(emptySet())
    val sessions: StateFlow<Set<String>> = _sessions.asStateFlow()

    fun mark(sessionId: String, hasText: Boolean) = _sessions.update { if (hasText) it + sessionId else it - sessionId }
}
