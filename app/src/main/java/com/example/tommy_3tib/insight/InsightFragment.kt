package com.example.tommy_3tib.insight

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tommy_3tib.MoodFormActivity
import com.example.tommy_3tib.R
import com.example.tommy_3tib.RiwayatAdapter
import com.example.tommy_3tib.data.MoodFormat
import com.example.tommy_3tib.data.MoodStats
import com.example.tommy_3tib.databinding.FragmentInsightBinding
import com.example.tommy_3tib.network.FavoritRequest
import com.example.tommy_3tib.network.MoodDto
import com.example.tommy_3tib.network.SupabaseClient
import com.example.tommy_3tib.network.pastikanSukses
import com.example.tommy_3tib.network.pesanError
import com.google.android.material.chip.Chip
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

/**
 * Tab "Insight":
 *  - Fitur 1 Analisis & Visualisasi Kondisi Mental (statistik, tren 7 hari, distribusi, tag)
 *  - Fitur 4 Kalender Mood (emoji per tanggal + daftar catatan pada tanggal yang dipilih)
 * Sumber data: GET mood_entries milik pengguna yang sedang login.
 */
class InsightFragment : Fragment() {

    private var _binding: FragmentInsightBinding? = null
    private val binding get() = _binding!!

    private val idLocale = Locale.forLanguageTag("id-ID")
    private val semuaMood = mutableListOf<MoodDto>()

    private lateinit var kalenderAdapter: KalenderAdapter
    private lateinit var catatanHariAdapter: RiwayatAdapter
    private val catatanHari = mutableListOf<MoodDto>()

