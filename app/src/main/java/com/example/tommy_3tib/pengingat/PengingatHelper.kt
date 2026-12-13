package com.example.tommy_3tib.pengingat

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.example.tommy_3tib.MainActivity
import com.example.tommy_3tib.MoodFormActivity
import com.example.tommy_3tib.R
import java.util.Calendar

/**
 * Fitur 3: Notifikasi Pengingat Harian.
 * Disimpan di SharedPreferences "pengingat_pref" (aktif, jam, menit).
 * Memakai AlarmManager.setWindow (tidak butuh izin exact alarm); setelah notifikasi
 * muncul, PengingatReceiver menjadwalkan ulang untuk hari berikutnya.
 */
object PengingatHelper {

    private const val PREF = "pengingat_pref"
    private const val CHANNEL_ID = "pengingat_harian"
    private const val NOTIF_ID = 1001
    private const val REQ_ALARM = 2001
    private const val JENDELA_MS = 10 * 60 * 1000L // toleransi 10 menit

    private val pesan = listOf(
        "Sudahkah kamu menulis jurnal hari ini? Luangkan 2 menit untuk dirimu. 🌿",
        "Bagaimana perasaanmu hari ini? Yuk catat di TenangKu.",
        "Tarik napas sejenak, lalu tuliskan satu hal yang kamu rasakan hari ini.",
        "Hari ini mungkin melelahkan. Menulis bisa membantu menenangkan pikiran."
    )

    fun isAktif(context: Context) = prefs(context).getBoolean("aktif", false)
    fun jam(context: Context) = prefs(context).getInt("jam", 20)
    fun menit(context: Context) = prefs(context).getInt("menit", 0)

    fun simpan(context: Context, aktif: Boolean, jam: Int, menit: Int) {
        prefs(context).edit {
            putBoolean("aktif", aktif)
            putInt("jam", jam)
            putInt("menit", menit)
        }
        if (aktif) jadwalkan(context) else batalkan(context)
    }

    /** Menjadwalkan alarm berikutnya (hari ini bila jamnya belum lewat, jika tidak besok). */
    fun jadwalkan(context: Context) {
        if (!isAktif(context)) return
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, jam(context))
            set(Calendar.MINUTE, menit(context))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        val am = context.getSystemService(AlarmManager::class.java)
        am.setWindow(AlarmManager.RTC_WAKEUP, target.timeInMillis, JENDELA_MS, alarmIntent(context))
    }

    fun batalkan(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context))
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQ_ALARM,
            Intent(context, PengingatReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun bisaTampilkanNotifikasi(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun buatChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, "Pengingat Harian", NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Pengingat untuk menulis jurnal mood setiap hari" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Menampilkan notifikasi; ketuk untuk langsung membuka form catatan baru. */
    fun tampilkan(context: Context) {
        if (!bisaTampilkanNotifikasi(context)) return
        buatChannel(context)

        val bukaForm = TaskStackBuilder.create(context)
            .addNextIntent(Intent(context, MainActivity::class.java))
            .addNextIntent(Intent(context, MoodFormActivity::class.java))
            .getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifikasi)
            .setContentTitle("Waktunya journaling ✍️")
            .setContentText(pesan.random())
            .setStyle(NotificationCompat.BigTextStyle())
            .setContentIntent(bukaForm)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID, notif)
        } catch (e: SecurityException) {
            // izin notifikasi dicabut pengguna
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
}
