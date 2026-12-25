package com.padc.moments.data.models

import android.graphics.Bitmap
import com.padc.moments.data.vos.UserVO
import com.padc.moments.network.storage.CloudFireStoreFirebaseApi

interface UserModel {

    var mFirebaseApi: CloudFireStoreFirebaseApi

    fun addUser(user: UserVO)

    fun addUserToGroup(
        userId: String,
        grade: String,
        token: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    )

    fun deleteUserFromGroup(userId : String,grade: String)
    fun getTokenByGroup(
        group: String,
        onSuccess: (tokens: List<String>) -> Unit,
        onFailure: (String) -> Unit
    )

    fun updateAndUploadProfileImage(bitmap: Bitmap, user: UserVO)

    fun getUsers(
        onSuccess: (users: List<UserVO>) -> Unit,
        onFailure: (String) -> Unit
    )

    fun getSpecificUser(
        userId: String,
        onSuccess: (users: UserVO) -> Unit,
        onFailure: (String) -> Unit
    )

    fun uploadFCMToken(
        userId: String,
        token: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    )

}