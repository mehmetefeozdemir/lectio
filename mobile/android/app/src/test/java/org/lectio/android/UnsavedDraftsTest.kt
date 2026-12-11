package org.lectio.android

import org.junit.Assert.assertEquals
import org.junit.Test
import org.lectio.android.support.UnsavedDrafts

class UnsavedDraftsTest {
    @Test
    fun aLectureCountsOnlyWhileItsNoteHasText() {
        val drafts = UnsavedDrafts()
        drafts.mark("a", hasText = true)
        drafts.mark("b", hasText = true)
        drafts.mark("a", hasText = false)
        assertEquals(setOf("b"), drafts.sessions.value)
        drafts.mark("b", hasText = false)
        assertEquals(emptySet<String>(), drafts.sessions.value)
    }
}
