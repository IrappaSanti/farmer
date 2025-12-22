package com.example.farmer.ui.home

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.farmer.MainActivity
import com.example.farmer.R
import com.example.farmer.databinding.FragmentHomeBinding
import com.example.farmer.livekit.LiveKitManager
import com.example.farmer.session.SessionManager

class HomeFragment : Fragment() {

    private var liveKitManager: LiveKitManager? = null
    private lateinit var binding: FragmentHomeBinding
    private val handler = Handler(Looper.getMainLooper())
    private var connectionCheckRunnable: Runnable? = null
    private var hasSentInitialData = false
    private var connectionStateListener: ((Boolean) -> Unit)? = null

    private val liveKitFormDataListener: (LiveKitManager.FormData) -> Unit = { formData ->

    }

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
        Log.d("HomeFragment", "onViewCreated called")
        
        // Setup LiveKit integration
        setupLiveKitIntegration()
    }
    
    /**
     * Setup LiveKit integration - gets manager and sets up listeners
     * Based on reference pattern from MainFragment
     */
    private fun setupLiveKitIntegration() {
        val mainActivity = activity as? MainActivity
        val manager = mainActivity?.getLiveKitManager()

        if (manager == null) {
            Log.w("HomeFragment", "LiveKit manager not yet available; will retry later")
            return
        }

        // Avoid duplicate setup if manager is already the same
        if (liveKitManager === manager) {
            Log.d("HomeFragment", "LiveKit manager already set up")
            return
        }

        // Clean up previous manager if different
        teardownLiveKitIntegration()

        // Set new manager
        liveKitManager = manager

        liveKitManager?.removeFormDataListener(liveKitFormDataListener)
        liveKitManager = manager
        liveKitManager?.addFormDataListener(liveKitFormDataListener)
        
        // Setup connection state listener to send data when connected
        connectionStateListener = { isConnected ->
            if (isConnected && isResumed) {
                Log.d("HomeFragment", "LiveKit connected, sending initial data...")
                sendInitialDataToLiveKit()
            }
        }
        
        // Note: We can't set this listener because MainActivity already has one
        // Instead, we'll check connection state in onResume and periodically
        Log.d("HomeFragment", "✅ LiveKit integration setup complete")
        
        // Check if already connected
        if (manager.isConnected() && isResumed) {
            sendInitialDataToLiveKit()
        }
    }

    /**
     * Teardown LiveKit integration - cleanup listeners
     * Based on reference pattern from MainFragment
     */
    private fun teardownLiveKitIntegration() {
        // Cancel any pending connection checks
        cancelConnectionCheck()
        
        // Clear connection state listener
        connectionStateListener = null
        
        // Clear manager reference
        liveKitManager = null
        
        Log.d("HomeFragment", "LiveKit integration torn down")
    }

    private fun sendInitialDataToLiveKit() {
        // Prevent sending multiple times
        if (hasSentInitialData) {
            Log.d("HomeFragment", "Initial data already sent, skipping...")
            return
        }
        
        val manager = liveKitManager ?: run {
            Log.e("HomeFragment", "❌ Cannot send data: LiveKitManager is null")
            return
        }

        if (!manager.isConnected()) {
            Log.w("HomeFragment", "❌ Cannot send data: LiveKit is not connected")
            return
        }

        try {
            Log.d("HomeFragment", "Preparing to send data to LiveKit...")
            
            // Get farmer information
            val sessionManager = SessionManager(requireContext())
//            val farmerName = sessionManager.getFarmerName() ?: "Guest"
            val farmerName = "Bhaveesh"
//            val farmerId = sessionManager.getUserId()
            val farmerId = "12345"

            // Determine current screen name
            val currentScreen = getCurrentScreenName()

            // Prepare data map
            val dataMap = mapOf(
                "type" to "app_site_list",
                "screen_name" to currentScreen,
                "farmer_name" to farmerName,
                "farmer_id" to (farmerId ?: ""),
                "sites" to listOf(
                    mapOf(
                        "siteName" to "Radhika Ashish Tote",
                        "wkt" to "POLYGON ((77.43286237120628 21.325576951879647,77.43304274976254 21.326112578721293,77.43401270359755 21.32579307676471,77.4340945109725 21.325079113867005,77.43286237120628 21.325576951879647))",
                        "id" to 116687
                    ),
                    mapOf(
                        "siteName" to "Ganeshrao Namdevrao Naware",
                        "wkt" to "POLYGON ((77.42314003407955 21.263240387495312,77.42186933755875 21.263260384415492,77.42175735533237 21.264091816458635,77.42314741015434 21.26419742455196,77.42314003407955 21.263240387495312))",
                        "id" to 116694
                    )
                ),
                "event" to "app_opened",
                "timestamp" to System.currentTimeMillis()
            )

            Log.d("HomeFragment", "Sending data to LiveKit: $dataMap")

//            val sites = listOf(
//                mapOf(
//                    "siteName" to "Radhika Ashish Tote",
//                    "wkt" to "POLYGON ((77.43286237120628 21.325576951879647,77.43304274976254 21.326112578721293,77.43401270359755 21.32579307676471,77.4340945109725 21.325079113867005,77.43286237120628 21.325576951879647))",
//                    "id" to 116687
//                ),
//                mapOf(
//                    "siteName" to "Ganeshrao Namdevrao Naware",
//                    "wkt" to "POLYGON ((77.42314003407955 21.263240387495312,77.42186933755875 21.263260384415492,77.42175735533237 21.264091816458635,77.42314741015434 21.26419742455196,77.42314003407955 21.263240387495312))",
//                    "id" to 116694
//                )
//            )

            // Send to LiveKit
            manager.sendDataMessage(dataMap)

            
            // Mark as sent
            hasSentInitialData = true

            Log.d("HomeFragment", "✅ Successfully sent data to LiveKit: screen=$currentScreen, farmer=$farmerName")
        } catch (e: Exception) {
            Log.e("HomeFragment", "❌ Error sending data to LiveKit: ${e.message}", e)
            e.printStackTrace()
        }
    }

    private fun getCurrentScreenName(): String {
        return "Dashboard"  // HomeFragment knows it's the Dashboard screen
    }
    
    override fun onResume() {
        super.onResume()
        Log.d("HomeFragment", "onResume called")
        
        // Setup LiveKit integration (will retry if manager wasn't available before)
        setupLiveKitIntegration()
        
        // Check connection state and send data if connected
        checkAndSendData()
    }
    
    private fun checkAndSendData() {
        val manager = liveKitManager
        if (manager == null) {
            Log.w("HomeFragment", "⚠️ Cannot send data: LiveKitManager is null")
            // Try again after a short delay
            scheduleConnectionCheck()
            return
        }
        
        val isConnected = manager.isConnected()
        Log.d("HomeFragment", "LiveKit connection state: $isConnected")
        
        if (isConnected) {
            Log.d("HomeFragment", "LiveKit is connected, sending screen data...")
            sendInitialDataToLiveKit()
            // Cancel any pending checks since we're connected
            cancelConnectionCheck()
        } else {
            Log.d("HomeFragment", "LiveKit is not connected yet, will check again...")
            // Schedule a check after a delay
            scheduleConnectionCheck()
        }
    }
    
    private fun scheduleConnectionCheck() {
        // Cancel any existing check
        cancelConnectionCheck()
        
        // Schedule a new check after 1 second
        connectionCheckRunnable = Runnable {
            if (isResumed) {
                Log.d("HomeFragment", "Re-checking LiveKit connection state...")
                checkAndSendData()
            }
        }
        handler.postDelayed(connectionCheckRunnable!!, 1000)
    }
    
    private fun cancelConnectionCheck() {
        connectionCheckRunnable?.let {
            handler.removeCallbacks(it)
            connectionCheckRunnable = null
        }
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

    override fun onPause() {
        super.onPause()
        // Cancel any pending connection checks when fragment is paused
        cancelConnectionCheck()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        // Teardown LiveKit integration
        teardownLiveKitIntegration()
        // Reset flag for next time fragment is created
        hasSentInitialData = false
    }
}
