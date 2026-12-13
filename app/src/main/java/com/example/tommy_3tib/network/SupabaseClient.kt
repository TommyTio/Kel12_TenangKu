package com.example.tommy_3tib.network

import com.example.tommy_3tib.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

object SupabaseClient {

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.startsWith("https://") &&
                BuildConfig.SUPABASE_KEY.isNotBlank()

    private val baseUrl: String
        get() = if (isConfigured) {
            BuildConfig.SUPABASE_URL.trimEnd('/') + "/rest/v1/"
        } else {
            "https://belum-diisi.supabase.co/rest/v1/"
        }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val key = BuildConfig.SUPABASE_KEY
                val builder = chain.request().newBuilder().addHeader("apikey", key)
                if (!key.startsWith("sb_")) {
                    builder.addHeader("Authorization", "Bearer $key")
                }
                chain.proceed(builder.build())
            }
            .addInterceptor(
                HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
            )
            .build()
    }

    val api: SupabaseApi by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApi::class.java)
    }
}

fun Response<*>.pastikanSukses() {
    if (!isSuccessful) throw HttpException(this)
}

fun pesanError(e: Exception): String = when (e) {
    is HttpException -> when (e.code()) {
        401, 403 -> "Akses ditolak. Periksa key dan kebijakan RLS di Supabase."
        404 -> "Tabel tidak ditemukan di Supabase."
        else -> "Server menolak permintaan (kode ${e.code()})."
    }
    is IOException -> "Tidak ada koneksi internet."
    else -> "Terjadi kesalahan: ${e.message}"
}
