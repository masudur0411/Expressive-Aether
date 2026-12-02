package com.expressiveaether.app.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.BmdBulletin
import com.expressiveaether.app.data.BmdWarningRepository
import com.expressiveaether.app.data.BmdWarningState
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.components.DetailScaffold
import com.expressiveaether.app.ui.components.formatBulletinDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Bulletin PDFs are rendered at this width (px); height follows the page. */
private const val PDF_RENDER_WIDTH_PX = 1240

/** At most this many pages of each bulletin are rendered in-app. */
private const val PDF_MAX_PAGES = 3

/**
 * BMD Warnings detail screen — the current warning bulletins of the
 * Bangladesh Meteorological Department, shown as BMD's own PDF documents
 * rendered in-app (never retyped or summarised), each with a link back
 * to the BMD warning page it came from. All text is English: the BMD
 * Warnings feature is English-only.
 */
@Composable
fun BmdWarningDetailScreen(
    state: BmdWarningState?,
    weather: WeatherData?,
    city: City,
    language: AppLanguage,
    weatherAdaptiveThemeEnabled: Boolean = true,
    themePreset: ThemePreset = ThemePreset.WEATHER,
    themeMode: ThemeMode = ThemeMode.WEATHER,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    DetailScaffold(
        title = "BMD Warnings",
        city = city,
        weather = weather,
        language = language,
        weatherAdaptiveThemeEnabled = weatherAdaptiveThemeEnabled,
        themePreset = themePreset,
        themeMode = themeMode,
        onBack = onBack,
        modifier = modifier
    ) {
        when (val current = state) {
            null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Checking BMD warning bulletins…",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is BmdWarningState.Unavailable -> {
                BmdInfoCard {
                    Text(
                        text = "Bulletins unavailable",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "The BMD warning pages could not be loaded. Check your connection and try again.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text("Retry") }
                }
            }

            is BmdWarningState.Quiet -> {
                BmdInfoCard {
                    Text(
                        text = "✅ No current warning bulletin",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "BMD has published no warning bulletin dated within the last 3 days. " +
                            "Warnings appear here as soon as BMD issues them — riverport and marine " +
                            "warnings, port signals, special weather bulletins and severe-weather warnings.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "BMD · checked ${formatLocalTime(current.checkedAtMillis)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is BmdWarningState.BulletinsPresent -> {
                BmdInfoCard {
                    val count = current.bulletins.size
                    val bulletinWord = if (count == 1) "bulletin" else "bulletins"
                    Text(
                        text = "⚠️ $count current BMD $bulletinWord",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Top bulletin: ${current.top.title}, dated " +
                            "${formatBulletinDate(current.top.dateEpochDay)}. " +
                            "Each bulletin below is BMD's own document, shown exactly as published.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "BMD · checked ${formatLocalTime(current.checkedAtMillis)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                current.bulletins.forEach { bulletin ->
                    Spacer(modifier = Modifier.height(14.dp))
                    BulletinCard(bulletin)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        BmdAttributionCard()
    }
}

@Composable
private fun BulletinCard(bulletin: BmdBulletin) {
    val context = LocalContext.current
    BmdInfoCard {
        Text(
            text = bulletin.title,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Dated ${formatBulletinDate(bulletin.dateEpochDay)} · BMD",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        BulletinPdfPages(pdfUrl = bulletin.pdfUrl)
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(bulletin.pageUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            ) {
                Text("Open on BMD website")
            }
        }
    }
}

/**
 * Downloads BMD's bulletin PDF and renders its first pages as images.
 * When the download or render fails, nothing is drawn — the "Open on
 * BMD website" row in the parent card remains the way to read it.
 */
@Composable
private fun BulletinPdfPages(pdfUrl: String) {
    val context = LocalContext.current
    var bitmaps by remember(pdfUrl) { mutableStateOf<List<Bitmap>?>(null) }
    var failed by remember(pdfUrl) { mutableStateOf(false) }

    LaunchedEffect(pdfUrl) {
        val rendered = withContext(Dispatchers.IO) {
            renderBulletinPdf(context, pdfUrl)
        }
        if (rendered == null) {
            failed = true
        } else {
            bitmaps = rendered
        }
    }
    DisposableEffect(pdfUrl) {
        onDispose {
            bitmaps?.forEach { runCatching { it.recycle() } }
        }
    }

    when {
        failed -> Unit
        bitmaps == null -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "Loading bulletin…",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        else -> {
            Column(modifier = Modifier.fillMaxWidth()) {
                bitmaps!!.forEachIndexed { index, bitmap ->
                    if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "BMD bulletin page ${index + 1}",
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth
                    )
                }
            }
        }
    }
}

/** Renders up to [PDF_MAX_PAGES] pages of the PDF at [pdfUrl]; null on
 *  any failure (download, corrupt file, renderer error). */
private suspend fun renderBulletinPdf(context: Context, pdfUrl: String): List<Bitmap>? {
    val bytes = BmdWarningRepository.fetchPdfBytes(pdfUrl) ?: return null
    val file = File(context.cacheDir, "bmd_bulletin_${pdfUrl.hashCode()}.pdf")
    return try {
        file.writeBytes(bytes)
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                val pageCount = minOf(PDF_MAX_PAGES, renderer.pageCount)
                val pages = mutableListOf<Bitmap>()
                for (i in 0 until pageCount) {
                    // Page is closed by hand: it only implements
                    // AutoCloseable from API 35, and the app runs on 24+.
                    val page = renderer.openPage(i)
                    try {
                        val width = PDF_RENDER_WIDTH_PX
                        val height = (width.toDouble() * page.height / page.width)
                            .toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(
                            width, height, Bitmap.Config.ARGB_8888
                        )
                        // Bulletins are white documents; paint white first so
                        // they stay readable on dark themes too.
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(
                            bitmap, null, null,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                        )
                        pages.add(bitmap)
                    } finally {
                        page.close()
                    }
                }
                pages
            }
        }
    } catch (_: Exception) {
        null
    } finally {
        runCatching { file.delete() }
    }
}

@Composable
private fun BmdAttributionCard() {
    BmdInfoCard {
        Text(
            text = "About this data",
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Bulletins by the Bangladesh Meteorological Department (BMD), Government of Bangladesh. " +
                "BMD is the official weather authority for Bangladesh. The bulletins shown here are BMD's " +
                "own documents, displayed unmodified; the in-app view renders the first pages of each PDF, " +
                "and the full document is always one tap away on the BMD website.",
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BmdInfoCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            content = content
        )
    }
}

private fun formatLocalTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))
