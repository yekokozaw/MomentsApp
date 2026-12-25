package com.padc.moments.activities

import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.padc.moments.R
import com.padc.moments.adapters.CommentAdapter
import com.padc.moments.data.models.MomentModel
import com.padc.moments.data.models.MomentModelImpl
import com.padc.moments.data.vos.CommentVO
import com.padc.moments.utils.SharedPreferencesHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.padc.moments.databinding.ActivityCommentBinding

class CommentActivity : AppCompatActivity() {

    private lateinit var mBinding : ActivityCommentBinding
    private lateinit var mCommentAdapter : CommentAdapter
    private val mMomentModel : MomentModel = MomentModelImpl
    private val preferences by lazy { SharedPreferencesHelper(this) }
    private var mMomentId : String = ""
    private var momentType : String = ""

    companion object{
        private const val TYPE = "type"
        private const val EXTRA_MOMENT_ID = "EXTRA_IMAGE_ID"
        fun newIntent(context: Context, momentId: String,type : String) : Intent {
            val intent =  Intent(context,CommentActivity::class.java)
            intent.putExtra(TYPE,type)
            intent.putExtra(EXTRA_MOMENT_ID,momentId)
            return intent
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mBinding = ActivityCommentBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        momentType = intent.getStringExtra(TYPE).toString()
        mMomentId = intent.getStringExtra(EXTRA_MOMENT_ID).toString()
        setUpRecyclerView()

        setUpNetworkCall()
        setUpListeners()
    }

    private fun setUpRecyclerView(){
        mCommentAdapter = CommentAdapter(if (preferences.getIsAdmin()) ::confirmDelete else null)
        mBinding.rvComments.adapter = mCommentAdapter
        mBinding.rvComments.layoutManager = LinearLayoutManager(this,LinearLayoutManager.VERTICAL,false)
    }

    private fun setUpNetworkCall() {
        mMomentModel.getCommentFromMoment(
            mMomentId,
            momentType,
            onSuccess = {
                mCommentAdapter.setNewData(it)
            },
            onFailure = { Toast.makeText(this,it,Toast.LENGTH_SHORT).show() }
        )

    }

    private fun confirmDelete(comment: CommentVO) {
        if (!preferences.getIsAdmin() || comment.documentId.isBlank()) return
        val preview = if (comment.comment.length > 240) comment.comment.take(240) + "\u2026" else comment.comment
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_comment_title)
            .setMessage(getString(R.string.delete_comment_prompt, preview))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.delete_comment) { _, _ ->
                if (!preferences.getIsAdmin()) return@setPositiveButton
                mMomentModel.deleteComment(
                    mMomentId, momentType, comment.documentId,
                    onSuccess = {
                        Toast.makeText(applicationContext, R.string.comment_deleted, Toast.LENGTH_SHORT).show()
                    },
                    onFailure = {
                        if (!isFinishing && !isDestroyed) errorSnackBar(getString(R.string.comment_delete_failed))
                    }
                )
            }
            .show()
    }


    private fun setUpListeners() {
        mBinding.btnSendComment.setOnClickListener {
            val input = mBinding.etComment
            val draft = input.text.toString()
            val text = draft.trim()
            if (text.isEmpty()) {
                input.error = getString(R.string.comment_required)
                input.requestFocus()
                return@setOnClickListener
            }

            input.error = null
            setSending(true)
            mMomentModel.addCommentToMoment(
                mMomentId,
                CommentVO(
                    userName = "Anonymous",
                    timestamp = System.currentTimeMillis(),
                    comment = text
                ),
                momentType = momentType,
                onSuccess = {
                    setSending(false)
                    if (input.text.toString() == draft) input.text.clear()
                    if (mCommentAdapter.itemCount > 0) {
                        mBinding.rvComments.scrollToPosition(mCommentAdapter.itemCount - 1)
                    }
                },
                onFailure = {
                    setSending(false)
                    errorSnackBar(it)
                }
            )
        }
    }

    private fun setSending(sending: Boolean) {
        mBinding.btnSendComment.isEnabled = !sending
        mBinding.btnSendComment.alpha = if (sending) 0.5f else 1f
    }

    private fun errorSnackBar(message: String){
        val snackBar = Snackbar.make(window.decorView,message, Snackbar.LENGTH_LONG)
        snackBar.setBackgroundTint(ContextCompat.getColor(this,R.color.black))
        snackBar.setTextColor(ContextCompat.getColor(this,R.color.colorRed))
        snackBar.show()
    }
}