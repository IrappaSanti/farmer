package com.example.farmer.ui.site

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import com.example.farmer.R
import com.example.farmer.databinding.ListItemSiteBinding
import com.example.farmer.model.SiteDetailsModel

class SiteFragmentAdapter(
    private var list: ArrayList<SiteDetailsModel>,
    private var fragment: Fragment? = null
) : RecyclerView.Adapter<SiteFragmentAdapter.ViewHolder>() {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {
        val binding = ListItemSiteBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        binding.onClickListener = onSingleClickListener
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size

    private val onSingleClickListener = View.OnClickListener { v ->
        when (v?.id) {
            R.id.edit -> {
                // Navigate to CropFragment
            }
        }
    }

    inner class ViewHolder(private val binding: ListItemSiteBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(site: SiteDetailsModel) {
            binding.obj = site
            binding.onClickListener = onSingleClickListener
            
            // Set digitization status dot color
            val dotDrawable = if (site.isDigitized) {
                R.drawable.small_circle_green
            } else {
                R.drawable.small_circle_red
            }

        }
    }
}



