package com.padc.moments.data.models

import com.padc.moments.data.vos.PostEdit
import com.google.android.gms.tasks.Task

import android.graphics.Bitmap
import com.padc.moments.data.vos.CommentVO
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.network.storage.CloudFireStoreFirebaseApi
import java.io.File

interface MomentModel {
    var mFirebaseApi: CloudFireStoreFirebaseApi

    fun updatePost(feed: String, edit: PostEdit, changes: Map<String, String>): Task<Boolean>

    fun createMoment(moment: MomentVO,grade : String)

    fun deleteMoment(
        momentId: String,
        grade: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    )

    fun updateAndUploadMomentImage(bitmap: Bitmap,onSuccess: (String) -> Unit,onFailure: (String) -> Unit)

    fun addCommentToMoment(
        momentId: String,
        comment: CommentVO,
        momentType : String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    )

    fun deleteComment(
        momentId: String,
        momentType: String,
        commentId: String,
        onSuccess: () -> Unit,
        onFailure: () -> Unit
    )

    fun getCommentFromMoment(
        momentId: String,
        momentType: String,
        onSuccess: (comments: List<CommentVO>) -> Unit,
        onFailure: (String) -> Unit
    )


    fun getMoments(
        type : String,
        onSuccess: (moments: List<MomentVO>) -> Unit,
        onFailure: (String) -> Unit
    )

    fun getSingleMoment(
        momentType: String,
        momentId: String,
        onSuccess: (moment : MomentVO) -> Unit,
        onFailure: (String) -> Unit
    )

    fun setMomentLike(momentId: String, grade: String, userId: String, userName: String, liked: Boolean, onFailure: (String) -> Unit)

    fun addMomentToUserBookmarked(currentUserId:String,moment: MomentVO)

    fun deleteMomentFromUserBookmarked(currentUserId: String,momentId:String)

    fun getMomentsFromUserBookmarked(
        currentUserId: String,
        onSuccess: (moments: List<MomentVO>) -> Unit,
        onFailure: (String) -> Unit
    )

}