package com.example.farmer.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.farmer.R
import com.example.farmer.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private lateinit var binding: FragmentHomeBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_home, container, false)
        binding.onClickListener = onSingleClickListener
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Any additional setup can be done here
    }

    private val onSingleClickListener = View.OnClickListener { v ->
        when (v?.id) {
            R.id.btnViewSites -> {
                // Navigate to SiteFragment
                findNavController().navigate(R.id.action_home_to_site)
            }
            R.id.btnAddSite -> {
                // Handle Add Site button click
                findNavController().navigate((R.id.action_home_to_site_details))
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }
}
