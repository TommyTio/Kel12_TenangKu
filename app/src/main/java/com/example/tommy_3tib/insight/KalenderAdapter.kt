package com.example.tommy_3tib.insight

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.example.tommy_3tib.databinding.ItemKalenderHariBinding
import java.time.LocalDate

/** Satu sel kalender. tanggal = null untuk sel kosong sebelum tanggal 1. */
data class HariKalender(
    val tanggal: LocalDate?,
    val emoji: String? = null,
    val warna: Int? = null,
    val jumlah: Int = 0
)

class KalenderAdapter(
    private val onPilih: (LocalDate) -> Unit
) : RecyclerView.Adapter<KalenderAdapter.HariViewHolder>() {

    private val items = mutableListOf<HariKalender>()
    private var dipilih: LocalDate? = null
    private var hariIni: LocalDate = LocalDate.now()

    class HariViewHolder(val binding: ItemKalenderHariBinding) :
        RecyclerView.ViewHolder(binding.root)

    fun setData(hari: List<HariKalender>, tanggalDipilih: LocalDate?, today: LocalDate) {
        items.clear()
        items.addAll(hari)
        dipilih = tanggalDipilih
        hariIni = today
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HariViewHolder =
        HariViewHolder(ItemKalenderHariBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: HariViewHolder, position: Int) {
        val hari = items[position]
        val b = holder.binding
        val tanggal = hari.tanggal

        if (tanggal == null) {
            b.root.visibility = View.INVISIBLE
            b.root.setOnClickListener(null)
            return
        }
        b.root.visibility = View.VISIBLE

        val dp = b.root.resources.displayMetrics.density
        b.tvTanggalHari.text = tanggal.dayOfMonth.toString()
        b.tvTanggalHari.setTypeface(null, if (tanggal == hariIni) Typeface.BOLD else Typeface.NORMAL)
        b.tvEmojiHari.text = hari.emoji ?: ""

        val latar = GradientDrawable().apply {
            cornerRadius = 10 * dp
            setColor(
                if (hari.warna != null) ColorUtils.setAlphaComponent(hari.warna, 0x38)
                else 0xFFF2F4F1.toInt()
            )
            when {
                tanggal == dipilih -> setStroke((2 * dp).toInt(), 0xFF3E6B4D.toInt())
                tanggal == hariIni -> setStroke((1 * dp).toInt(), 0xFF8A9A8F.toInt())
            }
        }
        b.cellHari.background = latar

        b.root.contentDescription = buildString {
            append("Tanggal ${tanggal.dayOfMonth}")
            if (hari.jumlah > 0) append(", ${hari.jumlah} catatan") else append(", tidak ada catatan")
        }
        b.root.setOnClickListener { onPilih(tanggal) }
    }

    override fun getItemCount(): Int = items.size
}
