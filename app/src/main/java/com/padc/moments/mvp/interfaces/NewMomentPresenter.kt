package com.padc.moments.mvp.interfaces

import android.graphics.Bitmap
import androidx.lifecycle.LiveData
import com.padc.moments.data.vos.PostEdit
import com.padc.moments.data.models.MomentModel
import com.padc.moments.data.models.UserModel
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.delegates.NewMomentImageDelegate
import com.padc.moments.mvp.views.NewMomentView

interface NewMomentPresenter : BasePresenter<NewMomentView> , NewMomentImageDelegate {

    var mMomentModel: MomentModel
    var mUserModel: UserModel

    fun onTapBackButton()

    fun getMomentType(type : String)

    fun onTapCreateButton(moment: MomentVO,title: String,body: String,grade: String)

    fun createMomentImages(bitmap: Bitmap)

    fun initializePhotos(urls: List<String>)
    fun removePhoto(index: Int)
    fun saveEdit(edit: PostEdit, caption: String)
    val saveState: LiveData<PostSaveState>

    val uploadedPhotos: List<String>
    val uploading: Boolean

    fun getTokenByGroup(group : String)

}

enum class PostSaveState { READY, SAVING, SAVED, CONFLICT, FAILED }
