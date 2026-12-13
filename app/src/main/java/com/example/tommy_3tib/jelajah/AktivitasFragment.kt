package com.example.tommy_3tib.jelajah

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.tommy_3tib.databinding.FragmentAktivitasBinding
import com.example.tommy_3tib.network.SupabaseClient
import com.example.tommy_3tib.network.pesanError
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class AktivitasFragment : Fragment() {

    private var _binding: FragmentAktivitasBinding? = null
    private val binding get() = _binding!!

    private val aktivitasList = mutableListOf<AktivitasModel>()
    private lateinit var aktivitasAdapter: AktivitasAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAktivitasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        aktivitasAdapter = AktivitasAdapter(aktivitasList) { selectedItem ->
            Toast.makeText(
                requireContext(),
                "${selectedItem.name} (${selectedItem.category}): ${selectedItem.description}",
                Toast.LENGTH_LONG
            ).show()
        }

        binding.rvAktivitas.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = aktivitasAdapter
        }

        muatAktivitas()
    }

    private fun tampilkanStatus(pesan: String?) {
        binding.tvStatus.text = pesan
        binding.tvStatus.visibility = if (pesan == null) View.GONE else View.VISIBLE
    }

    private fun muatAktivitas() {
        if (!SupabaseClient.isConfigured) {
            tampilkanStatus("Supabase belum dikonfigurasi. Isi SUPABASE_URL dan SUPABASE_KEY di local.properties.")
            return
        }
        tampilkanStatus("Memuat aktivitas...")

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasil = SupabaseClient.api.getAktivitas("id.asc")

                aktivitasList.clear()
                aktivitasList.addAll(
                    hasil.map {
                        AktivitasModel(it.name, it.duration, it.imageUrl, it.category, it.description)
                    }
                )
                aktivitasAdapter.notifyDataSetChanged()

                tampilkanStatus(
                    if (aktivitasList.isEmpty()) "Belum ada data aktivitas di Supabase." else null
                )
                (activity as? JelajahActivity)?.perbaruiBadgeAktivitas(aktivitasList.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tampilkanStatus(pesanError(e))
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}