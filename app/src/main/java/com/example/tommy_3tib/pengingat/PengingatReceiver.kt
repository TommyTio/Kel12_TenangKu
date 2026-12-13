package com.example.tommy_3tib.pengingat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Dipanggil AlarmManager pada jam pengingat: tampilkan notifikasi lalu jadwalkan untuk besok. */
class PengingatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PengingatHelper.tampilkan(context)
        PengingatHelper.jadwalkan(context)
    }
}

/** Alarm hilang saat HP di-restart, jadi jadwalkan ulang setelah booting. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            PengingatHelper.jadwalkan(context)
        }
    }
}
