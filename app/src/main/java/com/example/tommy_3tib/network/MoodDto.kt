package com.example.tommy_3tib.network

import com.google.gson.annotations.SerializedName

data class MoodDto(
    val id: Long = 0,
    val username: String = "",
    val emoji: String = "",
    @SerializedName("mood_title") val moodTitle: String = "",
    @SerializedName("mood_label") val moodLabel: String = "",
    val note: String = "",
    val tags: String = "",
    val suggestion: String = "",
    @SerializedName("is_favorite") val isFavorite: Boolean = false,
    @SerializedName("created_at") val createdAt: String = ""
)
