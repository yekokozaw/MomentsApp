package com.padc.moments.data.vos

import com.google.firebase.firestore.Exclude

data class CommentVO(
    var userName : String = "",

    var timestamp: Long = 0L,

    var userProfileImage:String = "",

    var comment : String = "",

    @get:Exclude val documentId: String = ""
)
