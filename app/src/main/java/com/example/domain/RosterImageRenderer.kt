package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.DefaultRosterData
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class ExportImageFormat(val ext: String, val label: String, val mime: String) {
    PNG("png", "PNG (Sharpest)", "image/png"),
    JPEG("jpg", "JPG (Smaller Size)", "image/jpeg"),
    WEBP("webp", "WebP (Modern)", "image/webp")
}

data class ExportDayState(
    val dim: Boolean = false,
    val highlight: String = "" // "", "match", "date"
)

data class ExportCardModel(
    val staff: StaffRow,
    val dayStates: List<ExportDayState>
)

data class ExportPayload(
    val title: String,
    val subtitle: String,
    val cards: List<ExportCardModel>
)

object RosterImageRenderer {

    private data class CanvasPalette(val bg: Int, val border: Int, val text: Int)

    private fun shiftCanvasPalette(valCode: String): CanvasPalette {
        return when (valCode.trim()) {
            "7AM" -> CanvasPalette(0xFF237A4B.toInt(), 0xFF237A4B.toInt(), 0xFFF3F5F8.toInt())
            "8AM" -> CanvasPalette(0xFF2277A8.toInt(), 0xFF2277A8.toInt(), 0xFFF3F5F8.toInt())
            "9AM" -> CanvasPalette(0xFF2C54A3.toInt(), 0xFF2C54A3.toInt(), 0xFFF3F5F8.toInt())
            "10AM" -> CanvasPalette(0xFF4B469C.toInt(), 0xFF4B469C.toInt(), 0xFFF3F5F8.toInt())
            "11AM" -> CanvasPalette(0xFFCA5B2B.toInt(), 0xFFCA5B2B.toInt(), 0xFFF3F5F8.toInt())
            "Biz" -> CanvasPalette(0xFF4B3812.toInt(), 0xFFC99B3B.toInt(), 0xFFFCE2A6.toInt())
            "PH" -> CanvasPalette(0xFFC43154.toInt(), 0xFFC43154.toInt(), 0xFFFAFAFA.toInt())
            "WFH", "T" -> CanvasPalette(0xFF1D7A72.toInt(), 0xFF1D7A72.toInt(), 0xFFFAFAFA.toInt())
            "ML", "MC" -> CanvasPalette(0xFF7D42A6.toInt(), 0xFF7D42A6.toInt(), 0xFFFAFAFA.toInt())
            else -> if (RosterLogic.isLeaveCode(valCode)) {
                CanvasPalette(0xFFC2353B.toInt(), 0xFFC2353B.toInt(), 0xFFFAFAFA.toInt())
            } else {
                CanvasPalette(0xFF2E2E36.toInt(), 0xFF464652.toInt(), 0xFFB8B8C2.toInt())
            }
        }
    }

