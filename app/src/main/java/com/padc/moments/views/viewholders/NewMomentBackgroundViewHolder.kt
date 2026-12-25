package com.padc.moments.views.viewholders

import android.view.View
import android.widget.ImageView
import com.padc.moments.R
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.padc.moments.databinding.ViewHolderNewMomentBackgroundListBinding
import com.padc.moments.delegates.NewMomentImageDelegate

class NewMomentBackgroundViewHolder(itemView: View,private val delegate: NewMomentImageDelegate, private val remove: (Int) -> Unit) : RecyclerView.ViewHolder(itemView) {

    private var binding:ViewHolderNewMomentBackgroundListBinding

    init {
        binding = ViewHolderNewMomentBackgroundListBinding.bind(itemView)
    }

    fun bindData(imageUrl: String, position: Int) {

        val imageView = binding.ivImageNewMoment
        val add = position == -1
        binding.removePhoto.visibility = if (add) View.GONE else View.VISIBLE
        binding.removePhoto.setOnClickListener {
            val index = adapterPosition
            if (index != RecyclerView.NO_POSITION) remove(index)
        }
        itemView.isClickable = add
        imageView.contentDescription = if (add) itemView.context.getString(R.string.composer_add) else null
        if (add) {
            itemView.setOnClickListener { delegate.onTapAddImageButton() }
            Glide.with(imageView).clear(imageView)
            imageView.scaleType = ImageView.ScaleType.CENTER
            imageView.setImageResource(imageUrl.toInt())
            imageView.setColorFilter(itemView.context.getColor(R.color.community_ink))
        } else {
            itemView.setOnClickListener(null)
            imageView.clearColorFilter()
            imageView.scaleType = ImageView.ScaleType.CENTER_CROP
            Glide.with(itemView.context)
                .load(imageUrl)
                .into(binding.ivImageNewMoment)
        }
    }

}