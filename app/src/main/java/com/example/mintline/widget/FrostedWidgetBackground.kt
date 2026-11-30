package com.example.mintline.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.RectF

/** Blur small crest silhouettes, then enlarge them into a soft, tinted glass surface. */
internal fun frostedBackground(home: Bitmap?, away: Bitmap?): Bitmap {
    val tiny = Bitmap.createBitmap(32, 20, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(tiny)
    canvas.drawColor(Color.rgb(73, 99, 105))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = 165 }
    home?.let { canvas.drawBitmap(it, null, RectF(-5f, 0f, 20f, 25f), paint) }
    away?.let { canvas.drawBitmap(it, null, RectF(14f, -4f, 39f, 21f), paint) }
    val pixels = IntArray(640); tiny.getPixels(pixels, 0, 32, 0, 0, 32, 20)
    repeat(4) {
        val copy = pixels.copyOf()
        for (y in 0 until 20) for (x in 0 until 32) {
            var r = 0; var g = 0; var b = 0; var n = 0
            for (dy in -2..2) for (dx in -2..2) {
                val c = copy[(y + dy).coerceIn(0, 19) * 32 + (x + dx).coerceIn(0, 31)]
                r += Color.red(c); g += Color.green(c); b += Color.blue(c); n++
            }
            pixels[y * 32 + x] = Color.rgb(r / n, g / n, b / n)
        }
    }
    tiny.setPixels(pixels, 0, 32, 0, 0, 32, 20)
    val result = Bitmap.createScaledBitmap(tiny, 300, 180, true)
    val overlay = Canvas(result)
    paint.alpha = 255
    paint.shader = LinearGradient(0f, 0f, 300f, 180f, intArrayOf(0x4499B4BB, 0x66536572, 0x88404D59.toInt()), null, Shader.TileMode.CLAMP)
    overlay.drawRect(0f, 0f, 300f, 180f, paint)
    return result
}
