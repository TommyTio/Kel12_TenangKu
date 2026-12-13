package com.example.tommy_3tib.network

import com.google.gson.annotations.SerializedName
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/** Satu baris tabel public.perawatan_diri. */
data class PerawatanDto(
    val id: Long = 0,
    val username: String = "",
    @SerializedName("nama_aktivitas") val namaAktivitas: String = "",
    val kategori: String = "",
    /** Tanggal terakhir dicentang (yyyy-MM-dd). Selesai hari ini jika sama dengan tanggal hari ini. */
    @SerializedName("terakhir_selesai") val terakhirSelesai: String? = null,
    @SerializedName("created_at") val createdAt: String = ""
)

data class PerawatanRequest(
    val username: String,
    @SerializedName("nama_aktivitas") val namaAktivitas: String,
    val kategori: String
)

/** Body PATCH untuk tombol bintang favorit. */
data class FavoritRequest(
    @SerializedName("is_favorite") val isFavorite: Boolean
)

/** {"terakhir_selesai":"2026-12-13"} untuk centang, {"terakhir_selesai":null} untuk batal. */
fun bodyTerakhirSelesai(tanggal: String?): RequestBody {
    val nilai = if (tanggal == null) "null" else "\"$tanggal\""
    return "{\"terakhir_selesai\":$nilai}".toRequestBody("application/json".toMediaType())
}
