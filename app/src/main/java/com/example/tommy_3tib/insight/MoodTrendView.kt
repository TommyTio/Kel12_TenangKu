package com.example.tommy_3tib.insight

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import com.example.tommy_3tib.data.MoodStats

/**
 * Grafik batang sederhana: rata-rata skor mood (1–5) per hari selama 7 hari terakhir.
 * Satu seri, satu warna, emoji di atas batang sebagai label nilai, garis putus-putus = netral (3).
 */
class MoodTrendView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Titik(val labelHari: String, val rataRata: Double?)

    private var data: List<Titik> = emptyList()
    private val dp = resources.displayMetrics.density

    private fun sp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    private val paintBatang = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2F8A57.toInt() }
    private val paintKosong = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFDDE3DE.toInt() }
    private val paintGaris = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE3E8E2.toInt()
        strokeWidth = 1 * dp
        style = Paint.Style.STROKE
    }
    private val paintNetral = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFB9C4BC.toInt()
        strokeWidth = 1 * dp
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(4 * dp, 4 * dp), 0f)
    }
    private val paintTeks = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5C6B61.toInt()
        textSize = sp(11f)
        textAlign = Paint.Align.CENTER
    }
    private val paintEmoji = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(14f)
        textAlign = Paint.Align.CENTER
    }

    fun setData(titik: List<Titik>) {
        data = titik
        contentDescription = titik.joinToString(", ") {
            if (it.rataRata == null) "${it.labelHari}: tidak ada catatan"
            else "${it.labelHari}: skor %.1f dari 5".format(it.rataRata)
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val atas = 24 * dp            // ruang untuk emoji
        val bawah = height - 22 * dp  // ruang untuk nama hari
        val tinggiArea = bawah - atas
        val lebarSlot = width.toFloat() / data.size
        val lebarBatang = (lebarSlot * 0.42f).coerceAtMost(28 * dp)
        val radius = 4 * dp

        // garis dasar & garis netral (skor 3)
        canvas.drawLine(0f, bawah, width.toFloat(), bawah, paintGaris)
        val yNetral = bawah - tinggiArea * (3f / 5f)
        canvas.drawLine(0f, yNetral, width.toFloat(), yNetral, paintNetral)

        data.forEachIndexed { i, titik ->
            val cx = lebarSlot * i + lebarSlot / 2
            val kiri = cx - lebarBatang / 2
            val kanan = cx + lebarBatang / 2

            val nilai = titik.rataRata
            if (nilai == null) {
                canvas.drawRoundRect(RectF(kiri, bawah - 4 * dp, kanan, bawah), 2 * dp, 2 * dp, paintKosong)
            } else {
                val yAtas = bawah - tinggiArea * (nilai.toFloat() / 5f)
                // ujung atas membulat, bawah rata di garis dasar
                val path = Path().apply {
                    addRoundRect(
                        RectF(kiri, yAtas, kanan, bawah),
                        floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f),
                        Path.Direction.CW
                    )
                }
                canvas.drawPath(path, paintBatang)
                canvas.drawText(MoodStats.emojiDariSkor(nilai), cx, yAtas - 6 * dp, paintEmoji)
            }
            canvas.drawText(titik.labelHari, cx, height - 6 * dp, paintTeks)
        }
    }
}
