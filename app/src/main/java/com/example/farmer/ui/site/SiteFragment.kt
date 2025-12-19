package com.example.farmer.ui.site

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.farmer.R
import com.example.farmer.databinding.FragmentSiteBinding
import com.example.farmer.model.SiteDetailsModel

class SiteFragment : Fragment() {

    private lateinit var binding: FragmentSiteBinding
    private lateinit var siteFragmentAdapter: SiteFragmentAdapter
    private var siteDetailsList = ArrayList<SiteDetailsModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_site, container, false)
        binding.title = "Sites"
        binding.onClickListener = onSingleClickListener
        
        // Create dummy data
        createDummyData()
        
        // Setup RecyclerView
        setupRecyclerView()
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Setup toolbar navigation
    }

    private fun createDummyData() {
        siteDetailsList = arrayListOf(
            SiteDetailsModel(
                id = "1",
                siteName = "Green Valley Farm",
                area = "5 Acres",
                isDigitized = false
            ),
            SiteDetailsModel(
                id = "2",
                siteName = "Sunset Fields",
                area = "3.5 Acres",
                isDigitized = false
            )
        )
        
        binding.isDataAvailable = siteDetailsList.isNotEmpty()
    }

    private fun setupRecyclerView() {
        siteFragmentAdapter = SiteFragmentAdapter(siteDetailsList, this)
        binding.rvSiteDetails.adapter = siteFragmentAdapter
    }

    private val onSingleClickListener = View.OnClickListener { v ->
        when (v?.id) {
            R.id.fabAddSite -> {
                // Navigate to SiteDetailsFragment for adding new site
                findNavController().navigate(R.id.action_site_to_site_details)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }
}
