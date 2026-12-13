package com.example.tommy_3tib.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApi {

    @GET("mood_entries")
    suspend fun getMoods(
        @Query("username") username: String,
        @Query("order") order: String
    ): List<MoodDto>

    @POST("mood_entries")
    suspend fun createMood(@Body body: MoodRequest): Response<Unit>

    @PATCH("mood_entries")
    suspend fun updateMood(
        @Query("id") id: String,
        @Body body: MoodRequest
    ): Response<Unit>

    @DELETE("mood_entries")
    suspend fun deleteMood(@Query("id") id: String): Response<Unit>

    @GET("aktivitas")
    suspend fun getAktivitas(@Query("order") order: String): List<AktivitasDto>
}
