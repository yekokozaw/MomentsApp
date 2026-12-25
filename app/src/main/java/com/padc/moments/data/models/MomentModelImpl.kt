package com.padc.moments.data.models

import com.padc.moments.data.vos.PostEdit
import com.google.android.gms.tasks.Task

import android.graphics.Bitmap
import com.padc.moments.data.vos.CommentVO
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.network.storage.CloudFireStoreFirebaseApiImpl
import com.padc.moments.network.storage.CloudFireStoreFirebaseApi
import java.io.File

object MomentModelImpl : MomentModel {

    override var mFirebaseApi: CloudFireStoreFirebaseApi = CloudFireStoreFirebaseApiImpl

    override fun updatePost(feed: String, edit: PostEdit, changes: Map<String, String>): Task<Boolean>
        = mFirebaseApi.updatePost(feed, edit, changes)

    override fun createMoment(moment: MomentVO,grade : String) {
        mFirebaseApi.createMoment(moment,grade)
    }

    override fun deleteMoment(
        momentId: String,
        grade: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.deleteMoment(momentId,grade, onSuccess, onFailure)
    }

    override fun updateAndUploadMomentImage(bitmap: Bitmap,onSuccess: (String) -> Unit,onFailure: (String) -> Unit) {
        mFirebaseApi.updateAndUploadMomentImage(bitmap,onSuccess,onFailure)
    }

    override fun addCommentToMoment(
        momentId: String,
        comment: CommentVO,
        momentType : String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.addCommentToMoment(momentId, comment,momentType, onSuccess, onFailure)
    }

    override fun deleteComment(
        momentId: String,
        momentType: String,
        commentId: String,
        onSuccess: () -> Unit,
        onFailure: () -> Unit
    ) {
        mFirebaseApi.deleteComment(momentId, momentType, commentId, onSuccess, onFailure)
    }

    override fun getCommentFromMoment(
        momentId: String,
        momentType: String,
        onSuccess: (comments: List<CommentVO>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.getCommentFromMoment(momentId,momentType,onSuccess,onFailure)
    }



    override fun getMoments(
        type : String,
        onSuccess: (moments: List<MomentVO>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.getMoments(type,onSuccess = onSuccess, onFailure = onFailure)
    }

    override fun getSingleMoment(
        momentType: String,
        momentId: String,
        onSuccess: (moment: MomentVO) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.getSingleMoment(momentType,momentId,onSuccess,onFailure)
    }


    override fun setMomentLike(momentId: String, grade: String, userId: String, userName: String, liked: Boolean, onFailure: (String) -> Unit) {
        mFirebaseApi.setMomentLike(momentId, grade, userId, userName, liked, onFailure)
    }

    override fun addMomentToUserBookmarked(currentUserId: String, moment: MomentVO) {
        mFirebaseApi.addMomentToUserBookmarked(currentUserId,moment)
    }

    override fun deleteMomentFromUserBookmarked(currentUserId: String, momentId: String) {
        mFirebaseApi.deleteMomentFromUserBookmarked(currentUserId,momentId)
    }

    override fun getMomentsFromUserBookmarked(
        currentUserId: String,
        onSuccess: (moments: List<MomentVO>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.getMomentsFromUserBookmarked(currentUserId, onSuccess, onFailure)
    }

}