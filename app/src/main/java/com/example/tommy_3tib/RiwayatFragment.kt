package com.example.tommy_3tib

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tommy_3tib.databinding.FragmentRiwayatfragmentBinding
import com.example.tommy_3tib.network.MoodDto
import com.example.tommy_3tib.network.SupabaseClient
import com.example.tommy_3tib.network.pastikanSukses
import com.example.tommy_3tib.network.pesanError
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class RiwayatFragment : Fragment() {

    private var _binding: FragmentRiwayatfragmentBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: RiwayatAdapter
    private val moods = mutableListOf<MoodDto>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiwayatfragmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = RiwayatAdapter(
            moods,
            onEdit = { mood -> bukaFormEdit(mood) },
            onDelete = { mood -> hapusMood(mood) }
        )

        binding.rvRiwayat.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRiwayat.adapter = adapter

        binding.fabTambah.setOnClickListener {
            startActivity(Intent(requireContext(), MoodFormActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) muatMoods()
    }

    private fun usernameSaatIni(): String =
        requireContext()
            .getSharedPreferences("user_pref", Context.MODE_PRIVATE)
            .getString("username", "Pengguna") ?: "Pengguna"

    private fun tampilkanStatus(pesan: String?) {
        binding.tvKosong.text = pesan
        binding.tvKosong.visibility = if (pesan == null) View.GONE else View.VISIBLE
    }

    private fun muatMoods() {
        if (!SupabaseClient.isConfigured) {
            tampilkanStatus("Supabase belum dikonfigurasi. Isi SUPABASE_URL dan SUPABASE_KEY di local.properties.")
            return
        }
        if (moods.isEmpty()) tampilkanStatus("Memuat catatan...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasil = SupabaseClient.api.getMoods(
                    username = "eq.${usernameSaatIni()}",
                    order = "created_at.desc"
                )
                moods.clear()
                moods.addAll(hasil)
                adapter.notifyDataSetChanged()

                tampilkanStatus(
                    if (moods.isEmpty()) {
                        "Belum ada catatan mood. Tekan tombol + untuk menambah catatan pertamamu."
                    } else {
                        null
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (moods.isEmpty()) {
                    tampilkanStatus(pesanError(e))
                } else {
                    Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun bukaFormEdit(mood: MoodDto) {
        val intent = Intent(requireContext(), MoodFormActivity::class.java).apply {
            putExtra(MoodFormActivity.EXTRA_ID, mood.id)
            putExtra(MoodFormActivity.EXTRA_EMOJI, mood.emoji)
            putExtra(MoodFormActivity.EXTRA_TITLE, mood.moodTitle)
            putExtra(MoodFormActivity.EXTRA_NOTE, mood.note)
            putExtra(MoodFormActivity.EXTRA_TAGS, mood.tags)
        }
        startActivity(intent)
    }

    private fun hapusMood(mood: MoodDto) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                SupabaseClient.api.deleteMood("eq.${mood.id}").pastikanSukses()
                muatMoods()
                Snackbar.make(binding.root, "Catatan dihapus", Snackbar.LENGTH_SHORT)
                    .setAnchorView(binding.fabTambah)
                    .show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        binding.rvRiwayat.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
