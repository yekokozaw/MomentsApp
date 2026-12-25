package com.padc.moments.data.vos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostEditTest {
    private val original = PostEdit("123", "Kickoff", "a,b,")

    @Test fun captionOnlyPreservesOriginalMediaAndOtherFields() {
        assertEquals(mapOf("caption" to "Final"), original.changes("Final", original.photos))
        assertTrue(original.changes("Kickoff", original.photos).isEmpty())
    }

    @Test fun replacesOrRemovesPhotosWithoutChangingCaption() {
        assertEquals(mapOf("image_url" to "b,c"), original.changes("Kickoff", listOf("b", "c")))
        assertEquals(mapOf("image_url" to ""), original.changes("Kickoff", emptyList()))
    }

    @Test fun detectsDeletedOrChangedPost() {
        assertTrue(original.matches("Kickoff", "a,b,"))
        assertFalse(original.matches(null, null))
        assertFalse(original.matches("Changed", "a,b,"))
        assertFalse(original.matches("Kickoff", "b"))
    }
}
