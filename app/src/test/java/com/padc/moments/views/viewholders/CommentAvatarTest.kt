package com.padc.moments.views.viewholders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class CommentAvatarTest {
    @Test fun retainsFaceAcrossRebinding() {
        val id = "jXK5qNCqT9mJ2MzYiBxp"
        val first = CommentAvatar.forId(id)
        CommentAvatar.forId("another-comment")
        assertSame(first, CommentAvatar.forId(id))
    }

    @Test fun legacyTimestampIdsUseAllFaces() {
        val faces = (0..99).map { CommentAvatar.forId((1700000000000L + it).toString()) }
        assertEquals(CommentAvatar.values().toSet(), faces.toSet())
    }
}
