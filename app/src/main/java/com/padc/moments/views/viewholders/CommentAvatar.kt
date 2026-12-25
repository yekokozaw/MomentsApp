package com.padc.moments.views.viewholders

internal enum class CommentAvatar(val face: String, val background: Int) {
    PANDA("🐼", 0xFFCFF5E7.toInt()),
    BUNNY("🐰", 0xFFFFD9E6.toInt()),
    CAT("🐱", 0xFFE5DFFF.toInt()),
    PUPPY("🐶", 0xFFFFE7C6.toInt()),
    FROG("🐸", 0xFFD5EFFF.toInt()),
    BEAR("🐻", 0xFFFFEDBA.toInt()),
    KOALA("🐨", 0xFFFFDAD0.toInt()),
    CHICK("🐥", 0xFFDFF5D3.toInt());

    companion object {
        private val choices = values()

        // Firestore generates a random ID once. Rebinding a row must keep the same face.
        fun forId(id: String): CommentAvatar =
            choices[(id.hashCode() and Int.MAX_VALUE) % choices.size]
    }
}