    private var bulanAktif: YearMonth = YearMonth.now(MoodStats.zona)
    private var tanggalDipilih: LocalDate = MoodStats.hariIni()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInsightBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toggleInsight.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val kalender = checkedId == R.id.btnTabKalender
            binding.layoutKalender.visibility = if (kalender) View.VISIBLE else View.GONE
            binding.layoutAnalisis.visibility = if (kalender) View.GONE else View.VISIBLE
        }

        siapkanKalender()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) muatData()
    }

    private fun tampilkanStatus(pesan: String?) {
        binding.tvStatusInsight.text = pesan
        binding.tvStatusInsight.visibility = if (pesan == null) View.GONE else View.VISIBLE
    }

    private fun muatData() {
        if (!SupabaseClient.isConfigured) {
            tampilkanStatus("Supabase belum dikonfigurasi.")
            return
        }
        if (semuaMood.isEmpty()) tampilkanStatus("Memuat data...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasil = SupabaseClient.api.getMoods(
                    username = "eq.${MoodStats.usernameSaatIni(requireContext())}",
                    order = "created_at.desc"
                )
                semuaMood.clear()
                semuaMood.addAll(hasil)
                tampilkanStatus(
                    if (semuaMood.isEmpty()) "Belum ada catatan. Tulis catatan di menu Riwayat untuk melihat analisis." else null
                )
                tampilkanAnalisis()
                tampilkanKalender()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tampilkanStatus(pesanError(e))
            }
        }
    }

    // ===================== FITUR 1: ANALISIS =====================

    private fun tampilkanAnalisis() {
        val moods = semuaMood
        binding.tvTotal.text = moods.size.toString()
        binding.tvStreak.text = "${MoodStats.streak(moods)} hari"

        val perLabel = MoodStats.LABELS.associateWith { label -> moods.count { it.moodLabel == label } }
        val dominan = perLabel.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key
        binding.tvDominan.text =
            if (dominan == null) "-" else "${MoodStats.emojiLabel(dominan)} $dominan"

        tampilkanTren(moods)
        tampilkanDistribusi(perLabel, moods.size)
        tampilkanTag(moods)
        binding.tvRingkasan.text = buatRingkasan(moods)
    }

    private fun rataRataAntara(moods: List<MoodDto>, mulai: LocalDate, akhir: LocalDate): Double? {
        val skor = moods.filter { m ->
            val t = MoodStats.tanggal(m)
            t != null && !t.isBefore(mulai) && !t.isAfter(akhir)
        }.map { MoodStats.skor(it) }
        return if (skor.isEmpty()) null else skor.average()
    }

    private fun tampilkanTren(moods: List<MoodDto>) {
        val hariIni = MoodStats.hariIni()
        val titik = (6 downTo 0).map { mundur ->
            val tgl = hariIni.minusDays(mundur.toLong())
            MoodTrendView.Titik(
                labelHari = tgl.dayOfWeek.getDisplayName(TextStyle.SHORT, idLocale),
                rataRata = rataRataAntara(moods, tgl, tgl)
            )
        }
        binding.trendView.setData(titik)
    }

    private fun tampilkanDistribusi(perLabel: Map<String, Int>, total: Int) {
        val wadah = binding.containerDistribusi
        wadah.removeAllViews()
        val dp = resources.displayMetrics.density

        MoodStats.LABELS.forEach { label ->
            val jumlah = perLabel[label] ?: 0
            val persen = if (total == 0) 0 else Math.round(jumlah * 100f / total)

            val baris = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, (6 * dp).toInt(), 0, (6 * dp).toInt())
            }
            val nama = TextView(requireContext()).apply {
                text = "${MoodStats.emojiLabel(label)} $label"
                setTextColor(0xFF1E2B22.toInt())
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams((84 * dp).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            val bar = LinearProgressIndicator(requireContext()).apply {
                max = 100
                progress = persen
                setIndicatorColor(MoodStats.warnaLabel(label))
                trackColor = 0xFFEEF1EE.toInt()
                trackThickness = (10 * dp).toInt()
                trackCornerRadius = (4 * dp).toInt()
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                contentDescription = "$label: $jumlah catatan, $persen persen"
            }
            val angka = TextView(requireContext()).apply {
                text = "$jumlah ($persen%)"
                setTextColor(0xFF5C6B61.toInt())
                textSize = 12f
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams((72 * dp).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            baris.addView(nama)
            baris.addView(bar)
            baris.addView(angka)
            wadah.addView(baris)
        }
    }

    private fun tampilkanTag(moods: List<MoodDto>) {
        val hitung = moods.flatMap { MoodFormat.tagList(it.tags) }
            .groupingBy { it.lowercase().replaceFirstChar { c -> c.titlecase() } }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(6)

        binding.chipGroupTagTeratas.removeAllViews()
        hitung.forEach { (tag, jumlah) ->
            binding.chipGroupTagTeratas.addView(Chip(requireContext()).apply {
                text = "#$tag · $jumlah"
                isClickable = false
                isCheckable = false
                setTextColor(0xFF3E6B4D.toInt())
                setChipBackgroundColorResource(android.R.color.white)
                chipStrokeWidth = resources.displayMetrics.density
                setChipStrokeColorResource(R.color.tenang_gray)
            })
        }
        binding.tvTagKosong.visibility = if (hitung.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun buatRingkasan(moods: List<MoodDto>): String {
        if (moods.isEmpty()) return "Belum ada data untuk dianalisis."
        val hariIni = MoodStats.hariIni()
        val mingguIni = rataRataAntara(moods, hariIni.minusDays(6), hariIni)
        val mingguLalu = rataRataAntara(moods, hariIni.minusDays(13), hariIni.minusDays(7))

        val kalimat = StringBuilder()
        if (mingguIni == null) {
            kalimat.append("Belum ada catatan dalam 7 hari terakhir. Yuk, luangkan waktu sejenak untuk menulis.")
        } else {
            kalimat.append(
                "Rata-rata moodmu 7 hari terakhir ${MoodStats.emojiDariSkor(mingguIni)} " +
                    "%.1f dari 5".format(idLocale, mingguIni)
            )
            if (mingguLalu != null) {
                val selisih = mingguIni - mingguLalu
                kalimat.append(
                    when {
                        selisih >= 0.3 -> ", membaik dibanding minggu lalu. Pertahankan!"
                        selisih <= -0.3 -> ", menurun dibanding minggu lalu. Jangan lupa beri ruang untuk dirimu."
                        else -> ", relatif stabil dibanding minggu lalu."
                    }
                )
            } else {
                kalimat.append(".")
            }
        }

        val berat = moods.filter { m ->
            val t = MoodStats.tanggal(m)
            t != null && !t.isBefore(hariIni.minusDays(6)) && m.moodLabel in listOf("Cemas", "Sedih", "Lelah")
        }.size
        if (berat >= 3) {
            kalimat.append(" Ada $berat catatan cemas/sedih/lelah minggu ini. Kalau terasa berat, coba cek menu Bantuan.")
        }
        return kalimat.toString()
    }

    // ===================== FITUR 4: KALENDER MOOD =====================

    private fun siapkanKalender() {
        // nama hari Senin–Minggu
        val dp = resources.displayMetrics.density
        DayOfWeek.entries.forEach { hari ->
            binding.rowNamaHari.addView(TextView(requireContext()).apply {
                text = hari.getDisplayName(TextStyle.SHORT, idLocale)
                gravity = Gravity.CENTER
                textSize = 11f
                setTextColor(0xFF5C6B61.toInt())
                setPadding(0, 0, 0, (4 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
        }

        kalenderAdapter = KalenderAdapter { tanggal ->
            tanggalDipilih = tanggal
            tampilkanKalender()
        }
        binding.rvKalender.layoutManager = GridLayoutManager(requireContext(), 7)
        binding.rvKalender.adapter = kalenderAdapter

        catatanHariAdapter = RiwayatAdapter(
            catatanHari,
            onEdit = { mood -> bukaFormEdit(mood) },
            onDelete = { mood -> hapusMood(mood) },
            onFavorit = { mood -> ubahFavorit(mood) }
        )
        binding.rvCatatanHari.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCatatanHari.adapter = catatanHariAdapter

        binding.btnBulanSebelum.setOnClickListener {
            bulanAktif = bulanAktif.minusMonths(1)
            tampilkanKalender()
        }
        binding.btnBulanBerikut.setOnClickListener {
            bulanAktif = bulanAktif.plusMonths(1)
            tampilkanKalender()
        }
    }

    private fun tampilkanKalender() {
        if (_binding == null) return
        val namaBulan = bulanAktif.month.getDisplayName(TextStyle.FULL, idLocale)
            .replaceFirstChar { it.titlecase(idLocale) }
        binding.tvBulan.text = "$namaBulan ${bulanAktif.year}"

        val perTanggal = semuaMood.groupBy { MoodStats.tanggal(it) }

        val sel = mutableListOf<HariKalender>()
        val kosongAwal = bulanAktif.atDay(1).dayOfWeek.value - 1 // Senin = 0
        repeat(kosongAwal) { sel.add(HariKalender(null)) }

        for (hari in 1..bulanAktif.lengthOfMonth()) {
            val tgl = bulanAktif.atDay(hari)
            val catatan = perTanggal[tgl].orEmpty()
            if (catatan.isEmpty()) {
                sel.add(HariKalender(tgl))
            } else {
                // mood dominan hari itu; jika seri, pakai yang terbaru (data sudah urut terbaru dulu)
                val labelDominan = catatan.groupingBy { it.moodLabel }.eachCount()
                    .maxByOrNull { it.value }!!.key
                val wakil = catatan.first { it.moodLabel == labelDominan }
                sel.add(HariKalender(tgl, wakil.emoji, MoodStats.warnaLabel(labelDominan), catatan.size))
            }
        }
        kalenderAdapter.setData(sel, tanggalDipilih, MoodStats.hariIni())

        val formatJudul = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", idLocale)
        binding.tvTanggalDipilih.text = "Catatan ${tanggalDipilih.format(formatJudul)}"
        catatanHari.clear()
        catatanHari.addAll(perTanggal[tanggalDipilih].orEmpty())
        catatanHariAdapter.notifyDataSetChanged()
        binding.tvKosongHari.visibility = if (catatanHari.isEmpty()) View.VISIBLE else View.GONE
    }

    // ===================== aksi pada catatan di kalender =====================

    private fun bukaFormEdit(mood: MoodDto) {
        startActivity(Intent(requireContext(), MoodFormActivity::class.java).apply {
            putExtra(MoodFormActivity.EXTRA_ID, mood.id)
            putExtra(MoodFormActivity.EXTRA_EMOJI, mood.emoji)
            putExtra(MoodFormActivity.EXTRA_TITLE, mood.moodTitle)
            putExtra(MoodFormActivity.EXTRA_NOTE, mood.note)
            putExtra(MoodFormActivity.EXTRA_TAGS, mood.tags)
        })
    }

    private fun hapusMood(mood: MoodDto) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                SupabaseClient.api.deleteMood("eq.${mood.id}").pastikanSukses()
                muatData()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun ubahFavorit(mood: MoodDto) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                SupabaseClient.api.setFavorit("eq.${mood.id}", FavoritRequest(!mood.isFavorite))
                    .pastikanSukses()
                val idx = semuaMood.indexOfFirst { it.id == mood.id }
                if (idx >= 0) semuaMood[idx] = mood.copy(isFavorite = !mood.isFavorite)
                tampilkanKalender()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(requireContext(), pesanError(e), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        binding.rvKalender.adapter = null
        binding.rvCatatanHari.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
