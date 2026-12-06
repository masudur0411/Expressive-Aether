package com.expressiveaether.app.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.expressiveaether.app.R
import com.expressiveaether.app.data.TemperatureUnit
import com.expressiveaether.app.data.WeatherCondition
import com.expressiveaether.app.data.WeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Expressive Aether — weather share card.
 *
 * Renders a branded 1080x1350 card for the current weather with plain
 * Canvas APIs (deterministic everywhere, no Compose capture quirks) and
 * shares it through the Android share sheet via the app's FileProvider.
 */
object WeatherShareCardRenderer {
    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val PADDING = 72f

    fun render(context: Context, weather: WeatherData, unit: TemperatureUnit): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val (topColor, bottomColor) = paletteFor(weather.condition, weather.isDay)
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, HEIGHT.toFloat(),
                topColor, bottomColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        val font = loadFont(context)
        val white = Color.WHITE

        // --- Branding row: app icon + wordmark ---
        val iconSize = 132
        drawAppIcon(context, canvas, PADDING, PADDING, iconSize)
        val wordmarkPaint = textPaint(font, 46f, white, bold = true)
        canvas.drawText(
            "Expressive Aether",
            PADDING + iconSize + 28f,
            PADDING + iconSize / 2f + 16f,
            wordmarkPaint
        )

        // --- City + date ---
        val cityName = weather.city.nameEn.ifBlank { weather.city.name }
        val cityPaint = textPaint(font, 70f, white, bold = true)
        canvas.drawText(cityName, PADDING, 430f, cityPaint)
        val dateText = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(Date())
        val datePaint = textPaint(font, 38f, white, bold = false).apply { alpha = 220 }
        canvas.drawText(dateText, PADDING, 492f, datePaint)

        // --- Big temperature ---
        val tempText = "${unit.convert(weather.currentTempC)}°"
        val tempPaint = textPaint(font, 300f, white, bold = true)
        canvas.drawText(tempText, PADDING - 8f, 800f, tempPaint)

        // --- Condition (with the app's condition icon) ---
        val conditionName = weather.conditionName.ifBlank { weather.condition.label }
        val conditionPaint = textPaint(font, 58f, white, bold = true)
        val iconRes = WeatherIconHelper.getConditionDrawable(weather.condition, weather.isDay)
        val iconDrawable = ContextCompat.getDrawable(context, iconRes)
        if (iconDrawable != null) {
            val size = 76
            iconDrawable.setTint(white)
            iconDrawable.setBounds(PADDING.toInt(), 852, (PADDING + size).toInt(), 852 + size)
            iconDrawable.draw(canvas)
            canvas.drawText(conditionName, PADDING + size + 24f, 852f + 58f, conditionPaint)
        } else {
            canvas.drawText(conditionName, PADDING, 910f, conditionPaint)
        }

        // --- High / low / feels like ---
        val detailText = "H ${unit.convert(weather.maxTempC)}°  ·  L ${unit.convert(weather.minTempC)}°" +
            "  ·  Feels like ${unit.convert(weather.feelsLikeC)}°"
        val detailPaint = textPaint(font, 44f, white, bold = false).apply { alpha = 235 }
        canvas.drawText(detailText, PADDING, 1010f, detailPaint)

        // --- Footer ---
        val footerPaint = textPaint(font, 34f, white, bold = false).apply { alpha = 200 }
        canvas.drawText("Expressive Aether", PADDING, HEIGHT - 64f, footerPaint)
        val sourceText = "Data: Open-Meteo"
        val sourceWidth = footerPaint.measureText(sourceText)
        canvas.drawText(sourceText, WIDTH - PADDING - sourceWidth, HEIGHT - 64f, footerPaint)

        return bitmap
    }

    private fun paletteFor(condition: WeatherCondition, isDay: Boolean): Pair<Int, Int> {
        if (!isDay) return Color.rgb(11, 16, 38) to Color.rgb(35, 48, 92)
        return when (condition) {
            WeatherCondition.CLEAR, WeatherCondition.FEW_CLOUDS ->
                Color.rgb(38, 110, 200) to Color.rgb(110, 178, 240)
            WeatherCondition.RAIN, WeatherCondition.HEAVY_RAIN, WeatherCondition.THUNDERSTORM ->
                Color.rgb(43, 62, 86) to Color.rgb(84, 116, 148)
            WeatherCondition.SNOW ->
                Color.rgb(84, 112, 140) to Color.rgb(140, 168, 196)
            WeatherCondition.FOG ->
                Color.rgb(84, 96, 110) to Color.rgb(140, 152, 166)
            WeatherCondition.CLOUDY ->
                Color.rgb(70, 92, 122) to Color.rgb(120, 148, 182)
        }
    }

    private fun loadFont(context: Context): Typeface? =
        try {
            ResourcesCompat.getFont(context, R.font.google_sans_flex)
        } catch (e: Exception) {
            null
        }

    private fun textPaint(font: Typeface?, sizePx: Float, color: Int, bold: Boolean): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sizePx
            typeface = when {
                font != null && bold -> Typeface.create(font, Typeface.BOLD)
                font != null -> font
                bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                else -> Typeface.DEFAULT
            }
            setShadowLayer(6f, 0f, 3f, Color.argb(70, 0, 0, 0))
        }

    private fun drawAppIcon(context: Context, canvas: Canvas, x: Float, y: Float, size: Int) {
        val drawable: Drawable? = try {
            context.packageManager.getApplicationIcon(context.applicationInfo)
        } catch (e: Exception) {
            null
        }
        if (drawable == null) return
        val iconBitmap = drawable.toBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rounded = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rCanvas = Canvas(rounded)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        rCanvas.drawRoundRect(rect, size * 0.24f, size * 0.24f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        rCanvas.drawBitmap(iconBitmap, 0f, 0f, paint)
        canvas.drawBitmap(rounded, x, y, null)
    }
}

/** Builds the share card off the main thread and opens the share sheet. */
object WeatherShare {
    suspend fun share(context: Context, weather: WeatherData, unit: TemperatureUnit) {
        val uri = withContext(Dispatchers.IO) {
            val bitmap = WeatherShareCardRenderer.render(context, weather, unit)
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            val file = File(dir, "weather-share.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val cityName = weather.city.nameEn.ifBlank { weather.city.name }
        val conditionName = weather.conditionName.ifBlank { weather.condition.label }
        val text = "$cityName: ${unit.convert(weather.currentTempC)}${unit.symbol}, " +
            "$conditionName — via Expressive Aether"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share weather").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(chooser)
        }
    }
}
