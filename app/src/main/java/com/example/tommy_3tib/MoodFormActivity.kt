package com.example.tommy_3tib

import android.os.Bundle
import com.google.android.material.chip.Chip
import androidx.core.widget.doAfterTextChanged
import androidx.core.content.ContextCompat
import android.graphics.Color
import android.content.res.ColorStateList
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.tommy_3tib.databinding.ActivityMoodFormBinding
import com.example.tommy_3tib.network.MoodRequest
import com.example.tommy_3tib.network.SupabaseClient
import com.example.tommy_3tib.network.pastikanSukses
import com.example.tommy_3tib.network.pesanError
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class MoodFormActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_EMOJI = "extra_emoji"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_NOTE = "extra_note"
        const val EXTRA_TAGS = "extra_tags"
    }

    private lateinit var binding: ActivityMoodFormBinding
    private var editId = -1L

    private class PilihanMood(
        val emoji: String,
        val label: String,
        val saran: String
    )

    private fun pilihanDari(chipId: Int): PilihanMood? = when (chipId) {
        R.id.chipSenang -> PilihanMood(
            "😊", "Baik",
            "Rayakan momen ini. Simpan catatan ini untuk dibaca lagi saat hari terasa berat."
        )
        R.id.chipTenang -> PilihanMood(
            "😌", "Baik",
            "Pertahankan ritme ini. Beri dirimu waktu untuk menikmati rasa tenang."
        )
        R.id.chipBiasa -> PilihanMood(
            "😐", "Netral",
            "Hari yang biasa saja juga berharga. Pelan-pelan saja."
        )
        R.id.chipCemas -> PilihanMood(
            "😰", "Cemas",
            "Tarik napas perlahan. Pecah masalahmu jadi bagian kecil dan selesaikan satu per satu."
        )
        R.id.chipSedih -> PilihanMood(
            "😔", "Sedih",
            "Wajar merasa sedih. Ceritakan pada orang yang kamu percaya, kamu tidak sendirian."
        )
        R.id.chipLelah -> PilihanMood(
            "😴", "Lelah",
            "Tubuh dan pikiranmu butuh istirahat. Coba tidur lebih awal malam ini."
        )
        else -> null
    }

    private fun chipIdDariEmoji(emoji: String): Int = when (emoji) {
        "😊" -> R.id.chipSenang
        "😌" -> R.id.chipTenang
        "😐" -> R.id.chipBiasa
        "😰" -> R.id.chipCemas
        "😔" -> R.id.chipSedih
        "😴" -> R.id.chipLelah
        else -> View.NO_ID
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMoodFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.toolbar.setNavigationOnClickListener { finish() }

        editId = intent.getLongExtra(EXTRA_ID, -1L)
        if (editId != -1L) isiFormUntukEdit()

        binding.btnSaveNote.setOnClickListener { simpan() }
        siapkanTagCepat()
    }

    // ===== Fitur 7: Tag Aktivitas - label cepat =====
    private val tagCepat = listOf("Keluarga", "Pertemanan", "Pekerjaan", "Kuliah", "Kesehatan", "Diri Sendiri")
    private var sinkronTag = false

    private fun siapkanTagCepat() {
        tagCepat.forEach { tag ->
            val chip = Chip(this).apply {
                text = tag
                isCheckable = true
                isCheckedIconVisible = true
                setTextColor(ContextCompat.getColorStateList(context, R.color.chip_text_color))
                chipBackgroundColor = ContextCompat.getColorStateList(context, R.color.chip_bg_color)
                checkedIconTint = ColorStateList.valueOf(Color.WHITE)
                setOnCheckedChangeListener { _, checked -> if (!sinkronTag) ubahTag(tag, checked) }
            }
            binding.chipGroupTagCepat.addView(chip)
        }
        sinkronkanChipTag()
        binding.etTags.doAfterTextChanged { sinkronkanChipTag() }
    }

    private fun tagSaatIni(): MutableList<String> =
        binding.etTags.text.toString().split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()

    private fun ubahTag(tag: String, tambah: Boolean) {
        val daftar = tagSaatIni()
        daftar.removeAll { it.equals(tag, ignoreCase = true) }
        if (tambah) daftar.add(tag)
        sinkronTag = true
        binding.etTags.setText(daftar.joinToString(", "))
        binding.etTags.setSelection(binding.etTags.text?.length ?: 0)
        sinkronTag = false
    }

    private fun sinkronkanChipTag() {
        if (sinkronTag) return
        val daftar = tagSaatIni().map { it.lowercase() }
        sinkronTag = true
        for (i in 0 until binding.chipGroupTagCepat.childCount) {
            val chip = binding.chipGroupTagCepat.getChildAt(i) as Chip
            chip.isChecked = chip.text.toString().lowercase() in daftar
        }
        sinkronTag = false
    }

    private fun isiFormUntukEdit() {
        binding.toolbar.title = "Edit Catatan"
        binding.btnSaveNote.text = "Simpan Perubahan"
        binding.etTitle.setText(intent.getStringExtra(EXTRA_TITLE))
        binding.etContent.setText(intent.getStringExtra(EXTRA_NOTE))
        binding.etTags.setText(intent.getStringExtra(EXTRA_TAGS))

        val chipId = chipIdDariEmoji(intent.getStringExtra(EXTRA_EMOJI).orEmpty())
        if (chipId != View.NO_ID) binding.chipGroupMood.check(chipId)
    }

    private fun simpan() {
        val pilihan = pilihanDari(binding.chipGroupMood.checkedChipId)
        val title = binding.etTitle.text.toString().trim()
        val content = binding.etContent.text.toString().trim()
        val tags = binding.etTags.text.toString().trim()

        if (pilihan == null || title.isBlank() || content.isBlank()) {
            Toast.makeText(
                this, "Pilih mood, lalu isi judul dan cerita!", Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (!SupabaseClient.isConfigured) {
            Toast.makeText(
                this, "Supabase belum dikonfigurasi di local.properties", Toast.LENGTH_SHORT
            ).show()
            return
        }

        val username = getSharedPreferences("user_pref", MODE_PRIVATE)
            .getString("username", "Pengguna") ?: "Pengguna"

        val body = MoodRequest(
            username = username,
            emoji = pilihan.emoji,
            moodTitle = title,
            moodLabel = pilihan.label,
            note = content,
            tags = tags,
            suggestion = pilihan.saran
        )

        binding.btnSaveNote.isEnabled = false

        lifecycleScope.launch {
            try {
                val response = if (editId == -1L) {
                    SupabaseClient.api.createMood(body)
                } else {
                    SupabaseClient.api.updateMood("eq.$editId", body)
                }
                response.pastikanSukses()
                finish()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                binding.btnSaveNote.isEnabled = true
                Toast.makeText(this@MoodFormActivity, pesanError(e), Toast.LENGTH_SHORT).show()
            }
        }
    }
}
