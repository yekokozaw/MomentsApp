package com.padc.moments.data.models

import android.graphics.Bitmap
import com.padc.moments.data.vos.UserVO
import com.padc.moments.network.storage.CloudFireStoreFirebaseApiImpl
import com.padc.moments.network.storage.CloudFireStoreFirebaseApi

object UserModelImpl : UserModel {

    override var mFirebaseApi: CloudFireStoreFirebaseApi = CloudFireStoreFirebaseApiImpl

    override fun addUser(user: UserVO) {
        mFirebaseApi.addUser(user)
    }

    override fun addUserToGroup(
        userId: String,
        grade: String,
        token: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.addUserToGroup(userId,grade,token,onSuccess,onFailure)
    }

    override fun deleteUserFromGroup(userId: String, grade: String) {
        mFirebaseApi.deleteUserFromGroup(userId, grade = grade)
    }

    override fun getTokenByGroup(
        group: String,
        onSuccess: (tokens: List<String>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.getTokenByGroup(group,onSuccess,onFailure)
    }

    override fun updateAndUploadProfileImage(bitmap: Bitmap, user: UserVO) {
        mFirebaseApi.updateAndUploadProfileImage(bitmap,user)
    }

    override fun getUsers(
        onSuccess: (users: List<UserVO>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.getUsers(onSuccess = onSuccess, onFailure = onFailure)
    }

    override fun getSpecificUser(userId: String,onSuccess: (users: UserVO) -> Unit, onFailure: (String) -> Unit) {
        mFirebaseApi.getSpecificUser(userId,onSuccess,onFailure)
    }

    override fun uploadFCMToken(
        userId: String, token : String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mFirebaseApi.updateFCMToken(userId,token,onSuccess,onFailure)
    }

}