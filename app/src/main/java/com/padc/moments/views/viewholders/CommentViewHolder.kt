package com.padc.moments.views.viewholders

import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.padc.moments.data.vos.CommentVO
import com.padc.moments.databinding.ViewHolderCommentListBinding
import com.padc.moments.utils.getTimeAgo

class CommentViewHolder(
    private val binding : ViewHolderCommentListBinding
) : RecyclerView.ViewHolder(binding.root) {

    fun bindData(comment: CommentVO, onDelete: ((CommentVO) -> Unit)?) {
        binding.deleteComment.isVisible = onDelete != null && comment.documentId.isNotBlank()
        binding.deleteComment.setOnClickListener { onDelete?.invoke(comment) }
        binding.tvUserName.text = comment.userName
        binding.tvUserComment.text = comment.comment
        val avatar = CommentAvatar.forId(comment.documentId)
        binding.commentAvatar.text = avatar.face
        binding.mtcImage.setCardBackgroundColor(avatar.background)
        binding.tvTimeStamp.text = getTimeAgo(comment.timestamp)
    }

}