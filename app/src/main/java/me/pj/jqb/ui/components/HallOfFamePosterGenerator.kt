package me.pj.jqb.ui.components

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import me.pj.jqb.AppInfo
import me.pj.jqb.R
import me.pj.jqb.data.db.AppInterceptStat
import me.pj.jqb.ui.FavoriteOffenderStat
import me.pj.jqb.ui.MainActivity
import me.pj.jqb.ui.VendorInterceptStat
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PosterGenerationResult(
    val bitmap: Bitmap,
    val savedUri: Uri?,
    val titleText: String,
    val fileName: String
)

private data class PosterPalette(
    val bgStart: Int,
    val bgMid: Int,
    val bgEnd: Int,
    val cardBg: Int,
    val cardStroke: Int,
    val frameStroke: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val accentPrimary: Int,
    val accentSecondary: Int,
    val accentDanger: Int,
    val barTrack: Int,
    val isLight: Boolean
)

object HallOfFamePosterGenerator {

    private const val POSTER_CHANNEL_ID = "clipbait_periodic_poster"
    private const val POSTER_NOTIFICATION_ID = 3088

    private fun paletteFor(themeStyle: String): PosterPalette = when (themeStyle) {
        "editorial_light" -> PosterPalette(
            bgStart = Color.parseColor("#F8F7F3"),
            bgMid = Color.parseColor("#F2F1EB"),
            bgEnd = Color.parseColor("#ECEAE2"),
            cardBg = Color.parseColor("#FFFFFF"),
            cardStroke = Color.parseColor("#DFDCD2"),
            frameStroke = Color.parseColor("#D5D1C5"),
            textPrimary = Color.parseColor("#16191D"),
            textSecondary = Color.parseColor("#5C646E"),
            accentPrimary = Color.parseColor("#006B5B"),
            accentSecondary = Color.parseColor("#B86B00"),
            accentDanger = Color.parseColor("#C62828"),
            barTrack = Color.parseColor("#E6E3DA"),
            isLight = true
        )
        "crimson_gold" -> PosterPalette(
            bgStart = Color.parseColor("#160E10"),
            bgMid = Color.parseColor("#211216"),
            bgEnd = Color.parseColor("#110A0C"),
            cardBg = Color.parseColor("#24161A"),
            cardStroke = Color.parseColor("#47262E"),
            frameStroke = Color.parseColor("#3D1E26"),
            textPrimary = Color.parseColor("#FFF6F0"),
            textSecondary = Color.parseColor("#C5A5AA"),
            accentPrimary = Color.parseColor("#FFB300"),
            accentSecondary = Color.parseColor("#FF7043"),
            accentDanger = Color.parseColor("#FF5252"),
            barTrack = Color.parseColor("#382127"),
            isLight = false
        )
        "obsidian" -> PosterPalette(
            bgStart = Color.parseColor("#050608"),
            bgMid = Color.parseColor("#0B0E14"),
            bgEnd = Color.parseColor("#040507"),
            cardBg = Color.parseColor("#12161F"),
            cardStroke = Color.parseColor("#242C3D"),
            frameStroke = Color.parseColor("#1E2533"),
            textPrimary = Color.parseColor("#F2F6FF"),
            textSecondary = Color.parseColor("#8D99AE"),
            accentPrimary = Color.parseColor("#00E5FF"),
            accentSecondary = Color.parseColor("#7C4DFF"),
            accentDanger = Color.parseColor("#FF5370"),
            barTrack = Color.parseColor("#1D2433"),
            isLight = false
        )
        else -> PosterPalette( // emerald
            bgStart = Color.parseColor("#0A1613"),
            bgMid = Color.parseColor("#0F231E"),
            bgEnd = Color.parseColor("#08120F"),
            cardBg = Color.parseColor("#152B25"),
            cardStroke = Color.parseColor("#254A40"),
            frameStroke = Color.parseColor("#1B3830"),
            textPrimary = Color.parseColor("#ECFFF9"),
            textSecondary = Color.parseColor("#8FB5AA"),
            accentPrimary = Color.parseColor("#6FF7D4"),
            accentSecondary = Color.parseColor("#FFD580"),
            accentDanger = Color.parseColor("#FF8E80"),
            barTrack = Color.parseColor("#1F3F36"),
            isLight = false
        )
    }

