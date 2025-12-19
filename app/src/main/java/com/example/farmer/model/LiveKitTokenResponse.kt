package com.example.farmer.model

import com.google.gson.annotations.SerializedName

data class LiveKitTokenResponse(
    @SerializedName("participantToken")
    val token: String,
    
    @SerializedName("serverUrl")
    val url: String,
    
    @SerializedName("roomName")
    val roomName: String? = null,
    
    @SerializedName("participantName")
    val participantName: String? = null
)

