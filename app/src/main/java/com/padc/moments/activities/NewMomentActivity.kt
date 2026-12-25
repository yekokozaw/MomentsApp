package com.padc.moments.activities

import android.Manifest
import android.adservices.topics.Topic
import android.app.Activity
import android.content.Context
import com.padc.moments.utils.SharedPreferencesHelper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.padc.moments.adapters.NewMomentImageAdapter
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.data.vos.PostEdit
import com.padc.moments.mvp.interfaces.PostSaveState
import com.padc.moments.data.vos.UserVO
import com.padc.moments.databinding.ActivityNewMomentBinding
import com.padc.moments.databinding.BottoomSheetDialogChooseImageBinding
import com.padc.moments.mvp.impls.NewMomentPresenterImpl
import com.padc.moments.mvp.interfaces.NewMomentPresenter
import com.padc.moments.mvp.views.NewMomentView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.padc.moments.network.storage.getAccessToken
import com.padc.moments.network.storage.sendMessageToTopic
import com.padc.moments.utils.makeToast
import com.padc.moments.R
import androidx.core.widget.doAfterTextChanged
import java.io.IOException

class NewMomentActivity : AppCompatActivity(), NewMomentView {

    private lateinit var binding: ActivityNewMomentBinding
    // Adapter
    private lateinit var mAdapter: NewMomentImageAdapter
    private var mGrade : String = ""

    // Presenter
    private lateinit var mPresenter: NewMomentPresenter

    // General
    private lateinit var imageUri : Uri
    private var userName: String = ""
    private var userProfileImage: String = ""
    private val userId by lazy { SharedPreferencesHelper(this).feedIdentity() }
    private lateinit var dialog:BottomSheetDialog

    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            imageUri = uri
            uploadImage()
        } else {
            makeToast(this, "No image selected")
        }
    }

