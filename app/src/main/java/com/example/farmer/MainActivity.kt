package com.example.farmer

import android.Manifest
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.navigation.NavigationView
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import androidx.drawerlayout.widget.DrawerLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.farmer.databinding.ActivityMainBinding
import com.example.farmer.livekit.LiveKitManager
import com.example.farmer.session.SessionManager
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding

    private lateinit var globalLiveKitManager: LiveKitManager
    private lateinit var voiceAssistantFab: FloatingActionButton

    val isEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)


        setSupportActionBar(binding.appBarMain.toolbar)

        val drawerLayout: DrawerLayout = binding.drawerLayout
        val navView: NavigationView = binding.navView
        val navController = findNavController(R.id.my_nav_host_fragment)
        // Passing each menu ID as a set of Ids because each
        // menu should be considered as top level destinations.
        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.nav_home
            ), drawerLayout
        )

        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)

        setupGlobalLiveKit()

    }

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {

            // If FAB was clicked, connect to LiveKit with farmer ID
            if (::globalLiveKitManager.isInitialized && !globalLiveKitManager.isConnected()) {
                val sessionManager = SessionManager(this)
                val farmerId = sessionManager.getUserId()
                globalLiveKitManager.connect(farmerId)
            }
        } else {
            Toast.makeText(this, "Microphone permission required for voice input", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupGlobalLiveKit() {
        // Initialize global LiveKit manager
        globalLiveKitManager = LiveKitManager(this)

        // Setup LiveKit callbacks
        globalLiveKitManager.setOnConnectionStateChanged { isConnected ->
            updateFabState(isConnected)
            if (isConnected) {
                Toast.makeText(this, "Voice assistant connected", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Voice assistant disconnected", Toast.LENGTH_SHORT).show()
            }
        }

        globalLiveKitManager.setOnError { error ->
            Log.e("MainActivity", "LiveKit error: $error")
            Toast.makeText(this, "Voice assistant error: $error", Toast.LENGTH_SHORT).show()
            updateFabState(false)
        }


        // Initialize FAB
        voiceAssistantFab = findViewById(R.id.voiceAssistantFab)
        voiceAssistantFab.setOnClickListener {
            handleFabClick()
        }

        Log.d("MainActivity", "Global LiveKit setup complete")
    }

    private fun updateFabState(isConnected: Boolean) {
        if (::voiceAssistantFab.isInitialized) {
            voiceAssistantFab.setImageResource(
                if (isConnected) R.drawable.ic_mic_on else R.drawable.ic_mic_off
            )
        }
    }

    private fun handleFabClick() {
        if (!::globalLiveKitManager.isInitialized) {
            Toast.makeText(this, "Voice assistant not initialized", Toast.LENGTH_SHORT).show()
            return
        }

        if (globalLiveKitManager.isConnected()) {
            // Disconnect from LiveKit
            globalLiveKitManager.disconnect()
        } else {
            // Check audio permission first
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } else {
                // Get farmer ID from session
                val sessionManager = SessionManager(this)
                val farmerId = sessionManager.getUserId()

                // Connect to LiveKit with farmer ID
                globalLiveKitManager.connect(farmerId)

                Log.d("MainActivity", "Connecting to LiveKit with farmer ID: ${farmerId ?: "none"}")
            }
        }
    }

    fun getLiveKitManager(): LiveKitManager? {
        return if (::globalLiveKitManager.isInitialized) {
            globalLiveKitManager
        } else {
            null
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.my_nav_host_fragment)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
