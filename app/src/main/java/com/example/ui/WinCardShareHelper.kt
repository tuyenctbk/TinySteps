package com.example.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.CelebrationSummary
import com.example.data.WinRecordEntity
import com.example.ui.theme.PebbleHoney
import com.example.ui.theme.PebbleOlive
import com.example.ui.theme.PebbleRose
import com.example.ui.theme.PebbleSage
import com.example.ui.theme.PebbleTerracotta
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class WinCardPayload(
    val idKey: String,
    val taskTitle: String,
    val completedSteps: Int,
    val totalSteps: Int,
    val focusedSeconds: Int,
    val moodTag: String = "",
    val energyLabel: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

fun WinRecordEntity.toWinCardPayload(): WinCardPayload = WinCardPayload(
    idKey = "win_$id",
    taskTitle = taskTitle,
    completedSteps = completedSteps,
    totalSteps = totalSteps,
    focusedSeconds = focusedSeconds,
    moodTag = moodTag,
    energyLabel = energyLevelName,
    timestampMillis = timestampMillis
)

fun CelebrationSummary.toWinCardPayload(): WinCardPayload = WinCardPayload(
    idKey = "cel_${recordedWinId ?: System.currentTimeMillis()}",
    taskTitle = taskTitle,
    completedSteps = completedSteps,
    totalSteps = totalSteps,
    focusedSeconds = focusedSeconds,
    moodTag = selectedMood.orEmpty(),
    energyLabel = energyLabel,
    timestampMillis = System.currentTimeMillis()
)

data class WinCardColors(
    val background: Int,
    val surface: Int,
    val primary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val tertiaryContainer: Int,
    val onTertiaryContainer: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outlineVariant: Int
)

fun ColorScheme.toWinCardColors(): WinCardColors = WinCardColors(
    background = background.toArgb(),
    surface = surface.toArgb(),
    primary = primary.toArgb(),
    primaryContainer = primaryContainer.toArgb(),
    onPrimaryContainer = onPrimaryContainer.toArgb(),
    tertiaryContainer = tertiaryContainer.toArgb(),
    onTertiaryContainer = onTertiaryContainer.toArgb(),
    onSurface = onSurface.toArgb(),
    onSurfaceVariant = onSurfaceVariant.toArgb(),
    outlineVariant = outlineVariant.toArgb()
)

object WinCardShareHelper {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350
    private const val MAX_CACHED_CARDS = 6

    suspend fun shareWinCard(
        context: Context,
        payload: WinCardPayload,
        colors: WinCardColors
    ): Result<Unit> = runCatching {
        val pngFile = withContext(Dispatchers.IO) {
            val bitmap = renderWinCardBitmap(payload, colors)
            try {
                writeBitmapToCache(context, payload.idKey, bitmap)
            } finally {
                bitmap.recycle()
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pngFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "A quiet win today: ${payload.taskTitle} (${payload.completedSteps} tiny steps). Zero streaks, zero guilt."
            )
            clipData = ClipData.newRawUri("TinySteps Win Card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share calm win card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    internal fun renderWinCardBitmap(payload: WinCardPayload, colors: WinCardColors): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Soft botanical gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                CARD_WIDTH.toFloat(),
                CARD_HEIGHT.toFloat(),
                colors.background,
                blendColor(colors.background, colors.primaryContainer, 0.42f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Ambient soft corner washes
        drawSoftHalo(canvas, 140f, 150f, 290f, PebbleHoney.toArgb(), 34)
        drawSoftHalo(canvas, 940f, 1180f, 340f, PebbleSage.toArgb(), 34)
        drawSoftHalo(canvas, 960f, 210f, 190f, PebbleRose.toArgb(), 26)

        // Main rounded sanctuary card
        val cardRect = RectF(72f, 92f, CARD_WIDTH - 72f, CARD_HEIGHT - 92f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.surface }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.outlineVariant
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

        // Decorative calm pebble cluster artwork
        val clusterY = 264f
        val cx = CARD_WIDTH / 2f
        drawSoftHalo(canvas, cx, clusterY, 124f, PebbleHoney.toArgb(), 52)
        drawPebble(canvas, cx - 66f, clusterY + 26f, 60f, 44f, -12f, PebbleSage.toArgb())
        drawPebble(canvas, cx + 62f, clusterY + 18f, 52f, 40f, 14f, PebbleTerracotta.toArgb())
        drawPebble(canvas, cx + 4f, clusterY - 38f, 44f, 35f, -6f, PebbleHoney.toArgb())
        drawPebble(canvas, cx - 18f, clusterY + 58f, 28f, 20f, 8f, PebbleOlive.toArgb())
        drawPebble(canvas, cx + 96f, clusterY - 34f, 16f, 14f, 16f, PebbleRose.toArgb())

        // Eyebrow label
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            textSize = 25f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("TINYSTEPS  •  A QUIET WIN", cx, 444f, eyebrowPaint)

        // Task title (wrapped cleanly with StaticLayout, max 2 lines so lower stats & mood never collide with footer)
        val cleanTitle = payload.taskTitle.trim().ifBlank { "A small step forward" }
        val titleTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurface
            textSize = if (cleanTitle.length > 36) 48f else 56f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val titleWidth = (cardRect.width() - 140f).toInt()
        val titleLayout = StaticLayout.Builder
            .obtain(cleanTitle, 0, cleanTitle.length, titleTextPaint, titleWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(8f, 1.0f)
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        val titleTop = 486f
        canvas.save()
        canvas.translate(cx - titleWidth / 2f, titleTop)
        titleLayout.draw(canvas)
        canvas.restore()

        val maxPillWidth = cardRect.width() - 120f

        // Gentle completion badge (never streak-based)
        val totalSafe = payload.totalSteps.coerceAtLeast(1)
        val isFull = payload.completedSteps >= totalSafe
        val pct = ((payload.completedSteps.toFloat() / totalSafe) * 100).toInt().coerceIn(1, 100)
        val badgeText = if (isFull) "Every tiny step counted" else "Banked $pct% — partial wins count"
        val badgeY = titleTop + titleLayout.height + 54f
        drawPill(
            canvas = canvas,
            centerX = cx,
            centerY = badgeY,
            text = badgeText,
            bgColor = if (isFull) colors.primaryContainer else colors.tertiaryContainer,
            textColor = if (isFull) colors.onPrimaryContainer else colors.onTertiaryContainer,
            textSize = 27f,
            horizontalPadding = 34f,
            verticalPadding = 16f,
            bold = true,
            maxWidth = maxPillWidth
        )

        // Stats container row (pebbles & calm focus minutes)
        val focusMinutes = (payload.focusedSeconds / 60).coerceAtLeast(if (payload.focusedSeconds > 0) 1 else 0)
        val statsTop = badgeY + 68f
        val statsRect = RectF(cardRect.left + 84f, statsTop, cardRect.right - 84f, statsTop + 164f)
        val statsBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blendColor(colors.surface, colors.primaryContainer, 0.25f)
        }
        canvas.drawRoundRect(statsRect, 34f, 34f, statsBgPaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.outlineVariant
            strokeWidth = 2f
        }
        canvas.drawLine(cx, statsRect.top + 32f, cx, statsRect.bottom - 32f, dividerPaint)

        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            textSize = 52f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurfaceVariant
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val leftStatX = (statsRect.left + cx) / 2f
        val rightStatX = (cx + statsRect.right) / 2f
        canvas.drawText("+${payload.completedSteps}", leftStatX, statsRect.top + 84f, statValuePaint)
        canvas.drawText(
            if (payload.completedSteps == 1) "tiny pebble" else "tiny pebbles",
            leftStatX,
            statsRect.top + 126f,
            statLabelPaint
        )
        canvas.drawText("${focusMinutes}m", rightStatX, statsRect.top + 84f, statValuePaint)
        canvas.drawText("calm focus", rightStatX, statsRect.top + 126f, statLabelPaint)

        // Optional mood chip
        var metaY = statsRect.bottom + 62f
        if (payload.moodTag.isNotBlank()) {
            drawPill(
                canvas = canvas,
                centerX = cx,
                centerY = metaY,
                text = "Feeling: ${payload.moodTag}",
                bgColor = colors.primaryContainer,
                textColor = colors.onPrimaryContainer,
                textSize = 25f,
                horizontalPadding = 30f,
                verticalPadding = 13f,
                bold = false,
                maxWidth = maxPillWidth
            )
            metaY += 68f
        }

        // Date and optional energy label (clamped safely above footer)
        val footerY = cardRect.bottom - 52f
        val safeMetaY = minOf(metaY + 8f, footerY - 54f)
        val dateText = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(payload.timestampMillis))
        val metaLine = if (payload.energyLabel.isNotBlank()) {
            "$dateText  •  ${payload.energyLabel} energy"
        } else {
            dateText
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurfaceVariant
            textSize = 25f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(metaLine, cx, safeMetaY, metaPaint)

        // Zero-pressure footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.onSurfaceVariant
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        }
        canvas.drawText(
            "Zero streaks. Zero guilt. One calm step at a time.",
            cx,
            footerY,
            footerPaint
        )

        return bitmap
    }

    private fun drawSoftHalo(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun drawPebble(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        angleDegrees: Float,
        color: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.save()
        canvas.rotate(angleDegrees, cx, cy)
        canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), paint)
        canvas.restore()
    }

    private fun drawPill(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        text: String,
        bgColor: Int,
        textColor: Int,
        textSize: Float,
        horizontalPadding: Float,
        verticalPadding: Float,
        bold: Boolean,
        maxWidth: Float
    ) {
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(
                Typeface.SANS_SERIF,
                if (bold) Typeface.BOLD else Typeface.NORMAL
            )
        }
        val availableTextWidth = (maxWidth - horizontalPadding * 2f).coerceAtLeast(120f)
        val ellipsized = TextUtils.ellipsize(text, textPaint, availableTextWidth, TextUtils.TruncateAt.END).toString()
        val textWidth = textPaint.measureText(ellipsized).coerceAtMost(availableTextWidth)
        val halfW = textWidth / 2f + horizontalPadding
        val halfH = (textSize / 2f) + verticalPadding
        val rect = RectF(centerX - halfW, centerY - halfH, centerX + halfW, centerY + halfH)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(rect, halfH, halfH, bgPaint)
        val fm = textPaint.fontMetrics
        val textBaseline = centerY - (fm.ascent + fm.descent) / 2f
        canvas.drawText(ellipsized, centerX, textBaseline, textPaint)
    }

    private fun blendColor(base: Int, tint: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (((base shr 16) and 0xFF) * inv + ((tint shr 16) and 0xFF) * ratio).toInt().coerceIn(0, 255)
        val g = (((base shr 8) and 0xFF) * inv + ((tint shr 8) and 0xFF) * ratio).toInt().coerceIn(0, 255)
        val b = ((base and 0xFF) * inv + (tint and 0xFF) * ratio).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun writeBitmapToCache(context: Context, idKey: String, bitmap: Bitmap): File {
        val dir = File(context.cacheDir, "shared_wins").apply { mkdirs() }
        // Prune older cached cards so storage stays tiny
        dir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(MAX_CACHED_CARDS - 1)
            ?.forEach { runCatching { it.delete() } }

        val safeName = idKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(dir, "tinysteps_$safeName.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        return outFile
    }
}