//    private val cropActivityResultContract = object : ActivityResultContract<Any?,Uri?>(){
//        override fun createIntent(context: Context, input: Any?): Intent {
//            return CropImage.activity()
//                .setAspectRatio(16,18)
//                .getIntent(this@NewMomentActivity)
//
//        }
//
//        override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
//            return CropImage.getActivityResult(intent)?.uri
//        }
//    }

    private val openGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if(result.resultCode == Activity.RESULT_OK) {
            val data: Intent? = result.data
            val selectedImageUri: Uri? = data?.data
            if (selectedImageUri != null){
                imageUri = selectedImageUri
                uploadImage()
            }else{
                makeToast(this,"invalid image")
            }
        }
        else
            makeToast(this,"invalid image")
    }

    private val edit by lazy {
        intent.getStringExtra(EDIT_ID)?.let {
            PostEdit(it, intent.getStringExtra(CAPTION).orEmpty(), intent.getStringExtra(IMAGES).orEmpty())
        }
    }

    companion object {
        private const val EDIT_ID = "editPostId"
        private const val CAPTION = "originalCaption"
        private const val IMAGES = "originalImages"

        fun editIntent(context: Context, feed: String, post: MomentVO) =
            newIntent(context, feed)
                .putExtra(EDIT_ID, post.id)
                .putExtra(CAPTION, post.caption)
                .putExtra(IMAGES, post.imageUrl)

        private const val GRADE = "grade"
        fun newIntent(context: Context,grade : String): Intent {
            val intent = Intent(context, NewMomentActivity::class.java)
            intent.putExtra(GRADE,grade)
            return intent
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewMomentBinding.inflate(layoutInflater)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val safeArea = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(top = safeArea.top)
            insets
        }
        setContentView(binding.root)
        setUpPresenter()
        mGrade = intent.getStringExtra(GRADE).orEmpty()
        mPresenter.getMomentType(mGrade)
        edit?.let { original ->
            if (!SharedPreferencesHelper(this).getIsAdmin() || original.postId.isBlank()) {
                finish()
                return
            }
            binding.composerTitle.setText(R.string.edit_post_title)
            binding.btnCreateNewMoment.setText(R.string.edit_post_save)
            binding.composerNote.setText(R.string.edit_post_note)
            binding.etPostNewMoment.setText(original.originalCaption)
            mPresenter.initializePhotos(original.photos)
            mPresenter.saveState.observe(this, ::renderSaveState)
        }
        setUpListeners()
        setUpRecyclerView()
        mAdapter.setPhotos(mPresenter.uploadedPhotos)
        if (uploading) {
            binding.progressBar.visibility = View.VISIBLE
            binding.uploadStatus.setText(R.string.composer_uploading)
        } else if (mPresenter.uploadedPhotos.isNotEmpty()) {
            binding.uploadStatus.setText(R.string.composer_ready)
        }
        if (edit == null) mPresenter.onUIReady(this)
    }


    private fun setUpPresenter() {
        mPresenter = ViewModelProvider(this)[NewMomentPresenterImpl::class.java]
        mPresenter.initPresenter(this)
    }

    private val uploading get() = mPresenter.uploading

    private val saving get() = mPresenter.saveState.value == PostSaveState.SAVING

    private fun renderSaveState(state: PostSaveState) {
        binding.etPostNewMoment.isEnabled = !saving
        binding.progressBar.visibility = if (saving || uploading) View.VISIBLE else View.GONE
        updatePublishButton()
        when (state) {
            PostSaveState.SAVED -> {
                Toast.makeText(this, R.string.edit_post_success, Toast.LENGTH_SHORT).show()
                finish()
            }
            PostSaveState.FAILED -> binding.composerNote.setText(R.string.edit_post_failed)
            PostSaveState.CONFLICT -> binding.composerNote.setText(R.string.edit_post_changed)
            PostSaveState.SAVING -> binding.uploadStatus.text = ""
            else -> Unit
        }
    }

    private fun updatePublishButton() {
        val hasContent = !binding.etPostNewMoment.text.isNullOrBlank() || mPresenter.uploadedPhotos.isNotEmpty()
        binding.btnCreateNewMoment.apply {
            val changed = edit?.let {
                it.originalCaption != binding.etPostNewMoment.text.toString() || it.photos != mPresenter.uploadedPhotos
            } ?: true
            isEnabled = hasContent && changed && !uploading && !saving &&
                mPresenter.saveState.value != PostSaveState.CONFLICT
            alpha = if (isEnabled) 1f else 0.45f
        }
    }

    private fun setUpListeners() {
        binding.etPostNewMoment.doAfterTextChanged { updatePublishButton() }
        updatePublishButton()
        binding.btnBackNewMoment.setOnClickListener {
            mPresenter.onTapBackButton()
        }

        binding.btnCreateNewMoment.setOnClickListener {
            binding.btnCreateNewMoment.isEnabled = false
            val body = binding.etPostNewMoment.text.toString()
            val original = edit
            if (original == null) {
                mPresenter.onTapCreateButton(getMomentPost(), userName, body, grade = mGrade)
            } else if (SharedPreferencesHelper(this).getIsAdmin()) {
                mPresenter.saveEdit(original, body)
            } else {
                finish()
            }


        }
    }

    private fun getMomentPost(): MomentVO {
        val caption = binding.etPostNewMoment.text.toString()
        val createLike = "0"
        val commentCount = 0
        val likedList = emptyMap<String,String>()
        return MomentVO(
            System.currentTimeMillis().toString(),
            userId,
            userName,
            userProfileImage,
            caption,
            mPresenter.uploadedPhotos.joinToString(","),
            likedList,
            createLike,
            commentCount = commentCount
        )
    }

    private fun setUpRecyclerView() {
        mAdapter = NewMomentImageAdapter(mPresenter) { index ->
            if (!saving && !uploading) {
                mPresenter.removePhoto(index)
                mAdapter.setPhotos(mPresenter.uploadedPhotos)
                binding.uploadStatus.text = ""
                updatePublishButton()
            }
        }
        binding.rvBackground.adapter = mAdapter
        binding.rvBackground.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
    }

    override fun navigateToPreviousScreen() {
        finish()
    }

    private fun uploadImage(){
        val filePath = imageUri


        binding.progressBar.visibility = View.VISIBLE
        binding.uploadStatus.setText(R.string.composer_uploading)
        try {
            filePath.let { fileUrl ->
                if (Build.VERSION.SDK_INT >= 29) {
                    val source = ImageDecoder.createSource(this.contentResolver, fileUrl)
                    val bitmapImage = ImageDecoder.decodeBitmap(source)
                    mPresenter.createMomentImages(bitmapImage)
                } else {
                    val bitmapImage = MediaStore.Images.Media.getBitmap(
                        applicationContext.contentResolver, fileUrl
                    )
                    mPresenter.createMomentImages(bitmapImage)
                }
            }
            updatePublishButton()
            if (::dialog.isInitialized) dialog.dismiss()
        } catch (e: IOException) {
            imageReady(false)
        }
    }

    override fun showGallery() {
        if (uploading || saving) return

        dialog = BottomSheetDialog(this)

        val dialogBinding = BottoomSheetDialogChooseImageBinding.inflate(layoutInflater)

        dialog.setContentView(dialogBinding.root)
        dialog.setCancelable(true)

        dialogBinding.btnChooseFromGallery.setOnClickListener {
                if (ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.READ_MEDIA_IMAGES
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    // Permission already granted, open the gallery
                    chooseImageFromGallery()
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
                        getContent.launch("image/*")

                    }else{
                        getContent.launch("image/*")
                    }
                }
        }

        dialogBinding.btnCancelBottomSheetDialog.setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    override fun finishFragment(topic: String) {
        getAccessToken(this){token ->
            sendMessageToTopic(token,"bat365",userName,binding.etPostNewMoment.text.toString())
        }
        binding.progressBar.visibility = View.GONE
        Toast.makeText(this, "Successfully uploaded!", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun chooseImageFromGallery() {
        getContent.launch("image/*")
    }

    override fun showUserInformation(userList: List<UserVO>) {
        for (user in userList) {
            if (userId == user.userId) {
                userName = user.userName
                userProfileImage = user.imageUrl

                binding.tvUserNameNewMoment.text = user.userName

                Glide.with(this)
                    .load(user.imageUrl)
                    .into(binding.ivProfileImageNewMoment)
            }
        }
    }

    override fun imageReady(ready: Boolean) {

        binding.progressBar.visibility = View.GONE
        if (ready) {
            mAdapter.setPhotos(mPresenter.uploadedPhotos)
            binding.rvBackground.scrollToPosition(mPresenter.uploadedPhotos.lastIndex)
            binding.uploadStatus.setText(R.string.composer_ready)
        } else {
            binding.uploadStatus.text = ""
            Toast.makeText(this, R.string.composer_failed, Toast.LENGTH_SHORT).show()
        }
        updatePublishButton()
    }


    override fun showError(error: String) {
        Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
    }
}
