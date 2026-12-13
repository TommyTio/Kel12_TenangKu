package com.example.tommy_3tib.perawatan

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.tommy_3tib.databinding.ItemPerawatanBinding
import com.example.tommy_3tib.network.PerawatanDto

class PerawatanAdapter(
    private val items: List<PerawatanDto>,
    private val hariIni: () -> String,
    private val onCentang: (PerawatanDto, Boolean) -> Unit,
    private val onHapus: (PerawatanDto) -> Unit
) : RecyclerView.Adapter<PerawatanAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemPerawatanBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemPerawatanBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val selesai = item.terakhirSelesai == hariIni()

        with(holder.binding) {
            tvNamaAktivitas.text = item.namaAktivitas
            tvKategoriAktivitas.text = item.kategori
            tvNamaAktivitas.paintFlags = if (selesai) {
                tvNamaAktivitas.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                tvNamaAktivitas.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            // lepas listener dulu agar tidak terpanggil saat view di-recycle
            cbSelesai.setOnCheckedChangeListener(null)
            cbSelesai.isChecked = selesai
            cbSelesai.contentDescription = "Tandai ${item.namaAktivitas} selesai"
            cbSelesai.setOnCheckedChangeListener { _, checked -> onCentang(item, checked) }
            root.setOnClickListener { cbSelesai.toggle() }

            btnHapusPerawatan.setOnClickListener { onHapus(item) }
        }
    }

    override fun getItemCount(): Int = items.size
}
