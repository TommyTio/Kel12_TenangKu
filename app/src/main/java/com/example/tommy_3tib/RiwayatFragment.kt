package com.example.tommy_3tib

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tommy_3tib.data.MoodStats
import com.example.tommy_3tib.databinding.FragmentRiwayatfragmentBinding
import com.example.tommy_3tib.network.FavoritRequest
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

    /** Semua catatan dari Supabase. */
    private val semuaMood = mutableListOf<MoodDto>()

    /** Catatan yang ditampilkan setelah filter + pencarian. */
    private val moods = mutableListOf<MoodDto>()

    private var filterChipId = R.id.chipSemua
    private var kataKunci = ""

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
            onDelete = { mood -> hapusMood(mood) },
            onFavorit = { mood -> ubahFavorit(mood) }
        )

        binding.rvRiwayat.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRiwayat.adapter = adapter

        binding.fabTambah.setOnClickListener {
            startActivity(Intent(requireContext(), MoodFormActivity::class.java))
        }

        // Fitur 2: filter kategori (dan Favorit)
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            filterChipId = checkedIds.firstOrNull() ?: R.id.chipSemua
            terapkanFilter()
        }

        // Fitur 2: pencarian kata kunci
        binding.etCari.doAfterTextChanged {
            kataKunci = it?.toString()?.trim().orEmpty()
            terapkanFilter()
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) muatMoods()
    }

    private fun tampilkanStatus(pesan: String?) {
        binding.tvKosong.text = pesan
        binding.tvKosong.visibility = if (pesan == null) View.GONE else View.VISIBLE
    }

    private fun muatMoods() {
        if (!SupabaseClient.isConfigured) {
            tampilkanStatus("Supabase belum dikonfigurasi. Isi SUPABASE_URL dan SUPABASE_KEY di local.properties.")
            return
        }
        if (semuaMood.isEmpty()) tampilkanStatus("Memuat catatan...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasil = SupabaseClient.api.getMoods(
                    username = "eq.${MoodStats.usernameSaatIni(requireContext())}",
                    order = "created_at.desc"
                )
                semuaMood.clear()
                semuaMood.addAll(hasil)
                terapkanFilter()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (semuaMood.isEmpty()) {
                    tampilkanStatus(pesanError(e))
                } else {
                    Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** Menyaring [semuaMood] berdasarkan chip yang dipilih dan kata kunci pencarian. */
    private fun terapkanFilter() {
        if (_binding == null) return

        val label = when (filterChipId) {
            R.id.chipBaik -> "Baik"
            R.id.chipNetral -> "Netral"
            R.id.chipCemas -> "Cemas"
            R.id.chipSedih -> "Sedih"
            R.id.chipLelah -> "Lelah"
            else -> null
        }
        val hanyaFavorit = filterChipId == R.id.chipFavorit
        val kunci = kataKunci.lowercase()

        val hasil = semuaMood.filter { mood ->
            (label == null || mood.moodLabel == label) &&
                (!hanyaFavorit || mood.isFavorite) &&
                (kunci.isEmpty() ||
                    mood.moodTitle.lowercase().contains(kunci) ||
                    mood.note.lowercase().contains(kunci) ||
                    mood.tags.lowercase().contains(kunci))
        }

        moods.clear()
        moods.addAll(hasil)
        adapter.notifyDataSetChanged()

        tampilkanStatus(
            when {
                semuaMood.isEmpty() ->
                    "Belum ada catatan mood. Tekan tombol + untuk menambah catatan pertamamu."
                moods.isEmpty() && hanyaFavorit && kunci.isEmpty() ->
                    "Belum ada catatan favorit. Ketuk ☆ pada catatan untuk menandainya."
                moods.isEmpty() -> "Tidak ada catatan yang cocok dengan filter atau pencarianmu."
                else -> null
            }
        )
    }

    /** Fitur 5: menandai / melepas favorit (PATCH is_favorite). */
    private fun ubahFavorit(mood: MoodDto) {
        val nilaiBaru = !mood.isFavorite
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                SupabaseClient.api.setFavorit("eq.${mood.id}", FavoritRequest(nilaiBaru))
                    .pastikanSukses()
                val idx = semuaMood.indexOfFirst { it.id == mood.id }
                if (idx >= 0) semuaMood[idx] = mood.copy(isFavorite = nilaiBaru)
                terapkanFilter()
                Toast.makeText(
                    requireContext(),
                    if (nilaiBaru) "Ditambahkan ke favorit" else "Dihapus dari favorit",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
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
