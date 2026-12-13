package com.example.tommy_3tib.network

import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApi {

    // ================= mood_entries =================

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

    /** Fitur Catatan Favorit: hanya mengubah kolom is_favorite. */
    @PATCH("mood_entries")
    suspend fun setFavorit(
        @Query("id") id: String,
        @Body body: FavoritRequest
    ): Response<Unit>

    @DELETE("mood_entries")
    suspend fun deleteMood(@Query("id") id: String): Response<Unit>

    // ================= aktivitas =================

    @GET("aktivitas")
    suspend fun getAktivitas(@Query("order") order: String): List<AktivitasDto>

    // ================= perawatan_diri (Checklist Perawatan Diri) =================

    @GET("perawatan_diri")
    suspend fun getPerawatan(
        @Query("username") username: String,
        @Query("order") order: String = "id.asc"
    ): List<PerawatanDto>

    /** Bisa menerima satu atau banyak baris sekaligus (bulk insert PostgREST). */
    @POST("perawatan_diri")
    suspend fun createPerawatan(@Body body: List<PerawatanRequest>): Response<Unit>

    /**
     * Mencentang / membatalkan centang. Body berupa JSON mentah karena untuk membatalkan
     * kita perlu mengirim {"terakhir_selesai": null}, sedangkan Gson membuang nilai null.
     */
    @PATCH("perawatan_diri")
    suspend fun updatePerawatan(
        @Query("id") id: String,
        @Body body: RequestBody
    ): Response<Unit>

    @DELETE("perawatan_diri")
    suspend fun deletePerawatan(@Query("id") id: String): Response<Unit>
}
