package com.padc.moments.utils

import android.content.Context
import android.content.SharedPreferences

class SharedPreferencesHelper(context: Context) {

    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object{
        private const val PREFS_NAME = "user_prefs"
        private const val ADMIN = "admin"
    }

    fun saveAdmin() {
        with(sharedPreferences.edit()) {
            putBoolean(ADMIN, true)
            commit()
        }
    }

    fun getIsAdmin() : Boolean {
        val userId = sharedPreferences.getBoolean(ADMIN, false)
        return  userId
    }
}