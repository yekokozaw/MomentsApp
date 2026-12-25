package com.padc.moments.adapters

import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.delegates.MomentItemActionDelegate
import com.padc.moments.views.viewholders.MomentViewHolder

class MomentAdapter(private val delegate: MomentItemActionDelegate) :
    ListAdapter<MomentVO, MomentViewHolder>(PostDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MomentViewHolder {
        val view = ComposeView(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        return MomentViewHolder(view, delegate)
    }

    override fun onBindViewHolder(holder: MomentViewHolder, position: Int) {
        holder.bindData(getItem(position))
    }

    override fun onBindViewHolder(holder: MomentViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads.all { it === ActionsChanged }) {
            holder.bindActions(getItem(position))
        } else {
            onBindViewHolder(holder, position)
        }
    }

    fun setNewData(momentList: List<MomentVO>, tabName: String) {
        // Snapshot the mutable presenter data before passing it to the background differ.
        submitList(momentList.map { post ->
            post.copy(likedList = post.likedList?.toMap(),
                isBookmarked = tabName == "profile" || post.isBookmarked)
        }.sortedByDescending { it.id })
    }

    private object ActionsChanged

    private object PostDiff : DiffUtil.ItemCallback<MomentVO>() {
        override fun areItemsTheSame(oldItem: MomentVO, newItem: MomentVO) = oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: MomentVO, newItem: MomentVO) = oldItem == newItem

        override fun getChangePayload(oldItem: MomentVO, newItem: MomentVO): Any? {
            // A non-null payload keeps RecyclerView from cross-fading the whole card.
            val sameBody = oldItem.userId == newItem.userId && oldItem.userName == newItem.userName &&
                oldItem.userProfileImage == newItem.userProfileImage && oldItem.caption == newItem.caption &&
                oldItem.imageUrl == newItem.imageUrl
            return if (sameBody) ActionsChanged else null
        }
    }
}
