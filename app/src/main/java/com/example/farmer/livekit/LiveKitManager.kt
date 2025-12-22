package com.example.farmer.livekit

import android.content.Context
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.farmer.api.LiveKitApiService
import io.livekit.android.LiveKit
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalAudioTrack
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Manager class to handle LiveKit connection, audio streaming, and form data updates
 *
 * EDIT:
 * 1. Update package name
 * 2. Update baseUrl to your backend URL
 * 3. Customize FormData class with your form fields
 */
class LiveKitManager(
    private val context: Context,
    private val baseUrl: String = "https://bmgf-backend.doordrishti.ai/" // Backend URL for token generation
) : DefaultLifecycleObserver {

    companion object {
        private const val TAG = "LiveKitManager"
        private const val TIMEOUT_SECONDS = 30L
    }

    // LiveKit components
    private var room: Room? = null
    private var localAudioTrack: LocalAudioTrack? = null

    // API service for token generation
    private val apiService: LiveKitApiService

    // Coroutine scope for async operations
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Connection state
    private var isConnected = false

    // Current user ID (stored for reconnection or metadata)
    private var currentUserId: String? = null

    // Callbacks
    private var onConnectionStateChanged: ((Boolean) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null
    private val formDataListeners = mutableSetOf<(FormData) -> Unit>()

    init {
        // Initialize Retrofit for token API
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        apiService = retrofit.create(LiveKitApiService::class.java)
    }

    /**
     * Data class to hold form field updates
     * EDIT: Add all your form fields here
     * Example fields shown - customize based on your form
     */
    data class FormData(
        // Simple text fields
        val field1: String? = null,           // EDIT: Your field name
        val field2: String? = null,           // EDIT: Your field name
        val field3: String? = null,           // EDIT: Your field name

        // Numeric fields
        val numericField: Int? = null,        // EDIT: If you have numeric fields

        // Dropdown fields (with ID and name for matching)
        val dropdownId: Int? = null,         // EDIT: Dropdown ID
        val dropdownName: String? = null,    // EDIT: Dropdown name

        // Auto-submit flag
        val shouldSubmit: Boolean = false
    )

    /**
     * Set callback for connection state changes
     */
    fun setOnConnectionStateChanged(callback: (Boolean) -> Unit) {
        onConnectionStateChanged = callback
    }

    /**
     * Add a listener for form data updates
     */
    fun addFormDataListener(listener: (FormData) -> Unit) {
        synchronized(formDataListeners) {
            formDataListeners.add(listener)
        }
    }

    /**
     * Remove a previously added form data listener
     */
    fun removeFormDataListener(listener: (FormData) -> Unit) {
        synchronized(formDataListeners) {
            formDataListeners.remove(listener)
        }
    }

    /**
     * Set callback for errors
     */
    fun setOnError(callback: (String) -> Unit) {
        onError = callback
    }

    /**
     * Connect to LiveKit room and start voice session
     * @param userId The user ID to identify the user in the room (optional)
     */
    fun connect(userId: String? = null) {
        if (isConnected) {
            Log.w(TAG, "Already connected to LiveKit")
            return
        }

        // Store user ID for this session
        currentUserId = userId

        scope.launch {
            try {
                // Get token from API with user ID
                val tokenData = getToken(userId)
                if (tokenData == null) {
                    onError?.invoke("Failed to get LiveKit token")
                    return@launch
                }

                Log.d(TAG, "Token obtained for user: ${userId ?: "anonymous"}")

                // Initialize LiveKit room
                room = LiveKit.create(
                    appContext = context.applicationContext
                )

                // Set up event listeners
                setupEventListeners()

                // Connect to room with token from API
                withContext(Dispatchers.IO) {
                    room?.connect(
                        url = tokenData.url,
                        token = tokenData.token
                    )
                }

                // Enable microphone
                enableMicrophone()

                isConnected = true
                onConnectionStateChanged?.invoke(true)
                Log.d(TAG, "Connected to LiveKit room")

            } catch (e: Exception) {
                Log.e(TAG, "Error connecting to LiveKit: ${e.message}", e)
                onError?.invoke("Connection failed: ${e.message}")
                isConnected = false
                onConnectionStateChanged?.invoke(false)
            }
        }
    }

    /**
     * Disconnect from LiveKit room
     */
    fun disconnect() {
        scope.launch {
            try {
                localAudioTrack?.stop()
                localAudioTrack = null

                room?.disconnect()
                room = null

                isConnected = false
                onConnectionStateChanged?.invoke(false)
                Log.d(TAG, "Disconnected from LiveKit room")

            } catch (e: Exception) {
                Log.e(TAG, "Error disconnecting from LiveKit: ${e.message}", e)
            }
        }
    }

    /**
     * Get token from backend API
     * @param userId The user ID to include in the identity (optional)
     */
    private suspend fun getToken(userId: String? = null): TokenData? {
        return withContext(Dispatchers.IO) {
            try {
                // Create identity with user ID if provided
                val identity = if (userId != null) {
                    "user_${userId}"  // EDIT: Customize identity format
                } else {
                    "user_${System.currentTimeMillis()}"
                }

                // Create room name with user ID if provided
                val roomName = if (userId != null) {
                    "user_${userId}_room_${System.currentTimeMillis()}"  // EDIT: Customize room name format
                } else {
                    "user_form_${System.currentTimeMillis()}"
                }

                Log.d(TAG, "Requesting token with identity: $identity, room: $roomName")

                val response = apiService.getToken(identity, roomName)

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        Log.d(TAG, "Token received successfully for identity: $identity")
                        TokenData(body.token, body.url)
                    } else {
                        Log.e(TAG, "Empty response body from token API")
                        null
                    }
                } else {
                    Log.e(TAG, "Token API error: ${response.code()} - ${response.message()}")
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting token: ${e.message}", e)
                null
            }
        }
    }

    /**
     * Enable microphone for voice input
     */
    private suspend fun enableMicrophone() {
        withContext(Dispatchers.IO) {
            try {
                // Create and publish audio track
                localAudioTrack = room?.localParticipant?.createAudioTrack()
                if (localAudioTrack != null) {
                    room?.localParticipant?.publishAudioTrack(localAudioTrack!!)
                    Log.d(TAG, "Microphone enabled")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error enabling microphone: ${e.message}", e)
            }
        }
    }

    /**
     * Set up event listeners for LiveKit room
     */
    private fun setupEventListeners() {
        room?.let { room ->
            scope.launch {
                try {
                    Log.d(TAG, "Setting up LiveKit event listeners...")
                    Log.d(TAG, "User ID: ${currentUserId ?: "none"}")

                    // Collect all room events
                    room.events.collect { event ->
                        when (event) {
                            // Connection Events
                            is RoomEvent.Connected -> {
                                Log.d(TAG, "🟢 EVENT: Connected to room")
                                Log.d(TAG, "  └─ Room SID: ${room.sid}")
                                Log.d(TAG, "  └─ Room Name: ${room.name}")
                                Log.d(TAG, "  └─ Local Participant: ${room.localParticipant.identity}")
                            }

                            is RoomEvent.Disconnected -> {
                                Log.d(TAG, "🔴 EVENT: Disconnected from room")
                                Log.d(TAG, "  └─ Reason: ${event.reason}")
                                Log.d(TAG, "  └─ Error: ${event.error}")
                            }

                            is RoomEvent.Reconnecting -> {
                                Log.d(TAG, "🟡 EVENT: Reconnecting to room...")
                            }

                            is RoomEvent.Reconnected -> {
                                Log.d(TAG, "🟢 EVENT: Reconnected to room")
                            }

                            // Data Events - This is where form data comes from agent
                            is RoomEvent.DataReceived -> {
                                Log.d(TAG, "📦 EVENT: Data Received")
                                val dataString = String(event.data, Charsets.UTF_8)
                                Log.d(TAG, "  └─ From: ${event.participant?.identity ?: "unknown"}")
                                Log.d(TAG, "  └─ Data: $dataString")

                                // Parse and handle data
                                try {
                                    val json = JSONObject(dataString)
                                    handleReceivedData(json)
                                } catch (e: Exception) {
                                    Log.w(TAG, "  └─ Could not parse as JSON: ${e.message}")
                                }
                            }

                            // Track Events
                            is RoomEvent.TrackPublished -> {
                                Log.d(TAG, "🎵 EVENT: Track Published")
                                Log.d(TAG, "  └─ Participant: ${event.participant.identity}")
                            }

                            is RoomEvent.TrackSubscribed -> {
                                Log.d(TAG, "🎵 EVENT: Track Subscribed")
                                Log.d(TAG, "  └─ Participant: ${event.participant.identity}")
                            }

                            // Other events can be handled here if needed
                            else -> {
                                // Ignore other events
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Error in event listener: ${e.message}", e)
                }
            }
        }
    }

    /**
     * Handle received data and extract form updates
     * EDIT: Customize JSON field names to match what your backend sends
     */
    private fun handleReceivedData(json: JSONObject) {
        try {
            // Extract form data - EDIT: Update field names to match your backend JSON
            val formData = FormData(
                field1 = json.optMeaningfulString("field1"),  // EDIT: Your field name
                field2 = json.optMeaningfulString("field2"),  // EDIT: Your field name
                field3 = json.optMeaningfulString("field3"),  // EDIT: Your field name
                numericField = json.optInt("numeric_field"),  // EDIT: If you have numeric fields
                dropdownId = json.optLocationId("dropdown_id", "dropdown"),  // EDIT: Dropdown ID
                dropdownName = json.optLocationName("dropdown_name", "dropdown"),  // EDIT: Dropdown name
                shouldSubmit = json.optBoolean("should_submit", false)
            )

            // Only invoke callback if there's actual form data
            if (formData.field1 != null ||
                formData.field2 != null ||
                formData.field3 != null ||
                formData.numericField != null ||
                formData.dropdownId != null ||
                formData.shouldSubmit) {
                notifyFormDataListeners(formData)
                Log.d(TAG, "  └─ Form data callbacks invoked")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling received data: ${e.message}", e)
        }
    }

    private fun notifyFormDataListeners(formData: FormData) {
        val listenersSnapshot = synchronized(formDataListeners) {
            formDataListeners.toList()
        }
        listenersSnapshot.forEach { listener ->
            try {
                listener.invoke(formData)
            } catch (e: Exception) {
                Log.e(TAG, "Error delivering form data to listener: ${e.message}", e)
            }
        }
    }

    /**
     * Helper function to extract meaningful string values from JSON
     */
    private fun JSONObject.optMeaningfulString(key: String): String? {
        if (!has(key)) return null
        val raw = optString(key, null) ?: return null
        val value = raw.trim()
        if (value.isEmpty()) return null
        if (value.equals("null", ignoreCase = true)) return null
        if (value.equals("undefined", ignoreCase = true)) return null
        return value
    }

    /**
     * Helper function to extract location ID from JSON
     * Tries multiple key names for flexibility
     */
    private fun JSONObject.optLocationId(vararg keys: String): Int? {
        keys.forEach { key ->
            if (!has(key)) return@forEach
            val value = opt(key)
            when (value) {
                is Number -> {
                    val id = value.toInt()
                    if (id > 0) return id
                }
                is String -> {
                    val trimmed = value.trim()
                    if (trimmed.isNotEmpty() && trimmed.isNumeric()) {
                        val id = trimmed.toIntOrNull()
                        if (id != null && id > 0) return id
                    }
                }
            }
        }
        return null
    }

    /**
     * Helper function to extract location name from JSON
     */
    private fun JSONObject.optLocationName(vararg keys: String): String? {
        keys.forEach { key ->
            if (!has(key)) return@forEach
            val raw = optMeaningfulString(key) ?: return@forEach
            if (!raw.isNumeric()) {
                return raw
            }
        }
        return null
    }

    private fun String.isNumeric(): Boolean = this.isNotEmpty() && this.all { it.isDigit() }

    /**
     * Send form update to agent (includes user ID automatically)
     * EDIT: Customize if you need to send data back to agent
     */
    fun sendFormUpdate(field: String, value: String) {
        scope.launch {
            try {
                val json = JSONObject().apply {
                    put("field", field)
                    put("value", value)
                    // Include user ID in all messages
                    currentUserId?.let { put("user_id", it) }
                }

                val data = json.toString().toByteArray(Charsets.UTF_8)
                room?.localParticipant?.publishData(data)

                Log.d(TAG, "Sent form update: $field = $value (user: ${currentUserId ?: "none"})")
            } catch (e: Exception) {
                Log.e(TAG, "Error sending form update: ${e.message}", e)
            }
        }
    }

    /**
     * Send custom data message to the room with user ID
     */
    fun sendDataMessage(data: Map<String, Any>) {
        scope.launch {
            try {
                val json = JSONObject().apply {
                    data.forEach { (key, value) ->
                        // Handle different value types including JSONArray
                        when (value) {
                            is org.json.JSONArray -> put(key, value)
                            is org.json.JSONObject -> put(key, value)
                            is List<*> -> {
                                // Convert List to JSONArray
                                val jsonArray = org.json.JSONArray()
                                value.forEach { item ->
                                    when (item) {
                                        is Map<*, *> -> {
                                            val jsonObj = org.json.JSONObject()
                                            (item as Map<String, Any>).forEach { (k, v) ->
                                                jsonObj.put(k, v)
                                            }
                                            jsonArray.put(jsonObj)
                                        }
                                        else -> jsonArray.put(item)
                                    }
                                }
                                put(key, jsonArray)
                            }
                            else -> put(key, value)
                        }
                    }
                    // Always include user ID
                    currentUserId?.let { put("user_id", it) }
                }

                Log.i( "data: ", data.toString())

                Log.i( "sendDataMessage: ", json.toString())

                val dataBytes = json.toString().toByteArray(Charsets.UTF_8)
                room?.localParticipant?.publishData(dataBytes)

                Log.d(TAG, "Sent custom data: ${json.toString()}")
            } catch (e: Exception) {
                Log.e(TAG, "Error sending custom data: ${e.message}", e)
            }
        }
    }

    /**
     * Check if currently connected
     */
    fun isConnected(): Boolean = isConnected

    /**
     * Get the current user ID associated with this connection
     */
    fun getCurrentUserId(): String? = currentUserId

    /**
     * Cleanup resources
     */
    fun cleanup() {
        disconnect()
        currentUserId = null
        scope.cancel()
    }

    // Lifecycle callbacks
    override fun onDestroy(owner: LifecycleOwner) {
        cleanup()
    }

    /**
     * Data class for token response
     */
    private data class TokenData(
        val token: String,
        val url: String
    )
}