    fun renderBitmap(
        context: Context,
        snapshot: RosterSnapshot,
        payload: ExportPayload,
        columnPreference: Int?, // null = Auto, 1, 2, 3
        includeLegend: Boolean
    ): Bitmap {
        val baseTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
        val semiBoldTypeface = Typeface.create(baseTypeface, Typeface.NORMAL)

        val cards = payload.cards
        val count = cards.size.coerceAtLeast(1)
        val cols = if (columnPreference == null) {
            when {
                count == 1 -> 1
                count <= 4 -> 2
                else -> 3
            }
        } else {
            min(columnPreference, count)
        }

        val pad = 24f
        val gap = 16f
        val cardW = 352f
        val totalW = max(460f, pad * 2 + cols * cardW + (cols - 1) * gap)
        val headerH = 98f
        val legendH = if (includeLegend) 46f else 0f
        val footerH = 32f

        val cardHeights = cards.map { card ->
            val fm = RosterLogic.getFloorManagerSummaryParts(card.staff, snapshot.floorManagerRows)
            if (fm.isNotEmpty()) 306f else 276f
        }

        val rows = ceil(cards.size.toDouble() / cols.toDouble()).toInt().coerceAtLeast(1)
        val rowHeights = FloatArray(rows)
        var gridTotalH = 0f
        for (r in 0 until rows) {
            var maxH = 276f
            for (c in 0 until cols) {
                val i = r * cols + c
                if (i < cards.size) maxH = max(maxH, cardHeights[i])
            }
            rowHeights[r] = maxH
            gridTotalH += maxH + (if (r < rows - 1) gap else 0f)
        }

        val totalH = pad + headerH + (if (legendH > 0f) legendH + 12f else 14f) + gridTotalH + footerH + pad
        var scale = 2f
        if (totalW * totalH * scale * scale > 10_000_000f) {
            scale = max(1f, sqrt(10_000_000f / (totalW * totalH)))
        }

        val bmpW = (totalW * scale).toInt().coerceAtLeast(1)
        val bmpH = (totalH * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = semiBoldTypeface }

        // Background
        fillPaint.color = 0xFF0F0F12.toInt()
        canvas.drawRect(0f, 0f, totalW, totalH, fillPaint)

        // Hero Header Card (blends into dark CRMtD logo #18181B)
        val hx = pad
        val hy = pad
        val hw = totalW - pad * 2
        val headerRect = RectF(hx, hy, hx + hw, hy + headerH)
        fillPaint.color = 0xFF18181B.toInt()
        canvas.drawRoundRect(headerRect, 10f, 10f, fillPaint)
        strokePaint.color = 0xFF34343D.toInt()
        strokePaint.strokeWidth = 1f
        canvas.drawRoundRect(headerRect, 10f, 10f, strokePaint)

        fillPaint.color = 0xFFED1C24.toInt()
        canvas.drawRect(hx + 1f, hy + 1f, hx + hw - 1f, hy + 6f, fillPaint)

        // Official CRMtD logo badge
        val lx0 = hx + 16f
        val ly0 = hy + 20f
        val logoH = 44f
        val logoBmp = BitmapFactory.decodeResource(context.resources, R.drawable.ic_crmtd_logo)
        val badgeW: Float
        if (logoBmp != null) {
            val ratio = (logoBmp.width.toFloat() / logoBmp.height.toFloat().coerceAtLeast(1f))
            badgeW = logoH * ratio
            val logoRect = RectF(lx0, ly0, lx0 + badgeW, ly0 + logoH)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(logoBmp, null, logoRect, bmpPaint)
            logoBmp.recycle()
        } else {
            badgeW = 48f
            val fallbackRect = RectF(lx0, ly0, lx0 + badgeW, ly0 + 48f)
            fillPaint.color = 0xFFED1C24.toInt()
            canvas.drawRoundRect(fallbackRect, 8f, 8f, fillPaint)
        }

        val textX = lx0 + badgeW + 14f
        val maxTextW = (hx + hw - 16f) - textX

        textPaint.typeface = boldTypeface
        textPaint.color = 0xFFF4F4F5.toInt()
        textPaint.textSize = 16f
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(ellipsize(payload.title, textPaint, maxTextW), textX, hy + 34f, textPaint)

        textPaint.typeface = semiBoldTypeface
        textPaint.color = 0xFFA1A1AA.toInt()
        textPaint.textSize = 11.5f
        canvas.drawText(ellipsize(payload.subtitle, textPaint, maxTextW), textX, hy + 56f, textPaint)

        val stamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        textPaint.typeface = boldTypeface
        textPaint.color = 0xFF4CAF50.toInt()
        textPaint.textSize = 10.5f
        canvas.drawText(
            ellipsize("AGROBANK • Sentiasa di Sisi Anda • Exported $stamp", textPaint, maxTextW),
            textX,
            hy + 78f,
            textPaint
        )

        var cursorY = hy + headerH + 16f

        if (includeLegend) {
            val legRect = RectF(pad, cursorY, pad + hw, cursorY + 38f)
            fillPaint.color = 0xFF18181B.toInt()
            canvas.drawRoundRect(legRect, 8f, 8f, fillPaint)
            strokePaint.color = 0xFF34343D.toInt()
            strokePaint.strokeWidth = 1f
            canvas.drawRoundRect(legRect, 8f, 8f, strokePaint)

            var lx = pad + 14f
            textPaint.typeface = boldTypeface
            textPaint.color = 0xFFF4F4F5.toInt()
            textPaint.textSize = 11f
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("LEGEND:", lx, cursorY + 23f, textPaint)
            lx += 58f

            val legendCodes = listOf("7AM", "8AM", "9AM", "10AM", "11AM", "Biz", "AL", "PH", "OFF")
            legendCodes.forEach { code ->
                val pal = shiftCanvasPalette(code)
                val lbl = if (code == "AL") "Leave" else code
                val pw = max(38f, lbl.length * 7.5f + 14f)
                if (lx + pw > totalW - pad - 10f) return@forEach
                val pillRect = RectF(lx, cursorY + 8f, lx + pw, cursorY + 30f)
                fillPaint.color = pal.bg
                canvas.drawRoundRect(pillRect, 6f, 6f, fillPaint)
                strokePaint.color = pal.border
                strokePaint.strokeWidth = 1f
                canvas.drawRoundRect(pillRect, 6f, 6f, strokePaint)

                textPaint.color = pal.text
                textPaint.textSize = 10.5f
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(lbl, lx + pw / 2f, cursorY + 22.5f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
                lx += pw + 8f
            }
            cursorY += 48f
        }

        val startX = max(pad, (totalW - (cols * cardW + (cols - 1) * gap)) / 2f)
        var rowY = cursorY

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                if (idx >= cards.size) break
                val card = cards[idx]
                val item = card.staff
                val cx = startX + c * (cardW + gap)
                val cy = rowY
                val ch = cardHeights[idx]

                val cardRect = RectF(cx, cy, cx + cardW, cy + ch)
                fillPaint.color = 0xFF18181B.toInt()
                canvas.drawRoundRect(cardRect, 10f, 10f, fillPaint)
                strokePaint.color = 0xFF34343D.toInt()
                strokePaint.strokeWidth = 1f
                canvas.drawRoundRect(cardRect, 10f, 10f, strokePaint)

                val headH = 54f
                strokePaint.color = 0xFFED1C24.toInt()
                strokePaint.strokeWidth = 2f
                canvas.drawLine(cx, cy + headH, cx + cardW, cy + headH, strokePaint)

                textPaint.typeface = boldTypeface
                textPaint.textSize = 10f
                val unitW = max(46f, textPaint.measureText(item.group) + 18f)
                val ux = cx + cardW - unitW - 12f
                val uy = cy + 12f
                val unitRect = RectF(ux, uy, ux + unitW, uy + 22f)
                fillPaint.color = 0xFF232329.toInt()
                canvas.drawRoundRect(unitRect, 11f, 11f, fillPaint)
                strokePaint.color = 0xFF34343D.toInt()
                strokePaint.strokeWidth = 1f
                canvas.drawRoundRect(unitRect, 11f, 11f, strokePaint)
                textPaint.color = 0xFFF4F4F5.toInt()
                textPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(item.group, ux + unitW / 2f, uy + 14.5f, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                textPaint.typeface = boldTypeface
                textPaint.color = 0xFFF4F4F5.toInt()
                textPaint.textSize = 13.5f
                val maxNameW = ux - (cx + 14f) - (if (item.isHotline) 74f else 8f)
                val drawnName = ellipsize(item.cleanName, textPaint, maxNameW)
                canvas.drawText(drawnName, cx + 14f, cy + 23f, textPaint)

                if (item.isHotline) {
                    val bx = cx + 14f + min(maxNameW, textPaint.measureText(drawnName)) + 6f
                    val badgeRect = RectF(bx, cy + 11f, bx + 64f, cy + 28f)
                    fillPaint.color = 0xFF3B2B11.toInt()
                    canvas.drawRoundRect(badgeRect, 8.5f, 8.5f, fillPaint)
                    strokePaint.color = 0xFFB58228.toInt()
                    strokePaint.strokeWidth = 1f
                    canvas.drawRoundRect(badgeRect, 8.5f, 8.5f, strokePaint)
                    textPaint.color = 0xFFFFE5B8.toInt()
                    textPaint.textSize = 9f
                    textPaint.textAlign = Paint.Align.CENTER
                    canvas.drawText("Agronetbiz", bx + 32f, cy + 22.5f, textPaint)
                    textPaint.textAlign = Paint.Align.LEFT
                }

                val otTotal = snapshot.totalOtHoursForStaff(item.row)
                val otStatPart = if (otTotal > 0.0) "  •  OT: ${RosterLogic.formatOtHours(otTotal)}" else ""
                textPaint.typeface = semiBoldTypeface
                textPaint.color = 0xFFA1A1AA.toInt()
                textPaint.textSize = 11f
                canvas.drawText(
                    ellipsize(
                        "Work: ${item.workDays}d  •  Off: ${item.offDays}d  •  Leave: ${item.leaveDays}d$otStatPart",
                        textPaint,
                        cardW - 28f
                    ),
                    cx + 14f,
                    cy + 43f,
                    textPaint
                )

                val calPadX = 10f
                val headerRowY = headH + 17f
                val calPadY = headH + 22f
                val cellGap = 3.5f
                val cellW = (cardW - calPadX * 2f - cellGap * 6f) / 7f
                val cellH = 35.5f
                val calBgRect = RectF(cx + 6f, cy + headH + 5f, cx + cardW - 6f, cy + calPadY + cellH * 5 + cellGap * 4 + 4f)
                fillPaint.color = 0xFF232329.toInt()
                canvas.drawRoundRect(calBgRect, 8f, 8f, fillPaint)

                textPaint.typeface = boldTypeface
                textPaint.textSize = 9f
                textPaint.textAlign = Paint.Align.CENTER
                DefaultRosterData.CALENDAR_WEEKDAYS.forEachIndexed { colIdx, dayName ->
                    val wx = cx + calPadX + colIdx * (cellW + cellGap) + cellW / 2f
                    textPaint.color = if (colIdx >= 5) 0xFFED1C24.toInt() else 0xFFA1A1AA.toInt()
                    canvas.drawText(dayName, wx, cy + headerRowY, textPaint)
                }
                textPaint.textAlign = Paint.Align.LEFT

                item.days.forEachIndexed { dIdx, valCode ->
                    val slot = dIdx + DefaultRosterData.MONTH_START_OFFSET
                    val bx = cx + calPadX + (slot % 7) * (cellW + cellGap)
                    val by = cy + calPadY + (slot / 7) * (cellH + cellGap)
                    val st = card.dayStates.getOrElse(dIdx) { ExportDayState() }

                    var boxBg = 0xFF27272E.toInt()
                    var boxBorder = 0xFF34343D.toInt()
                    var boxLineW = 1f
                    var dateColor = 0xFFA1A1AA.toInt()
                    when {
                        st.dim -> {
                            boxBg = 0xFF1F1F24.toInt()
                            boxBorder = 0xFF2B2B33.toInt()
                            dateColor = 0xFF6B6B76.toInt()
                        }
                        st.highlight == "match" -> {
                            boxBg = 0xFF47161A.toInt(); boxBorder = 0xFFED1C24.toInt(); boxLineW = 1.8f; dateColor = 0xFFFFB4B6.toInt()
                        }
                        st.highlight == "date" -> {
                            boxBg = 0xFF1A2D42.toInt(); boxBorder = 0xFF5CA3E6.toInt(); boxLineW = 1.4f; dateColor = 0xFFD6EBFF.toInt()
                        }
                    }

                    val alpha = if (st.dim) 140 else 255
                    fillPaint.alpha = alpha
                    strokePaint.alpha = alpha
                    textPaint.alpha = alpha

                    val dayRect = RectF(bx, by, bx + cellW, by + cellH)
                    fillPaint.color = boxBg
                    canvas.drawRoundRect(dayRect, 6f, 6f, fillPaint)
                    strokePaint.color = boxBorder
                    strokePaint.strokeWidth = boxLineW
                    canvas.drawRoundRect(dayRect, 6f, 6f, strokePaint)

                    textPaint.typeface = boldTypeface
                    textPaint.color = dateColor
                    textPaint.textSize = 9.2f
                    textPaint.textAlign = Paint.Align.CENTER
                    canvas.drawText((dIdx + 1).toString(), bx + cellW / 2f, by + 11f, textPaint)

                    val px = bx + 3f
                    val py = by + 15f
                    val pw = cellW - 6f
                    val ph = 17.5f
                    val pal = if (st.dim) CanvasPalette(0xFF232329.toInt(), 0xFF2B2B33.toInt(), 0xFF6B6B76.toInt()) else shiftCanvasPalette(valCode)
                    val pillRect = RectF(px, py, px + pw, py + ph)
                    fillPaint.color = pal.bg
                    canvas.drawRoundRect(pillRect, 5f, 5f, fillPaint)
                    strokePaint.color = pal.border
                    strokePaint.strokeWidth = 1f
                    canvas.drawRoundRect(pillRect, 5f, 5f, strokePaint)

                    textPaint.color = pal.text
                    textPaint.textSize = 9f
                    canvas.drawText(ellipsize(valCode, textPaint, pw - 4f), px + pw / 2f, py + 12f, textPaint)

                    val coord = DefaultRosterData.COL_LETTERS[dIdx] + item.row
                    if (snapshot.comments.containsKey(coord)) {
                        fillPaint.color = if (st.dim) 0xFF6B6B76.toInt() else 0xFFECC238.toInt()
                        canvas.drawCircle(px + pw - 2f, py + 1f, 3.8f, fillPaint)
                        strokePaint.color = 0xFF18181B.toInt()
                        strokePaint.strokeWidth = 1f
                        canvas.drawCircle(px + pw - 2f, py + 1f, 3.8f, strokePaint)
                    }
                    if (snapshot.otEntries.containsKey(coord)) {
                        fillPaint.color = if (st.dim) 0xFF6B6B76.toInt() else 0xFF26C6DA.toInt()
                        canvas.drawCircle(px + 2f, py + 1f, 3.8f, fillPaint)
                        strokePaint.color = 0xFF18181B.toInt()
                        strokePaint.strokeWidth = 1f
                        canvas.drawCircle(px + 2f, py + 1f, 3.8f, strokePaint)
                    }

                    fillPaint.alpha = 255
                    strokePaint.alpha = 255
                    textPaint.alpha = 255
                    textPaint.textAlign = Paint.Align.LEFT
                }

                val fmParts = RosterLogic.getFloorManagerSummaryParts(item, snapshot.floorManagerRows)
                if (fmParts.isNotEmpty()) {
                    val fy = cy + ch - 30f
                    fillPaint.color = 0xFF232329.toInt()
                    canvas.drawRect(cx + 1f, fy, cx + cardW - 1f, cy + ch - 2f, fillPaint)
                    strokePaint.color = 0xFF34343D.toInt()
                    strokePaint.strokeWidth = 1f
                    strokePaint.pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
                    canvas.drawLine(cx, fy, cx + cardW, fy, strokePaint)
                    strokePaint.pathEffect = null

                    textPaint.typeface = boldTypeface
                    textPaint.color = 0xFFF4F4F5.toInt()
                    textPaint.textSize = 10.5f
                    canvas.drawText(
                        ellipsize("Floor Mgr: ${fmParts.joinToString(" • ")}", textPaint, cardW - 24f),
                        cx + 12f,
                        fy + 18f,
                        textPaint
                    )
                }
            }
            rowY += rowHeights[r] + gap
        }

        textPaint.typeface = boldTypeface
        textPaint.color = 0xFFA1A1AA.toInt()
        textPaint.textSize = 11f
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(
            "AGROBANK CONTACT CENTRE • ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL.uppercase()} ROSTER • ${cards.size} CARD${if (cards.size > 1) "S" else ""} EXPORTED",
            pad,
            totalH - pad - 4f,
            textPaint
        )

        return bitmap
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return if (trimmed.isEmpty()) "" else "$trimmed…"
    }

    fun compressFormat(format: ExportImageFormat): Bitmap.CompressFormat {
        return when (format) {
            ExportImageFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportImageFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportImageFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, format: ExportImageFormat, prefix: String) {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        val file = File(cacheDir, "$prefix-$stamp.${format.ext}")
        FileOutputStream(file).use { out ->
            bitmap.compress(compressFormat(format), 94, out)
        }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = format.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Roster Image"))
    }
}
