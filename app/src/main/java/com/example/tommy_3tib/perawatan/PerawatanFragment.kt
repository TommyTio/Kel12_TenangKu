package com.example.tommy_3tib.perawatan

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tommy_3tib.R
import com.example.tommy_3tib.data.MoodStats
import com.example.tommy_3tib.databinding.DialogPerawatanBinding
import com.example.tommy_3tib.databinding.FragmentPerawatanBinding
import com.example.tommy_3tib.network.PerawatanDto
import com.example.tommy_3tib.network.PerawatanRequest
import com.example.tommy_3tib.network.SupabaseClient
import com.example.tommy_3tib.network.bodyTerakhirSelesai
import com.example.tommy_3tib.network.pastikanSukses
import com.example.tommy_3tib.network.pesanError
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Fitur 6: Checklist Perawatan Diri (tabel Supabase public.perawatan_diri).
 *  GET    perawatan_diri?username=eq.X   -> daftar aktivitas
 *  POST   perawatan_diri                 -> tambah aktivitas (dan isi daftar awal)
 *  PATCH  perawatan_diri?id=eq.N         -> centang / batal centang hari ini
 *  DELETE perawatan_diri?id=eq.N         -> hapus aktivitas
 * Status "selesai" disimpan sebagai tanggal (terakhir_selesai), sehingga otomatis
 * kembali belum dicentang keesokan harinya.
 */
class PerawatanFragment : Fragment() {

    private var _binding: FragmentPerawatanBinding? = null
    private val binding get() = _binding!!

    private val items = mutableListOf<PerawatanDto>()
    private lateinit var adapter: PerawatanAdapter

    private fun hariIni(): String = MoodStats.hariIni().toString() // yyyy-MM-dd
    private fun username(): String = MoodStats.usernameSaatIni(requireContext())

    private val daftarAwal = listOf(
        "Minum 8 gelas air putih" to "Fisik",
        "Peregangan 5 menit" to "Fisik",
        "Istirahat sejenak dari layar" to "Pikiran",
        "Tarik napas dalam 1 menit" to "Pikiran",
        "Menyapa teman atau keluarga" to "Sosial"
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPerawatanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = PerawatanAdapter(
            items,
            hariIni = { hariIni() },
            onCentang = { item, checked -> centang(item, checked) },
            onHapus = { item -> konfirmasiHapus(item) }
        )
        binding.rvPerawatan.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPerawatan.adapter = adapter

        binding.fabTambahPerawatan.setOnClickListener { tampilkanDialogTambah() }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) muat()
    }

    private fun tampilkanStatus(pesan: String?) {
        binding.tvKosongPerawatan.text = pesan
        binding.tvKosongPerawatan.visibility = if (pesan == null) View.GONE else View.VISIBLE
    }

    private fun muat() {
        if (!SupabaseClient.isConfigured) {
            tampilkanStatus("Supabase belum dikonfigurasi.")
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                var hasil = SupabaseClient.api.getPerawatan("eq.${username()}")

                // pertama kali dibuka: isi dengan beberapa kebiasaan baik bawaan
                val prefs = requireContext().getSharedPreferences("perawatan_pref", Context.MODE_PRIVATE)
                val kunci = "sudah_diisi_${username()}"
                if (hasil.isEmpty() && !prefs.getBoolean(kunci, false)) {
                    SupabaseClient.api.createPerawatan(
                        daftarAwal.map { (nama, kat) -> PerawatanRequest(username(), nama, kat) }
                    ).pastikanSukses()
                    prefs.edit { putBoolean(kunci, true) }
                    hasil = SupabaseClient.api.getPerawatan("eq.${username()}")
                } else if (hasil.isNotEmpty()) {
                    prefs.edit { putBoolean(kunci, true) }
                }

                if (_binding == null) return@launch
                items.clear()
                items.addAll(hasil)
                adapter.notifyDataSetChanged()
                perbaruiProgress()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_binding != null) tampilkanStatus(pesanError(e))
            }
        }
    }

    private fun perbaruiProgress() {
        val total = items.size
        val selesai = items.count { it.terakhirSelesai == hariIni() }
        binding.tvProgressPerawatan.text = "$selesai dari $total selesai hari ini" +
            if (total > 0 && selesai == total) " 🎉" else ""
        binding.progressPerawatan.setProgressCompat(if (total == 0) 0 else selesai * 100 / total, true)
        tampilkanStatus(
            if (total == 0) "Belum ada aktivitas. Tekan + untuk menambah kebiasaan baik." else null
        )
    }

    private fun centang(item: PerawatanDto, checked: Boolean) {
        val tanggalBaru = if (checked) hariIni() else null
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                SupabaseClient.api.updatePerawatan("eq.${item.id}", bodyTerakhirSelesai(tanggalBaru))
                    .pastikanSukses()
                val idx = items.indexOfFirst { it.id == item.id }
                if (idx >= 0) {
                    items[idx] = item.copy(terakhirSelesai = tanggalBaru)
                    adapter.notifyItemChanged(idx)
                }
                perbaruiProgress()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
                muat() // kembalikan tampilan sesuai data server
            }
        }
    }

    private fun tampilkanDialogTambah() {
        val dialogBinding = DialogPerawatanBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tambah aktivitas")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val nama = dialogBinding.etNamaAktivitas.text?.toString()?.trim().orEmpty()
                if (nama.isEmpty()) {
                    Toast.makeText(requireContext(), "Nama aktivitas belum diisi", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val kategori = when (dialogBinding.chipGroupKategori.checkedChipId) {
                    R.id.chipKatPikiran -> "Pikiran"
                    R.id.chipKatSosial -> "Sosial"
                    else -> "Fisik"
                }
                tambah(nama, kategori)
            }
            .show()
    }

    private fun tambah(nama: String, kategori: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                SupabaseClient.api.createPerawatan(listOf(PerawatanRequest(username(), nama, kategori)))
                    .pastikanSukses()
                muat()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun konfirmasiHapus(item: PerawatanDto) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus aktivitas")
            .setMessage("Hapus \"${item.namaAktivitas}\" dari checklist?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        SupabaseClient.api.deletePerawatan("eq.${item.id}").pastikanSukses()
                        muat()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    override fun onDestroyView() {
        binding.rvPerawatan.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
