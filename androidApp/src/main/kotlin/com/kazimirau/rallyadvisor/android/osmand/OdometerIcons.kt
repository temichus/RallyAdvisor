package com.kazimirau.rallyadvisor.android.osmand

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/**
 * The "ODO 1" and "ODO 2" badges on the OsmAnd widgets. They are drawn here, kept as PNG files in the cache and handed
 * to OsmAnd as content URIs it may only read. OsmAnd keeps an icon by its URI, so a new look needs a new [VERSION].
 * An OsmAnd that cannot read them shows the icon named in the widget instead.
 */
internal class OdometerIcons(context: Context) {
    private val context = context.applicationContext
    private val uris = mutableMapOf<Int, Uri?>()

    /** The badge of odometer [number] (1 or 2), drawn on first use; null if it could not be written. */
    fun uri(number: Int): Uri? = uris.getOrPut(number) { write(number) }

    /** Lets OsmAnd package [pack] read the badges. The grant lasts until the phone restarts or the app is removed. */
    fun grantTo(pack: String) {
        for (number in listOf(1, 2)) {
            val uri = uri(number) ?: continue
            context.grantUriPermission(pack, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun write(number: Int): Uri? = try {
        val dir = File(context.cacheDir, DIR).apply { mkdirs() }
        val file = File(dir, "odo${number}_v$VERSION.png")
        if (!file.exists()) {
            val bitmap = draw(number)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, file)
    } catch (e: IOException) {
        Log.w(TAG, "badge $number not written", e)
        null
    } catch (e: IllegalArgumentException) {
        Log.w(TAG, "badge $number not shared", e)
        null
    }

    /** A dark rounded badge with a light rim, readable on OsmAnd's day and night widgets: "ODO" above a large digit. */
    private fun draw(number: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rim = 4f
        val box = RectF(rim / 2, rim / 2, SIZE - rim / 2, SIZE - rim / 2)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BADGE }
        canvas.drawRoundRect(box, RADIUS, RADIUS, fill)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rim
            color = RIM
        }
        canvas.drawRoundRect(box, RADIUS, RADIUS, stroke)
        val bold = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bold
            textSize = SIZE * 0.30f
            textAlign = Paint.Align.CENTER
            color = ACCENT
        }
        canvas.drawText("ODO", SIZE / 2f, SIZE * 0.36f, small)
        val large = Paint(small).apply {
            textSize = SIZE * 0.56f
            color = Color.WHITE
        }
        canvas.drawText(number.toString(), SIZE / 2f, SIZE * 0.86f, large)
        return bitmap
    }

    private companion object {
        const val TAG = "OsmandWidgets"
        const val DIR = "osmand_icons"
        const val AUTHORITY_SUFFIX = ".osmandicons"
        const val VERSION = 1
        const val SIZE = 96
        const val RADIUS = 18f
        val BADGE = Color.rgb(0x1B, 0x24, 0x27)
        val RIM = Color.rgb(0x90, 0xA4, 0xAE)
        val ACCENT = Color.rgb(0x5F, 0xD3, 0xA6)
    }
}
