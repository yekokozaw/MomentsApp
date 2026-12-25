package com.padc.moments.adapters

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.padc.moments.R
import com.padc.moments.delegates.NewMomentImageDelegate
import com.padc.moments.views.viewholders.NewMomentBackgroundViewHolder

class NewMomentImageAdapter(private val delegate: NewMomentImageDelegate, private val remove: (Int) -> Unit) : RecyclerView.Adapter<NewMomentBackgroundViewHolder>() {

     private var imageList = mutableListOf(R.drawable.baseline_add_accent_24dp.toString())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NewMomentBackgroundViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.view_holder_new_moment_background_list,parent,false)
        return NewMomentBackgroundViewHolder(view, delegate, remove)
    }

    override fun onBindViewHolder(holder: NewMomentBackgroundViewHolder, position: Int) {
        if(position == imageList.lastIndex) {
            holder.bindData(imageList[position],-1)
        }else {
            holder.bindData(imageList[position],position)
        }
    }

    override fun getItemCount(): Int {
        return imageList.size
    }

    @SuppressLint("NotifyDataSetChanged")
    fun setPhotos(urls: List<String>) {
        imageList = urls.toMutableList().apply { add(R.drawable.baseline_add_accent_24dp.toString()) }
        notifyDataSetChanged()
    }
}
