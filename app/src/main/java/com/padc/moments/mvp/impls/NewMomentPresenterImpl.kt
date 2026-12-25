package com.padc.moments.mvp.impls

import android.graphics.Bitmap
import androidx.lifecycle.MutableLiveData
import com.padc.moments.data.vos.PostEdit
import com.padc.moments.mvp.interfaces.PostSaveState
import android.util.Log
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import com.padc.moments.data.models.MomentModel
import com.padc.moments.data.models.MomentModelImpl
import com.padc.moments.data.models.UserModel
import com.padc.moments.data.models.UserModelImpl
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.mvp.interfaces.NewMomentPresenter
import com.padc.moments.mvp.views.NewMomentView
import com.padc.moments.network.storage.getAccessToken
import com.padc.moments.network.storage.sendMessageToTopic

class NewMomentPresenterImpl: NewMomentPresenter , ViewModel() {

    private var mView:NewMomentView? = null
    private var tokens : List<String> = listOf()
    private var momentType : String = ""
    override var mMomentModel: MomentModel = MomentModelImpl
    override var mUserModel: UserModel = UserModelImpl

    override fun initPresenter(view: NewMomentView) {
        mView = view
    }

    override fun onUIReady(lifecycleOwner: LifecycleOwner) {
        mUserModel.getUsers(
            onSuccess = {
                mView?.showUserInformation(it)
            },
            onFailure = {
                mView?.showError(it)
            }
        )
    }

    override fun onTapAddImageButton() {
        mView?.showGallery()
    }

    override fun onTapBackButton() {
        mView?.navigateToPreviousScreen()
    }

    override fun getMomentType(type: String) {
        momentType = type
    }

    override fun onTapCreateButton(moment:MomentVO,title: String,body: String,grade : String) {
        val topicGrade = getTokenByGroupType(grade)
        mMomentModel.createMoment(moment, grade = momentType)
        mView?.finishFragment(topicGrade)
    }

    private fun getTokenByGroupType(grade : String): String {
        return when(grade) {
            "all" -> "all"
            "FirstYear" -> "first"
            "SecondYear" -> "second"
            "ThirdYear" -> "third"
            "FourthYear" -> "fourth"
            "FifthYear" -> "fifth"
            "FinalYear" -> "final"
            else -> throw IllegalArgumentException("Invalid grade: $grade")
        }
    }

    private val photos = mutableListOf<String>()
    private var initialized = false
    override val saveState = MutableLiveData(PostSaveState.READY)

    override fun initializePhotos(urls: List<String>) {
        if (initialized) return
        initialized = true
        photos.addAll(urls)
    }

    override fun removePhoto(index: Int) {
        photos.removeAt(index)
    }

    override fun saveEdit(edit: PostEdit, caption: String) {
        if (uploading || saveState.value == PostSaveState.SAVING) return
        val changes = edit.changes(caption, photos)
        if (changes.isEmpty() || (caption.isBlank() && photos.isEmpty())) return
        saveState.value = PostSaveState.SAVING
        mMomentModel.updatePost(momentType, edit, changes)
            .addOnSuccessListener { saved ->
                saveState.value = if (saved) PostSaveState.SAVED else PostSaveState.CONFLICT
            }
            .addOnFailureListener { saveState.value = PostSaveState.FAILED }
    }

    override val uploadedPhotos: List<String> get() = photos
    override var uploading = false
        private set

    override fun createMomentImages(bitmap: Bitmap) {
        uploading = true
        mMomentModel.updateAndUploadMomentImage(
            bitmap,
            onSuccess = {
                photos.add(it)
                uploading = false
                mView?.imageReady(true)
            }, onFailure = {
                uploading = false
                mView?.imageReady(false)
            }
        )
    }

    override fun getTokenByGroup(
        group: String
    ) {
        mUserModel.getTokenByGroup(group,
            onSuccess = {
                tokens = it
            }, onFailure = {
                mView?.showError(it)
            })
    }


}