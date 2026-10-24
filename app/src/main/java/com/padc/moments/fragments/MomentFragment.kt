package com.padc.moments.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.padc.moments.R
import com.padc.moments.activities.NewMomentActivity
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.databinding.BottomSheetDialogMomentOptionBinding
import com.padc.moments.databinding.FragmentMomentBinding
import com.padc.moments.mvp.impls.MomentPresenterImpl
import com.padc.moments.mvp.interfaces.MomentPresenter
import com.padc.moments.mvp.views.MomentView
import com.padc.moments.views.viewpods.MomentViewPod
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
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
        setUpPresenter()
        setUpViewPods()
        setUpListeners()

        onTapCallBoxes()
        mPresenter.getMomentType("all")
        mPresenter.onUIReady(this)
        mPresenter.getMomentsFromUserBookmarked(mPresenter.getUserId())

        if (isAdmin){
            binding.btnAddMoment.visibility = View.VISIBLE
        }

        mFireStore.fetchShowTelegram(
            onSuccess = { info ->
                if(info.message.isNotEmpty()){
                    binding.contactContainer.visibility = View.VISIBLE
                    binding.appTitle.text = info.message

                }
                mPhoneNo = info.phoneNumber
                mTelegram = info.telegram
                mViber = info.viberNumber
                if (info.bannerImage.isNotEmpty()) {
                    Glide.with(requireContext())
                        .load(info.bannerImage)
                        .into(binding.ivBanner)
                }
                if (info.showTelegram){
                    binding.telegramBox.visibility = View.VISIBLE
                    binding.viberBox.visibility = View.VISIBLE
                }
            },
            onFailure = {
                Toast.makeText(requireContext(), "failed to fetch contacts", Toast.LENGTH_SHORT).show()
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

    private fun onTapCallBoxes(){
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

//        binding.callBox.setOnClickListener {
//            val phoneIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$$mPhoneNo"))
//            startActivity(phoneIntent)
//        }

        binding.telegramBox.setOnClickListener {
            // Replace with your Telegram username
            val teleIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/$mTelegram"))
            teleIntent.setPackage("org.telegram.messenger")
            try {
                startActivity(teleIntent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(requireContext(), "Telegram app not found", Toast.LENGTH_SHORT).show()
            }
        }

        binding.viberBox.setOnClickListener {
            val viberUri = Uri.parse("viber://contact?number=$mViber")
            val viberIntent = Intent(Intent.ACTION_VIEW, viberUri)
            try {
                startActivity(viberIntent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(requireContext(), "Viber app not found", Toast.LENGTH_SHORT).show()
            }
        }

//        binding.messageBox.setOnClickListener {
//            val messageIntent = Intent(Intent.ACTION_VIEW, Uri.parse("sms:$mPhoneNo"))
//            messageIntent.putExtra("sms_body", "Hello")
//            startActivity(messageIntent)
//        }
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
        mMomentList = momentList as ArrayList<MomentVO>
        for (moment in momentList){
            val likedList = moment.likedList
            if (likedList != null) {
                if (likedList.containsKey(mPresenter.getUserId()))
                    moment.isLiked = true
            }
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

    override fun getMomentIsLiked(id : String, likes : Map<String,String>, isLike : Boolean) {
        for (moment in mMomentList) {
            if (id == moment.id) {
                if (isLike) {
                    moment.isLiked = true
                    mPresenter.addLikedToMoment(id,likes,mType)
                    break
                } else {
                    moment.isLiked = false
                    mPresenter.deleteLikedToMoment(id,likes,mType)
                    break
                }
            }
        }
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
        val dialogBinding = BottomSheetDialogMomentOptionBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(requireContext())
        dialog.setContentView(dialogBinding.root)
        dialog.setCancelable(true)

        // Show report button (for simulation report to admin)
        dialogBinding.btnDeleteMoment.visibility = View.VISIBLE
        dialogBinding.btnDeleteMoment.setOnClickListener {
            val dialogReportBox =
                MaterialAlertDialogBuilder(requireActivity(), R.style.RoundedAlertDialog)
                    .setTitle("Report Moment")
                    .setMessage("Do you want to report this moment to admin?")
                    .setCancelable(false)
                    .setPositiveButton("Report") { reportDialog, _ ->
                        // --- Simulation process ---
                        Log.i("ReportMoment", "MomentId: $momentId, OwnerId: $momentOwnerUserId")
                        Toast.makeText(requireContext(), "Report submitted to admin!", Toast.LENGTH_SHORT).show()
                        if(isAdmin){
                            mPresenter.deleteMoment(momentId,"all")
                        }
                        // Example: call presenter (if needed)
                        // mPresenter.reportMoment(momentId, momentOwnerUserId, "spam")

                        reportDialog?.dismiss()
                        dialog.dismiss()
                    }
                    .setNegativeButton("Cancel") { reportDialog, _ ->
                        reportDialog?.dismiss()
                    }
                    .create()
            dialogReportBox.show()
        }

        dialog.show()
    }


    override fun showDeleteSuccessfulMessage(successfulMessage: String) {
        Toast.makeText(requireActivity(), successfulMessage, Toast.LENGTH_SHORT).show()
    }

    override fun showError(error: String) {
        Toast.makeText(requireActivity(), error, Toast.LENGTH_SHORT).show()
    }

}