    fun generateAndNotify(
        context: Context,
        offenders: List<AppInterceptStat>,
        totalCount: Int,
        periodStyle: String, // "month" | "year"
        intervalDays: Int,
        isEn: Boolean,
        postNotification: Boolean = true,
        layoutStyle: String = "classic", // "classic" | "split_dual" | "vendor_grid" | "minimal_card"
        themeStyle: String = "emerald", // "emerald" | "editorial_light" | "crimson_gold" | "obsidian"
        vendors: List<VendorInterceptStat> = emptyList(),
        favorites: List<FavoriteOffenderStat> = emptyList()
    ): PosterGenerationResult {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val useYearly = periodStyle == "year" || intervalDays >= 180

        val titleText = if (isEn) {
            if (useYearly) "$year Yearly Standings" else String.format(Locale.US, "%d-%02d Monthly Standings", year, month)
        } else {
            if (useYearly) "${year}年度 剪贴板积分榜" else "${year}年${month}月 剪贴板积分榜"
        }

        val subtitleText = if (isEn) {
            val cycleStr = if (intervalDays <= 0) "All-Time" else "Last ${intervalDays}d"
            "ClipBait Standings · $cycleStr"
        } else {
            val cycleStr = if (intervalDays <= 0) "累计统计" else "最近 ${intervalDays} 天周期"
            "ClipBait 积分榜 · $cycleStr"
        }

        val palette = paletteFor(themeStyle)
        val bitmap = when (layoutStyle) {
            "split_dual" -> renderSplitDualPoster(context, titleText, subtitleText, offenders, vendors, favorites, totalCount, isEn, palette)
            "vendor_grid" -> renderVendorGridPoster(context, titleText, subtitleText, offenders, vendors, totalCount, isEn, palette)
            "minimal_card" -> renderMinimalCardPoster(context, titleText, subtitleText, offenders, vendors, totalCount, isEn, palette)
            else -> renderClassicPoster(context, titleText, subtitleText, offenders, totalCount, isEn, palette)
        }

        val timeSuffix = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "ClipBait_${layoutStyle}_${if (useYearly) "${year}_Y" else "${year}_${month}M"}_$timeSuffix.png"
        val savedUri = saveBitmapToGallery(context, bitmap, fileName)

        if (postNotification) {
            postPosterNotification(
                context = context,
                bitmap = bitmap,
                savedUri = savedUri,
                titleText = titleText,
                totalCount = totalCount,
                topAppName = offenders.firstOrNull()?.appName,
                isEn = isEn
            )
        }

        return PosterGenerationResult(
            bitmap = bitmap,
            savedUri = savedUri,
            titleText = titleText,
            fileName = fileName
        )
    }

