package com.example.tommy_3tib

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import com.example.tommy_3tib.databinding.FragmentBerandafragmentBinding
import com.example.tommy_3tib.jelajah.JelajahActivity
import com.example.tommy_3tib.pengingat.PengingatHelper
import com.example.tommy_3tib.tutorial.TutorialActivity
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat

class BerandaFragment : Fragment() {

    private var _binding: FragmentBerandafragmentBinding? = null
    private val binding get() = _binding!!

    /** Fitur 3: minta izin notifikasi (Android 13+) sebelum mengaktifkan pengingat. */
    private val izinNotifikasi = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan ->
        if (diizinkan) {
            aturPengingat(true)
        } else {
            setSwitchTanpaListener(false)
            Toast.makeText(
                requireContext(),
                "Izin notifikasi ditolak. Aktifkan lewat Pengaturan aplikasi.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val listenerSwitch = CompoundButton.OnCheckedChangeListener { _, aktif ->
        if (aktif && !PengingatHelper.bisaTampilkanNotifikasi(requireContext()) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            izinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            aturPengingat(aktif)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBerandafragmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val username = sharedPref.getString("username", "Pengguna")
        binding.tvNama.text = "Bagaimana kabarmu hari ini, $username?"

        binding.cardJelajah.setOnClickListener {
            startActivity(Intent(requireContext(), JelajahActivity::class.java))
        }

        siapkanPengingat()

        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.beranda_toolbar_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_tutorial -> {
                        startActivity(Intent(requireContext(), TutorialActivity::class.java))
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    // ===================== Fitur 3: Pengingat Harian =====================

    private fun siapkanPengingat() {
        val ctx = requireContext()
        setSwitchTanpaListener(PengingatHelper.isAktif(ctx) && PengingatHelper.bisaTampilkanNotifikasi(ctx))
        perbaruiTeksJam()

        binding.areaJamPengingat.setOnClickListener { pilihJam() }
        binding.btnTesNotifikasi.setOnClickListener {
            if (PengingatHelper.bisaTampilkanNotifikasi(ctx)) {
                PengingatHelper.tampilkan(ctx)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                izinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setSwitchTanpaListener(aktif: Boolean) {
        binding.switchPengingat.setOnCheckedChangeListener(null)
        binding.switchPengingat.isChecked = aktif
        binding.switchPengingat.setOnCheckedChangeListener(listenerSwitch)
    }

    private fun aturPengingat(aktif: Boolean) {
        val ctx = requireContext()
        PengingatHelper.simpan(ctx, aktif, PengingatHelper.jam(ctx), PengingatHelper.menit(ctx))
        setSwitchTanpaListener(aktif)
        perbaruiTeksJam()
        Toast.makeText(
            ctx,
            if (aktif) "Pengingat aktif setiap hari pukul ${teksJam()}" else "Pengingat dimatikan",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun pilihJam() {
        val ctx = requireContext()
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(PengingatHelper.jam(ctx))
            .setMinute(PengingatHelper.menit(ctx))
            .setTitleText("Jam pengingat harian")
            .build()
        picker.addOnPositiveButtonClickListener {
            PengingatHelper.simpan(ctx, PengingatHelper.isAktif(ctx), picker.hour, picker.minute)
            perbaruiTeksJam()
        }
        picker.show(childFragmentManager, "jam_pengingat")
    }

    private fun teksJam(): String {
        val ctx = requireContext()
        return "%02d:%02d".format(PengingatHelper.jam(ctx), PengingatHelper.menit(ctx))
    }

    private fun perbaruiTeksJam() {
        val aktif = binding.switchPengingat.isChecked
        binding.tvJamPengingat.text = if (aktif) {
            "Setiap hari pukul ${teksJam()} • ketuk untuk ubah jam"
        } else {
            "Nonaktif • jam ${teksJam()} (ketuk untuk ubah)"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
