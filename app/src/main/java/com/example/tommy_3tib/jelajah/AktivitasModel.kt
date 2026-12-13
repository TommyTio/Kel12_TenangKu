package com.example.tommy_3tib.jelajah

data class AktivitasModel(
    val name: String,
    val duration: String,
    val imageUrl: String,
    val category: String = "",
    val description: String = ""
)