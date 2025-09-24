package com.padc.moments.data.models

import android.content.Context
import com.padc.moments.data.vos.TokenVO
import com.padc.moments.data.vos.UserVO
import com.padc.moments.network.auth.AuthManager
import com.padc.moments.network.auth.FirebaseAuthManager

object AuthenticationModelImpl : AuthenticationModel {

    override var mAuthManager: AuthManager = FirebaseAuthManager

    fun initDatabase(context: Context){
    }

    override fun login(
        phoneNumber: String,
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        mAuthManager.login(phoneNumber,email, password, onSuccess, onFailure)
    }

    override fun register(
        userName: String,
        phoneNumber: String,
        email: String,
        password: String,
        birthDate: String,
        gender: String,
        imageUrl:String,
        fcmKey:String,
        grade : String,
        onSuccess: (user: UserVO) -> Unit,
        onFailure: (String) -> Unit
    ) {
        mAuthManager.register(userName, phoneNumber, email, password, birthDate, gender,imageUrl,fcmKey, grade, onSuccess, onFailure)
    }

    override fun getUserIdFromDb(): String {
        //val token = mMomentDatabase?.getDao()?.getToken()
        return ""
    }

    override fun addToken(token: TokenVO) {
        //mMomentDatabase?.getDao()?.addToken(token)
    }

    override fun deleteToken() {
        //mMomentDatabase?.getDao()?.deleteToken()
    }

    override fun getToken(): TokenVO? {
        return null
    }
}