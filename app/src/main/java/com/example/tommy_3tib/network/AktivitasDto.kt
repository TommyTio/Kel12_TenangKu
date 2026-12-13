package com.example.tommy_3tib.network

import com.google.gson.annotations.SerializedName

data class AktivitasDto(
    val id: Long = 0,
    val name: String = "",
    val duration: String = "",
    val category: String = "",
    val description: String = "",
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("created_at") val createdAt: String = ""
)
