package com.padc.moments.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.padc.moments.R
import com.padc.moments.activities.NewMomentActivity
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.databinding.FragmentMomentBinding
import com.padc.moments.mvp.impls.MomentPresenterImpl
import com.padc.moments.mvp.interfaces.MomentPresenter
import com.padc.moments.mvp.views.MomentView
import com.padc.moments.views.viewpods.MomentViewPod
import com.padc.moments.activities.CommentActivity
import com.padc.moments.activities.FullSizeImageActivity
import com.padc.moments.data.vos.UserVO
import com.padc.moments.network.storage.CloudFireStoreFirebaseApi
import com.padc.moments.network.storage.CloudFireStoreFirebaseApiImpl
import com.padc.moments.utils.SharedPreferencesHelper
import java.util.*

class MomentFragment : Fragment(), MomentView {

    private lateinit var binding: FragmentMomentBinding
    private val mFireStore : CloudFireStoreFirebaseApi = CloudFireStoreFirebaseApiImpl
    // Presenter
    private lateinit var mPresenter: MomentPresenter
    private val mType = "all"
    private lateinit var mSharedPreferencesHelper: SharedPreferencesHelper
    private var isAdmin = false
    private lateinit var mViewpod: MomentViewPod
    private var mMomentList: ArrayList<MomentVO> = arrayListOf()
    private var mBookmarkedMoments: List<MomentVO> = listOf()
    private var mPhoneNo = "09446205030"
    private var mTelegram = "htetlin123"
    private var mViber = "959446205030"
    private val resetDelay = 1000L // 1 second
    private var lastTapTime = 0L
    private var tapCount = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentMomentBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        mSharedPreferencesHelper = SharedPreferencesHelper(requireContext())
        isAdmin = mSharedPreferencesHelper.getIsAdmin()
        childFragmentManager.setFragmentResultListener(PostReportSheet.EDIT_REQUEST, viewLifecycleOwner) { _, data ->
            val id = data.getString(PostReportSheet.POST_ID)
            val post = mMomentList.firstOrNull { it.id == id }
            if (mSharedPreferencesHelper.getIsAdmin() && post != null) {
                startActivity(NewMomentActivity.editIntent(requireContext(), mType, post))
            }
        }
        childFragmentManager.setFragmentResultListener(PostReportSheet.DELETE_REQUEST, viewLifecycleOwner) { _, data ->
            val id = data.getString(PostReportSheet.POST_ID)
            if (isAdmin && !id.isNullOrBlank()) mPresenter.deleteMoment(id, mType)
        }
        setUpPresenter()
        setUpViewPods()
        setUpListeners()

        setUpContactHeader()
        mPresenter.getMomentType("all")
        mPresenter.onUIReady(this)
        mPresenter.getMomentsFromUserBookmarked(mPresenter.getUserId())

        if (isAdmin){
            binding.btnAddMoment.visibility = View.VISIBLE
        }

        mFireStore.fetchShowTelegram(
            onSuccess = { info ->
                if (this.view === view) {
                    if (info.message.isNotBlank()) binding.appTitle.text = info.message
                    mTelegram = info.telegram
                    mViber = info.viberNumber
                    if (info.bannerImage.isNotBlank()) {
                        binding.bannerContainer.visibility = View.VISIBLE
                        Glide.with(this)
                            .load(info.bannerImage)
                            .into(binding.ivBanner)
                    }
                }
            },
            onFailure = {
                if (this.view === view) {
                    Toast.makeText(requireContext(), "Failed to fetch contacts", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }


    private fun setUpPresenter() {
        mPresenter = ViewModelProvider(this)[MomentPresenterImpl::class.java]
        mPresenter.initPresenter(this)
    }

    private fun setUpViewPods() {
        mViewpod = binding.vpMoment.root
        mViewpod.setDelegate(mPresenter)
    }

    private fun setUpContactHeader(){
        binding.appTitle.setOnClickListener {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastTapTime > resetDelay) {
                tapCount = 1 // Reset counter
            } else {
                tapCount++
            }
            lastTapTime = currentTime

            if (tapCount == 5) {
                showPasswordDialog()
                tapCount = 0
            }
        }

        binding.contactContainer.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                HomeContactCard(onTelegram = ::openTelegram, onViber = ::openViber)
            }
        }
    }

