package com.example.farmer.api

import com.example.farmer.model.LiveKitTokenResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface LiveKitApiService {
    
    @GET("api/get_livekit_token")
    suspend fun getToken(
        @Query("identity") identity: String? = null,
        @Query("room_name") roomName: String? = null
    ): Response<LiveKitTokenResponse>
}