    /**
     * Layout 1: Classic vertical standings with KPI cards and app rows.
     */
    private fun renderClassicPoster(
        context: Context,
        titleText: String,
        subtitleText: String,
        offenders: List<AppInterceptStat>,
        totalCount: Int,
        isEn: Boolean,
        p: PosterPalette
    ): Bitmap {
        val width = 1080
        val shown = offenders.take(10)
        val rowCount = shown.size.coerceAtLeast(1)
        val height = (680 + rowCount * 140).coerceAtLeast(1240)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawPosterBackground(canvas, width, height, p)
        drawHeader(canvas, context, width, titleText, subtitleText, isEn, p)

        // 3 KPI Cards
        val kpiTop = 268f
        val kpiBottom = 420f
        val gap = 22f
        val cardW = (width - 144f - gap * 2f) / 3f
        val kpis = listOf(
            Triple(if (isEn) "TOTAL" else "累计拦截", "$totalCount", p.accentPrimary),
            Triple(if (isEn) "APPS" else "上榜应用", "${shown.size}", p.accentSecondary),
            Triple(if (isEn) "#1 APP" else "榜首应用", ellipsizeText(shown.firstOrNull()?.appName ?: "-", 7), p.accentDanger)
        )
        kpis.forEachIndexed { i, (label, value, accent) ->
            val left = 72f + i * (cardW + gap)
            drawKpiBox(canvas, RectF(left, kpiTop, left + cardW, kpiBottom), label, value, accent, p)
        }

        // App Rows
        val maxHits = (shown.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
        var y = 468f
        shown.forEachIndexed { idx, stat ->
            drawAppRow(
                canvas = canvas,
                context = context,
                rect = RectF(72f, y, width - 72f, y + 118f),
                rank = idx + 1,
                stat = stat,
                maxHits = maxHits,
                isEn = isEn,
                p = p
            )
            y += 136f
        }

        drawFooter(canvas, width, height, isEn, p)
        return bitmap
    }

    /**
     * Layout 2: Split Dual-Column Dashboard (1440 x 1140)
     * Left column: App Standings | Right column: Vendor Standings (or Obsessed Board if preferred)
     */
    private fun renderSplitDualPoster(
        context: Context,
        titleText: String,
        subtitleText: String,
        offenders: List<AppInterceptStat>,
        vendors: List<VendorInterceptStat>,
        favorites: List<FavoriteOffenderStat>,
        totalCount: Int,
        isEn: Boolean,
        p: PosterPalette
    ): Bitmap {
        val width = 1440
        val height = 1160
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawPosterBackground(canvas, width, height, p)
        drawHeader(canvas, context, width, titleText, "$subtitleText · Total $totalCount", isEn, p)

        val colGap = 32f
        val leftX = 72f
        val colW = (width - 144f - colGap) / 2f
        val rightX = leftX + colW + colGap
        val topY = 264f
        val bottomY = height - 110f

        // Left Panel: Apps Standings
        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val leftRect = RectF(leftX, topY, leftX + colW, bottomY)
        drawSectionCard(canvas, leftRect, if (isEn) "TOP APPS" else "应用积分榜", p)

        val appsShown = offenders.take(6)
        val maxApp = (appsShown.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
        var ay = topY + 76f
        appsShown.forEachIndexed { idx, stat ->
            drawAppRow(
                canvas = canvas,
                context = context,
                rect = RectF(leftX + 20f, ay, leftX + colW - 20f, ay + 104f),
                rank = idx + 1,
                stat = stat,
                maxHits = maxApp,
                isEn = isEn,
                p = p,
                compact = true
            )
            ay += 116f
        }

        // Right Panel: Vendor Standings (top) + Obsessed (if available)
        val rightRect = RectF(rightX, topY, rightX + colW, bottomY)
        val showFavoritesOnRight = favorites.isNotEmpty() && vendors.size <= 3
        val rightTitle = when {
            showFavoritesOnRight -> if (isEn) "MOST OBSESSED" else "最爱读取榜"
            else -> if (isEn) "TOP VENDORS" else "厂商积分榜"
        }
        drawSectionCard(canvas, rightRect, rightTitle, p)

        if (showFavoritesOnRight) {
            val favShown = favorites.take(6)
            val maxFav = (favShown.maxOfOrNull { it.favoriteScore } ?: 1).coerceAtLeast(1)
            var fy = topY + 76f
            favShown.forEachIndexed { idx, fav ->
                drawAppRow(
                    canvas = canvas,
                    context = context,
                    rect = RectF(rightX + 20f, fy, rightX + colW - 20f, fy + 104f),
                    rank = idx + 1,
                    stat = AppInterceptStat(fav.packageName, fav.appName, fav.favoriteScore),
                    maxHits = maxFav,
                    isEn = isEn,
                    p = p,
                    compact = true,
                    subOverride = fav.scoreDetail
                )
                fy += 116f
            }
        } else {
            val vendorsShown = vendors.take(6)
            val maxV = (vendorsShown.maxOfOrNull { it.totalCount } ?: 1).coerceAtLeast(1)
            var vy = topY + 76f
            vendorsShown.forEachIndexed { idx, v ->
                drawVendorRow(
                    canvas = canvas,
                    context = context,
                    rect = RectF(rightX + 20f, vy, rightX + colW - 20f, vy + 104f),
                    rank = idx + 1,
                    vendor = v,
                    maxHits = maxV,
                    isEn = isEn,
                    p = p
                )
                vy += 116f
            }
        }

        panelPaint.reset()
        drawFooter(canvas, width, height, isEn, p)
        return bitmap
    }

    /**
     * Layout 3: Vendor Logo Matrix (1080 x 1460)
     * Top: Ranked Vendor Logo Grid (3x2 or 2x3 tiles) | Bottom: Top Apps summary strip
     */
    private fun renderVendorGridPoster(
        context: Context,
        titleText: String,
        subtitleText: String,
        offenders: List<AppInterceptStat>,
        vendors: List<VendorInterceptStat>,
        totalCount: Int,
        isEn: Boolean,
        p: PosterPalette
    ): Bitmap {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawPosterBackground(canvas, width, height, p)
        drawHeader(canvas, context, width, titleText, "$subtitleText · Total $totalCount", isEn, p)

        // Section Label
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accentPrimary
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(if (isEn) "VENDOR RANKINGS" else "厂商按序矩阵", 72f, 290f, labelPaint)

        // 3 columns x 2 rows Vendor Logo Cards
        val gridVendors = vendors.take(6)
        val cols = 3
        val gap = 22f
        val tileW = (width - 144f - gap * (cols - 1)) / cols
        val tileH = 260f
        val gridTop = 314f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        gridVendors.forEachIndexed { idx, v ->
            val col = idx % cols
            val row = idx / cols
            val left = 72f + col * (tileW + gap)
            val top = gridTop + row * (tileH + gap)
            val rect = RectF(left, top, left + tileW, top + tileH)

            paint.color = p.cardBg
            canvas.drawRoundRect(rect, 28f, 28f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = if (idx == 0) p.accentDanger else p.cardStroke
            canvas.drawRoundRect(rect, 28f, 28f, paint)
            paint.style = Paint.Style.FILL

            // Rank pill top-left
            textPaint.apply {
                color = if (idx == 0) p.accentDanger else p.accentSecondary
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("#${idx + 1}", left + 22f, top + 40f, textPaint)

            // Centered Vendor Logo (rounded square, clean Fit framing!)
            val logoSize = 96f
            val logoLeft = left + (tileW - logoSize) / 2f
            val logoTop = top + 48f
            drawVendorLogoOnCanvas(canvas, context, v.vendorId, v.badgeLetter, RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize), p)

            // Vendor Name centered
            textPaint.apply {
                color = p.textPrimary
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(ellipsizeText(v.vendorName, 8), left + tileW / 2f, top + 186f, textPaint)

            // Hit count centered
            textPaint.apply {
                color = if (idx == 0) p.accentDanger else p.accentPrimary
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(if (isEn) "${v.totalCount} hits" else "${v.totalCount} 次", left + tileW / 2f, top + 226f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
        }

        // Bottom: Top 3 Apps Strip
        val appsTop = gridTop + 2 * (tileH + gap) + 28f
        canvas.drawText(if (isEn) "TOP OFFENDING APPS" else "头号应用榜", 72f, appsTop, labelPaint)
        val topApps = offenders.take(3)
        val maxApp = (topApps.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
        var ay = appsTop + 22f
        topApps.forEachIndexed { idx, stat ->
            drawAppRow(
                canvas = canvas,
                context = context,
                rect = RectF(72f, ay, width - 72f, ay + 114f),
                rank = idx + 1,
                stat = stat,
                maxHits = maxApp,
                isEn = isEn,
                p = p
            )
            ay += 130f
        }

        drawFooter(canvas, width, height, isEn, p)
        return bitmap
    }

    /**
     * Layout 4: Minimal Square Social Share Card (1080 x 1080)
     */
    private fun renderMinimalCardPoster(
        context: Context,
        titleText: String,
        subtitleText: String,
        offenders: List<AppInterceptStat>,
        vendors: List<VendorInterceptStat>,
        totalCount: Int,
        isEn: Boolean,
        p: PosterPalette
    ): Bitmap {
        val size = 1080
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawPosterBackground(canvas, size, size, p)
        drawHeader(canvas, context, size, titleText, subtitleText, isEn, p)

        // Giant Hero Metric Card
        val heroRect = RectF(72f, 260f, size - 72f, 470f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg }
        canvas.drawRoundRect(heroRect, 34f, 34f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = p.accentPrimary
        canvas.drawRoundRect(heroRect, 34f, 34f, paint)
        paint.style = Paint.Style.FILL

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(if (isEn) "CLIPBOARD INTERCEPTS BLOCKED / SPOOFED" else "累计拦截剪贴板窥探", 112f, 318f, tp)
        tp.apply {
            color = p.accentPrimary
            textSize = 96f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$totalCount", 112f, 428f, tp)

        // Bottom Split: Top 3 Apps (Left) + Top 3 Vendors (Right)
        val colGap = 24f
        val colW = (size - 144f - colGap) / 2f
        val topY = 504f
        val botY = size - 110f

        drawSectionCard(canvas, RectF(72f, topY, 72f + colW, botY), if (isEn) "TOP 3 APPS" else "前三应用", p)
        drawSectionCard(canvas, RectF(72f + colW + colGap, topY, size - 72f, botY), if (isEn) "TOP 3 VENDORS" else "前三厂商", p)

        val maxA = (offenders.take(3).maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
        var ay = topY + 72f
        offenders.take(3).forEachIndexed { idx, stat ->
            drawAppRow(canvas, context, RectF(90f, ay, 72f + colW - 18f, ay + 112f), idx + 1, stat, maxA, isEn, p, compact = true)
            ay += 124f
        }

        val maxV = (vendors.take(3).maxOfOrNull { it.totalCount } ?: 1).coerceAtLeast(1)
        var vy = topY + 72f
        vendors.take(3).forEachIndexed { idx, v ->
            drawVendorRow(canvas, context, RectF(72f + colW + colGap + 18f, vy, size - 90f, vy + 112f), idx + 1, v, maxV, isEn, p)
            vy += 124f
        }

        drawFooter(canvas, size, size, isEn, p)
        return bitmap
    }

    private fun drawPosterBackground(canvas: Canvas, width: Int, height: Int, p: PosterPalette) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(p.bgStart, p.bgMid, p.bgEnd),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = p.frameStroke
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 40f, 40f, paint)
    }

    private fun drawHeader(
        canvas: Canvas,
        context: Context,
        width: Int,
        titleText: String,
        subtitleText: String,
        isEn: Boolean,
        p: PosterPalette
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val logoSize = 96
        val logoRect = RectF(72f, 72f, 72f + logoSize, 72f + logoSize)
        val selfLogo = loadSelfLogoBitmap(context, logoSize)
        if (selfLogo != null) {
            val sc = canvas.save()
            val clip = Path().apply { addRoundRect(logoRect, 24f, 24f, Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawBitmap(selfLogo, 72f, 72f, null)
            canvas.restoreToCount(sc)
        } else {
            paint.color = p.cardBg
            canvas.drawRoundRect(logoRect, 24f, 24f, paint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = p.accentPrimary
        canvas.drawRoundRect(logoRect, 24f, 24f, paint)
        paint.style = Paint.Style.FILL

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accentPrimary
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(if (isEn) "CLIPBAIT STANDINGS" else "CLIPBAIT 剪贴板战报", 190f, 104f, tp)

        tp.apply {
            color = p.textPrimary
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(titleText, 190f, 158f, tp)

        val nowStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        tp.apply {
            color = p.textSecondary
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText("$subtitleText · $nowStr", 72f, 220f, tp)
    }

    private fun drawKpiBox(canvas: Canvas, rect: RectF, label: String, value: String, accent: Int, p: PosterPalette) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg }
        canvas.drawRoundRect(rect, 26f, 26f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = p.cardStroke
        canvas.drawRoundRect(rect, 26f, 26f, paint)

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(label, rect.left + 24f, rect.top + 48f, tp)
        tp.apply {
            color = accent
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(value, rect.left + 24f, rect.top + 114f, tp)
    }

    private fun drawSectionCard(canvas: Canvas, rect: RectF, title: String, p: PosterPalette) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.cardBg }
        canvas.drawRoundRect(rect, 30f, 30f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = p.cardStroke
        canvas.drawRoundRect(rect, 30f, 30f, paint)

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.accentPrimary
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title, rect.left + 24f, rect.top + 48f, tp)
    }

    private fun drawAppRow(
        canvas: Canvas,
        context: Context,
        rect: RectF,
        rank: Int,
        stat: AppInterceptStat,
        maxHits: Int,
        isEn: Boolean,
        p: PosterPalette,
        compact: Boolean = false,
        subOverride: String? = null
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (!compact) {
            paint.color = p.cardBg
            canvas.drawRoundRect(rect, 24f, 24f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            paint.color = if (rank == 1) p.accentDanger else p.cardStroke
            canvas.drawRoundRect(rect, 24f, 24f, paint)
            paint.style = Paint.Style.FILL
        }

        val iconSize = if (compact) 58 else 68
        val iconLeft = rect.left + 22f
        val iconTop = rect.top + (rect.height() - iconSize) / 2f
        val iconRect = RectF(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
        val iconBmp = loadAppIconBitmap(context, stat.packageName, iconSize)
        if (iconBmp != null) {
            val sc = canvas.save()
            val clip = Path().apply { addRoundRect(iconRect, 14f, 14f, Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawBitmap(iconBmp, iconLeft, iconTop, null)
            canvas.restoreToCount(sc)
        }

        val textLeft = iconRect.right + 18f
        val textRight = rect.right - 22f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            textSize = if (compact) 26f else 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("#$rank ${ellipsizeText(stat.appName, if (compact) 9 else 14)}", textLeft, rect.top + 42f, tp)

        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (rank == 1) p.accentDanger else p.accentPrimary
            textSize = if (compact) 26f else 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(if (isEn) "${stat.count}" else "${stat.count}次", textRight, rect.top + 42f, scorePaint)

        if (!subOverride.isNullOrBlank()) {
            tp.apply {
                color = p.textSecondary
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            canvas.drawText(ellipsizeText(subOverride, 24), textLeft, rect.top + 68f, tp)
        }

        val barTop = rect.bottom - 26f
        val barH = 10f
        val barTrack = RectF(textLeft, barTop, textRight, barTop + barH)
        paint.color = p.barTrack
        canvas.drawRoundRect(barTrack, 5f, 5f, paint)

        val ratio = (stat.count.toFloat() / maxHits.toFloat()).coerceIn(0.08f, 1f)
        paint.color = if (rank == 1) p.accentDanger else p.accentPrimary
        canvas.drawRoundRect(RectF(textLeft, barTop, textLeft + (textRight - textLeft) * ratio, barTop + barH), 5f, 5f, paint)
    }

    private fun drawVendorRow(
        canvas: Canvas,
        context: Context,
        rect: RectF,
        rank: Int,
        vendor: VendorInterceptStat,
        maxHits: Int,
        isEn: Boolean,
        p: PosterPalette
    ) {
        val iconSize = 58f
        val iconLeft = rect.left + 16f
        val iconTop = rect.top + (rect.height() - iconSize) / 2f
        drawVendorLogoOnCanvas(
            canvas,
            context,
            vendor.vendorId,
            vendor.badgeLetter,
            RectF(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize),
            p
        )

        val textLeft = iconLeft + iconSize + 16f
        val textRight = rect.right - 16f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("#$rank ${ellipsizeText(vendor.vendorName, 9)}", textLeft, rect.top + 42f, tp)

        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (rank == 1) p.accentDanger else p.accentSecondary
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(if (isEn) "${vendor.totalCount}" else "${vendor.totalCount}次", textRight, rect.top + 42f, scorePaint)

        val barTop = rect.bottom - 26f
        val barH = 10f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.barTrack }
        canvas.drawRoundRect(RectF(textLeft, barTop, textRight, barTop + barH), 5f, 5f, paint)

        val ratio = (vendor.totalCount.toFloat() / maxHits.toFloat()).coerceIn(0.08f, 1f)
        paint.color = if (rank == 1) p.accentDanger else p.accentSecondary
        canvas.drawRoundRect(RectF(textLeft, barTop, textLeft + (textRight - textLeft) * ratio, barTop + barH), 5f, 5f, paint)
    }

    private fun drawVendorLogoOnCanvas(
        canvas: Canvas,
        context: Context,
        vendorId: String,
        badgeLetter: String,
        rect: RectF,
        p: PosterPalette
    ) {
        val radius = rect.width() * 0.26f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val bmp = VendorIconCache.loadRawBitmap(context, vendorId)
        if (bmp != null) {
            val sc = canvas.save()
            val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawBitmap(bmp, null, rect, paint)
            canvas.restoreToCount(sc)
        } else {
            paint.color = p.barTrack
            canvas.drawRoundRect(rect, radius, radius, paint)
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.accentPrimary
                textSize = rect.width() * 0.44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val fm = tp.fontMetrics
            val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(badgeLetter, rect.centerX(), baseline, tp)
        }
    }

    private fun drawFooter(canvas: Canvas, width: Int, height: Int, isEn: Boolean, p: PosterPalette) {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(
            if (isEn) "Generated by ${AppInfo.APP_NAME} v${AppInfo.VERSION_NAME} · ${AppInfo.SOURCE_URL}"
            else "由 ${AppInfo.APP_NAME} v${AppInfo.VERSION_NAME} 本地生成 · 开源剪贴板防火墙",
            72f,
            height - 62f,
            tp
        )
    }

    private fun ellipsizeText(text: String, maxChars: Int): String {
        if (text.length <= maxChars) return text
        return text.take(maxChars - 1) + "…"
    }

    private fun loadSelfLogoBitmap(context: Context, sizePx: Int): Bitmap? {
        return try {
            val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
                ?: context.packageManager.getApplicationIcon(context.packageName)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(c)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadAppIconBitmap(context: Context, packageName: String, sizePx: Int): Bitmap? {
        return try {
            val drawable: Drawable = context.packageManager.getApplicationIcon(packageName)
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
            } else {
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(c)
                bmp
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Uri? {
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ClipBait")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val uri = resolver.insert(collection, values) ?: return null
            var out: OutputStream? = null
            try {
                out = resolver.openOutputStream(uri)
                if (out != null) {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                }
            } finally {
                out?.close()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
            uri
        } catch (_: Throwable) {
            null
        }
    }

    private fun postPosterNotification(
        context: Context,
        bitmap: Bitmap,
        savedUri: Uri?,
        titleText: String,
        totalCount: Int,
        topAppName: String?,
        isEn: Boolean
    ) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    POSTER_CHANNEL_ID,
                    if (isEn) "Periodic Hall of Fame Poster" else "光荣榜积分榜战报图",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = if (isEn) {
                        "Sends your generated Clipboard Standings poster image"
                    } else {
                        "推送生成的剪贴板积分榜战报图片"
                    }
                }
                nm.createNotificationChannel(channel)
            }

            val viewIntent = if (savedUri != null) {
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(savedUri, "image/png")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }

            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
            val contentPendingIntent = PendingIntent.getActivity(context, 3088, viewIntent, pendingFlags)

            val summary = if (isEn) {
                val topStr = if (!topAppName.isNullOrBlank()) " · #1: $topAppName" else ""
                "Total caught: $totalCount$topStr (Saved to Pictures/ClipBait)"
            } else {
                val topStr = if (!topAppName.isNullOrBlank()) " · 榜首：$topAppName" else ""
                "累计拦截 $totalCount 次$topStr（已存至 Pictures/ClipBait）"
            }

            val notification = NotificationCompat.Builder(context, POSTER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_clipbait)
                .setContentTitle(if (isEn) "$titleText Ready" else "$titleText 已生成")
                .setContentText(summary)
                .setLargeIcon(bitmap)
                .setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .bigLargeIcon(null as Bitmap?)
                        .setSummaryText(summary)
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            nm.notify(POSTER_NOTIFICATION_ID, notification)
        } catch (_: Throwable) {
        }
    }
}