    private fun openTelegram() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/$mTelegram"))
            .setPackage("org.telegram.messenger")
        openContact(intent, "Telegram")
    }

    private fun openViber() {
        val uri = Uri.parse("viber://contact").buildUpon().appendQueryParameter("number", mViber).build()
        openContact(Intent(Intent.ACTION_VIEW, uri), "Viber")
    }

    private fun openContact(intent: Intent, app: String) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), "$app app not found", Toast.LENGTH_SHORT).show()
        }
    }


    private fun setUpListeners() {
        binding.btnAddMoment.setOnClickListener {
            mPresenter.onTapAddMomentButton()
        }
    }

    override fun navigateToNewMomentScreen() {
        startActivity(NewMomentActivity.newIntent(requireActivity(),"all"))
    }

    override fun showMoments(momentList: List<MomentVO>) {
        if (view == null) return
        val viewer = mPresenter.getUserId()
        val saved = mMomentList.filter { it.isBookmarked }.mapTo(mutableSetOf()) { it.id }
        mBookmarkedMoments.mapTo(saved) { it.id }
        mMomentList = momentList.mapTo(ArrayList()) { post ->
            post.copy(
                isLiked = viewer in post.likedList.orEmpty(),
                isBookmarked = post.isBookmarked || post.id in saved
            )
        }
        mViewpod.setNewData(mMomentList, "moment")
    }

    private fun showPasswordDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Enter Admin Password")

        val input = EditText(requireContext())
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        builder.setView(input)

        builder.setPositiveButton("OK") { dialog, _ ->
            val enteredPassword = input.text.toString()
            if (enteredPassword == "365Mandalay#11") {
                // Save to SharedPreferences
                mSharedPreferencesHelper.saveAdmin()

                Toast.makeText(requireContext(), "Access granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Incorrect password", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }

        builder.setNegativeButton("Cancel") { dialog, _ ->
            dialog.cancel()
        }

        builder.show()
    }

    override fun navigateToImageDetails(image: String) {
        startActivity(FullSizeImageActivity.newIntent(requireContext(),image))
    }

    override fun getUserData(user: UserVO) {
        if (isAdmin){
            binding.btnAddMoment.visibility = View.VISIBLE
        }
    }

    override fun navigateToCommentScreen(momentId: String) {
        startActivity(CommentActivity.newIntent(requireActivity(),momentId,mType,))
    }

    override fun getMomentIsLiked(id: String, likes: Map<String, String>, isLike: Boolean) {
        if (isLike) mPresenter.addLikedToMoment(id, likes, mType)
        else mPresenter.deleteLikedToMoment(id, likes, mType)
    }

    override fun getMomentIsBookmarked(id: String, isBookmarked: Boolean) {
        for (moment in mMomentList) {
            if (id == moment.id) {
                if (isBookmarked) {
                    moment.isBookmarked = true
                    mPresenter.addMomentToUserBookmarked(mPresenter.getUserId(), moment)
                    break
                } else {
                    moment.isBookmarked = false
                    mPresenter.deleteMomentFromUserBookmarked(mPresenter.getUserId(), id)
                    break
                }
            }
        }
        mViewpod.setNewData(mMomentList, "moment")
    }

    //bookmark checked to true
    override fun showMomentsFromBookmarked(momentList: List<MomentVO>) {
        mBookmarkedMoments = momentList

        for (bookmarkedMoment in mBookmarkedMoments) {
            for (moment in mMomentList) {
                if (bookmarkedMoment.id == moment.id) {
                    moment.isBookmarked = true
                    break
                }
            }
        }
        mViewpod.setNewData(mMomentList, "moment")
    }

    override fun showOptionDialogBox(momentId: String, momentOwnerUserId: String) {
        PostReportSheet.open(childFragmentManager, momentId, mType, isAdmin)
    }

    override fun showDeleteSuccessfulMessage(successfulMessage: String) {
        Toast.makeText(requireActivity(), successfulMessage, Toast.LENGTH_SHORT).show()
    }

    override fun showError(error: String) {
        context?.let { Toast.makeText(it, error, Toast.LENGTH_SHORT).show() }
    }

}