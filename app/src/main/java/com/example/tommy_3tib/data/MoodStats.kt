package com.example.tommy_3tib.data

import android.content.Context
import com.example.tommy_3tib.network.MoodDto
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * Helper bersama untuk fitur Analisis, Kalender Mood, dan Filter.
 * Semua perhitungan dilakukan di aplikasi dari data GET mood_entries.
 */
object MoodStats {

    val zona: ZoneId = ZoneId.of("Asia/Jakarta")

    /** Urutan label mood yang dipakai di seluruh aplikasi. */
    val LABELS = listOf("Baik", "Netral", "Cemas", "Sedih", "Lelah")

    /** Warna per label (sudah dicek agar tetap terbedakan bagi buta warna). */
    fun warnaLabel(label: String): Int = when (label) {
        "Baik" -> 0xFF2F8A57.toInt()
        "Netral" -> 0xFF7A8B80.toInt()
        "Cemas" -> 0xFFB7791F.toInt()
        "Sedih" -> 0xFF3F6FB0.toInt()
        "Lelah" -> 0xFFA64D8C.toInt()
        else -> 0xFF7A8B80.toInt()
    }

    fun emojiLabel(label: String): String = when (label) {
        "Baik" -> "😊"
        "Netral" -> "😐"
        "Cemas" -> "😰"
        "Sedih" -> "😔"
        "Lelah" -> "😴"
        else -> "📝"
    }

    /** Skor 1–5 dari emoji: makin tinggi makin positif. */
    fun skor(mood: MoodDto): Int = when (mood.emoji) {
        "😊" -> 5
        "😌" -> 4
        "😐" -> 3
        "😴", "😰" -> 2
        "😔" -> 1
        else -> 3
    }

    fun emojiDariSkor(rata: Double): String = when {
        rata >= 4.5 -> "😊"
        rata >= 3.5 -> "😌"
        rata >= 2.5 -> "😐"
        rata >= 1.5 -> "😰"
        else -> "😔"
    }

    /** Tanggal lokal (WIB) dari kolom created_at. */
    fun tanggal(mood: MoodDto): LocalDate? = try {
        OffsetDateTime.parse(mood.createdAt).atZoneSameInstant(zona).toLocalDate()
    } catch (e: Exception) {
        null
    }

    fun hariIni(): LocalDate = LocalDate.now(zona)

    /** Jumlah hari berturut-turut (sampai hari ini/kemarin) yang memiliki catatan. */
    fun streak(moods: List<MoodDto>): Int {
        val hari = moods.mapNotNull { tanggal(it) }.toSet()
        var cek = hariIni()
        if (cek !in hari) cek = cek.minusDays(1)
        var jumlah = 0
        while (cek in hari) {
            jumlah++
            cek = cek.minusDays(1)
        }
        return jumlah
    }

    fun usernameSaatIni(context: Context): String =
        context.getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("username", "Pengguna") ?: "Pengguna"
}
