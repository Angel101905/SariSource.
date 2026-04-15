package com.example.sarisource.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.sarisource.R

class ProductImagePagerAdapter(
    private var urls: List<String>,
) : RecyclerView.Adapter<ProductImagePagerAdapter.VH>() {

    fun submit(newUrls: List<String>) {
        urls = newUrls
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_product_image_page, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val url = urls[position]
        Glide.with(holder.imageView)
            .load(url)
            .placeholder(R.drawable.ic_image_placeholder_24)
            .error(R.drawable.ic_image_placeholder_24)
            .centerCrop()
            .into(holder.imageView)
    }

    override fun getItemCount(): Int = urls.size

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.ivProductPage)
    }
}
