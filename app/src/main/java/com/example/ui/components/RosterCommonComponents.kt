package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DefaultRosterData
import com.example.data.FloorManagerRow
import com.example.data.OtEntry
import com.example.data.RosterComment
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import com.example.domain.ExportImageFormat
import com.example.domain.ReportFormat
import com.example.ui.ExportUiState
import com.example.ui.ReportUiState
import com.example.ui.theme.AgroBlueBorder
import com.example.ui.theme.AgroBlueSoft
import com.example.ui.theme.AgroDateHighlightBg
import com.example.ui.theme.AgroDateHighlightBorder
import com.example.ui.theme.AgroGold
import com.example.ui.theme.AgroGoldBorder
import com.example.ui.theme.AgroGoldSoft
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroGreenBorder
import com.example.ui.theme.AgroGreenSoft
import com.example.ui.theme.AgroRed
import com.example.ui.theme.AgroRedBorder
import com.example.ui.theme.AgroRedDark
import com.example.ui.theme.AgroRedSoft
import com.example.ui.theme.AgroTextDim
import com.example.ui.theme.CommentDotYellow
import com.example.ui.theme.DarkSlateSurface2
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OtTeal
import com.example.ui.theme.OtTealBorder
import com.example.ui.theme.OtTealSoft
import com.example.ui.theme.OtTealText
import kotlin.math.roundToInt

private val DAY_NUMBER_LABELS: Array<String> = Array(DefaultRosterData.DATES.size) { idx ->
    (idx + 1).toString()
}

private val QUICK_FILTER_CHIPS = listOf(
    "7AM" to "7AM",
    "8AM" to "8AM",
    "9AM" to "9AM",
    "10AM" to "10AM",
    "11AM" to "11AM",
    "Biz" to "Biz",
    "LEAVE" to "Leave",
    "PH" to "PH",
    "OFF" to "OFF",
    "OT" to "OT"
)

enum class DayVisualHighlight {
    NONE,
    MATCH,
    DIM,
    DATE
}

private val PILL_SHEEN_BRUSH = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.16f),
        Color.Transparent,
        Color.Black.copy(alpha = 0.16f)
    )
)

@Composable
fun AgroLogoMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.ic_crmtd_logo),
        contentDescription = "CRMtD Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .height(44.dp)
            .widthIn(min = 120.dp, max = 160.dp)
    )
}

@Composable
fun CrmtdAccentBar(
    height: Dp = 4.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Box(
            modifier = Modifier
                .weight(0.72f)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(AgroRed, Color(0xFFFF3A42))
                    )
                )
        )
        Spacer(modifier = Modifier.weight(0.03f))
        Box(
            modifier = Modifier
                .weight(0.25f)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF3E9C43), AgroGreen)
                    )
                )
        )
    }
}

@Composable
fun StaffMonogramAvatar(
    staff: StaffRow,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val initials = remember(staff.cleanName) {
        val parts = staff.cleanName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> "ST"
        }
    }
    val (bg, border, fg) = when {
        staff.group == "TL" -> Triple(AgroGoldSoft, AgroGoldBorder, AgroGold)
        staff.group.startsWith("BANGI") -> Triple(AgroGreenSoft, AgroGreenBorder, AgroGreen)
        staff.group.startsWith("HQ") -> Triple(AgroRedSoft, AgroRedBorder, AgroRedDark)
        else -> Triple(AgroBlueSoft, AgroBlueBorder, Color(0xFF9AC8FA))
    }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.2.dp, border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (size >= 36.dp) 12.sp else 10.5.sp
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ShiftPill(
    code: String,
    dimmed: Boolean = false,
    hasComment: Boolean = false,
    hasOt: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = RosterLogic.getShiftPalette(code)
    val bgColor = if (dimmed) MaterialTheme.colorScheme.surfaceVariant else palette.bg
    val borderColor = if (dimmed) MaterialTheme.colorScheme.outline else palette.border
    val textColor = if (dimmed) AgroTextDim else palette.text
    val dotColor = if (dimmed) AgroTextDim else CommentDotYellow
    val otDotColor = if (dimmed) AgroTextDim else OtTeal

    Box(
        modifier = modifier
            .drawBehind {
                val r = 6.dp.toPx()
                val cr = CornerRadius(r, r)
                drawRoundRect(color = bgColor, cornerRadius = cr)
                if (!dimmed) {
                    drawRoundRect(brush = PILL_SHEEN_BRUSH, cornerRadius = cr)
                }
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = cr,
                    style = Stroke(width = 1.dp.toPx())
                )
                if (hasOt) {
                    val dotRadius = 3.8.dp.toPx()
                    val center = Offset(1.5.dp.toPx(), 1.5.dp.toPx())
                    drawCircle(color = otDotColor, radius = dotRadius, center = center)
                    drawCircle(
                        color = Color(0xFF18181B),
                        radius = dotRadius,
                        center = center,
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                }
                if (hasComment) {
                    val dotRadius = 3.8.dp.toPx()
                    val center = Offset(size.width - 1.5.dp.toPx(), 1.5.dp.toPx())
                    drawCircle(color = dotColor, radius = dotRadius, center = center)
                    drawCircle(
                        color = Color(0xFF18181B),
                        radius = dotRadius,
                        center = center,
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                }
            }
            .padding(horizontal = 3.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = code.ifBlank { "—" },
            color = textColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickFilterChipsRow(
    activeShift: String,
    onChipClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasActive = activeShift != "all" && activeShift.isNotEmpty()
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Quick Filter:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QUICK_FILTER_CHIPS.forEach { (code, label) ->
                val isActive = activeShift == code
                val dimmed = hasActive && !isActive
                val (bg, fg, brdColor) = if (code == "OT") {
                    Triple(
                        if (dimmed) MaterialTheme.colorScheme.surfaceContainerLow else OtTealSoft,
                        if (dimmed) AgroTextDim else OtTealText,
                        if (dimmed) MaterialTheme.colorScheme.outline else OtTealBorder
                    )
                } else {
                    val palette = RosterLogic.getShiftPalette(if (code == "LEAVE") "AL" else code)
                    Triple(
                        if (dimmed) MaterialTheme.colorScheme.surfaceContainerLow else palette.bg,
                        if (dimmed) AgroTextDim else palette.text,
                        if (dimmed) MaterialTheme.colorScheme.outline else palette.border
                    )
                }
                val border = if (isActive) {
                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(1.dp, brdColor)
                }

                Surface(
                    modifier = Modifier
                        .testTag("quick_chip_${code.lowercase()}")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onChipClick(code)
                        },
                    shape = RoundedCornerShape(999.dp),
                    color = bg,
                    border = border
                ) {
                    Text(
                        text = label,
                        color = fg,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StaffCalendarCard(
    staff: StaffRow,
    comments: Map<String, RosterComment>,
    otEntries: Map<String, OtEntry> = emptyMap(),
    floorManagerRows: List<FloorManagerRow>,
    dayHighlights: List<DayVisualHighlight>,
    onDayClick: (Int) -> Unit,
    onCardLongClick: (() -> Unit)? = null,
    todayDecIndex: Int = -1,
    isPinned: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val fmParts = remember(staff, floorManagerRows) {
        RosterLogic.getFloorManagerSummaryParts(staff, floorManagerRows)
    }
    val staffOtHours = remember(staff.row, otEntries) {
        DefaultRosterData.COL_LETTERS.indices.sumOf { dIdx ->
            otEntries[DefaultRosterData.COL_LETTERS[dIdx] + staff.row]?.hours ?: 0.0
        }
    }

    val defaultCellBg = MaterialTheme.colorScheme.surfaceContainerLow
    val defaultCellBorder = MaterialTheme.colorScheme.outline
    val defaultDateColor = MaterialTheme.colorScheme.onSurfaceVariant
    val weekendCellBg = Color(0xFF1F181C)
    val weekendCellBorder = Color(0xFF3E2D33)
    val weekendDateColor = Color(0xFFE09BA0)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("staff_card_${staff.row}")
            .then(
                if (onCardLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onCardLongClick,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCardLongClick()
                        }
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPinned) 1.6.dp else 1.dp,
            color = if (isPinned) AgroGoldBorder else MaterialTheme.colorScheme.outline
        )
    ) {
        Column {
            // Card Header with subtle top sheen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DarkSlateSurface2.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StaffMonogramAvatar(staff = staff, size = 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = staff.cleanName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (staff.staffId.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = staff.staffId,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (isPinned) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AgroGoldSoft,
                                    border = BorderStroke(1.dp, AgroGoldBorder)
                                ) {
                                    Text(
                                        text = "MY PROFILE",
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (staff.isHotline) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AgroGoldSoft,
                                    border = BorderStroke(1.dp, AgroGoldBorder)
                                ) {
                                    Text(
                                        text = "Agronetbiz",
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Work: ${staff.workDays}d  •  Off: ${staff.offDays}d  •  Leave: ${staff.leaveDays}d",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (staffOtHours > 0.0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = OtTealSoft,
                                    border = BorderStroke(1.dp, OtTealBorder)
                                ) {
                                    Text(
                                        text = "OT: ${RosterLogic.formatOtHours(staffOtHours)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OtTealText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = staff.group,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            CrmtdAccentBar(height = 2.5.dp)

            // 7-Column Month Calendar Grid (Mon - Sun)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(defaultCellBg)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DefaultRosterData.CALENDAR_WEEKDAYS.forEachIndexed { colIdx, dayName ->
                        val isWeekend = colIdx >= 5
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isWeekend) AgroRed else defaultDateColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                DefaultRosterData.CALENDAR_WEEKS.forEach { weekIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekIndices.forEach { dIdx ->
                            if (dIdx == null) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val dt = DefaultRosterData.DATES[dIdx]
                                val isWeekend = dt.dayOfWeek == "Sat" || dt.dayOfWeek == "Sun"
                                val isToday = dIdx == todayDecIndex
                                val hasEvent = dt.event.isNotEmpty()
                                val shiftVal = staff.days.getOrElse(dIdx) { "" }
                                val coord = DefaultRosterData.COL_LETTERS[dIdx] + staff.row
                                val hasComment = comments.containsKey(coord)
                                val hasOt = otEntries.containsKey(coord)
                                val hl = dayHighlights.getOrElse(dIdx) { DayVisualHighlight.NONE }
                                val isDim = hl == DayVisualHighlight.DIM

                                val boxBg: Color
                                val boxBorder: Color
                                val borderWidthDp: Float
                                val dateClr: Color
                                when (hl) {
                                    DayVisualHighlight.DIM -> {
                                        boxBg = MaterialTheme.colorScheme.surfaceVariant
                                        boxBorder = defaultCellBorder
                                        borderWidthDp = 1f
                                        dateClr = AgroTextDim
                                    }
                                    DayVisualHighlight.MATCH -> {
                                        boxBg = AgroRedSoft
                                        boxBorder = AgroRed
                                        borderWidthDp = 1.8f
                                        dateClr = AgroRedDark
                                    }
                                    DayVisualHighlight.DATE -> {
                                        boxBg = AgroDateHighlightBg
                                        boxBorder = AgroDateHighlightBorder
                                        borderWidthDp = 1.4f
                                        dateClr = Color(0xFFD6EBFF)
                                    }
                                    DayVisualHighlight.NONE -> {
                                        when {
                                            isToday -> {
                                                boxBg = AgroGreenSoft.copy(alpha = 0.45f)
                                                boxBorder = AgroGreen
                                                borderWidthDp = 1.5f
                                                dateClr = Color(0xFF9DE6A1)
                                            }
                                            isWeekend -> {
                                                boxBg = weekendCellBg
                                                boxBorder = weekendCellBorder
                                                borderWidthDp = 1f
                                                dateClr = weekendDateColor
                                            }
                                            else -> {
                                                boxBg = defaultCellBg
                                                boxBorder = defaultCellBorder
                                                borderWidthDp = 1f
                                                dateClr = defaultDateColor
                                            }
                                        }
                                    }
                                }

                                val cellModifier = Modifier
                                    .weight(1f)
                                    .drawBehind {
                                        val r = 7.dp.toPx()
                                        val cr = CornerRadius(r, r)
                                        drawRoundRect(color = boxBg, cornerRadius = cr)
                                        drawRoundRect(
                                            color = boxBorder,
                                            cornerRadius = cr,
                                            style = Stroke(width = borderWidthDp.dp.toPx())
                                        )
                                    }
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDayClick(dIdx)
                                    }
                                    .padding(horizontal = 2.dp, vertical = 4.dp)

                                Column(
                                    modifier = cellModifier,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = DAY_NUMBER_LABELS[dIdx],
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold
                                            ),
                                            color = dateClr,
                                            maxLines = 1
                                        )
                                        if (hasEvent && !isDim) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(AgroGold)
                                            )
                                        }
                                    }
                                    ShiftPill(
                                        code = shiftVal,
                                        dimmed = isDim,
                                        hasComment = hasComment,
                                        hasOt = hasOt,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (fmParts.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Floor Mgr: ${fmParts.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KpiSummarySection(
    snapshot: RosterSnapshot,
    onFilterGroup: ((String) -> Unit)? = null,
    onFilterAllOt: (() -> Unit)? = null,
    onFilterStaffOt: ((Int) -> Unit)? = null,
    onCopyOtTracker: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val staffAgents = remember(snapshot) { snapshot.allStaff.filter { it.group != "TL" } }
    val bangiCount = remember(staffAgents) { staffAgents.count { it.group.startsWith("BANGI") } }
    val hqCount = remember(staffAgents) { staffAgents.count { it.group.startsWith("HQ") } }
    val ccsCount = remember(staffAgents) { staffAgents.count { it.group.startsWith("CCS") } }

    val (avgTotal, avgWeekday, avgWeekend) = remember(staffAgents) {
        var totalWork = 0
        var weekdayWork = 0
        var weekendWork = 0
        DefaultRosterData.DATES.forEachIndexed { idx, dt ->
            val isWeekend = dt.dayOfWeek == "Sat" || dt.dayOfWeek == "Sun"
            staffAgents.forEach { s ->
                val v = s.days.getOrElse(idx) { "" }.trim()
                val isBizStaff = s.group.contains("BIZ")
                if (v in setOf("7AM", "8AM", "9AM", "10AM", "11AM", "WFH", "T") || (v == "Biz" && !isBizStaff)) {
                    totalWork++
                    if (isWeekend) weekendWork++ else weekdayWork++
                }
            }
        }
        val totalDays = DefaultRosterData.DATES.size.coerceAtLeast(1)
        val weekdayCount = DefaultRosterData.DATES.count { it.dayOfWeek != "Sat" && it.dayOfWeek != "Sun" }.coerceAtLeast(1)
        val weekendCount = DefaultRosterData.DATES.count { it.dayOfWeek == "Sat" || it.dayOfWeek == "Sun" }.coerceAtLeast(1)
        Triple(
            (totalWork.toDouble() / totalDays).roundToInt(),
            (weekdayWork.toDouble() / weekdayCount).roundToInt(),
            (weekendWork.toDouble() / weekendCount).roundToInt()
        )
    }

    val fullFm = snapshot.floorManagerRows.firstOrNull()?.days.orEmpty()
    val ainolD = fullFm.count { it == "Ainol" }
    val hazimD = fullFm.count { it == "Hazim" }
    val zaiD = fullFm.count { it == "Zai" }

    val staffOtLeaderboard = remember(snapshot.otEntries, snapshot.mainRows, snapshot.ccsTlRows) {
        snapshot.allStaff
            .mapNotNull { staff ->
                val hrs = snapshot.totalOtHoursForStaff(staff.row)
                val days = snapshot.totalOtDaysForStaff(staff.row)
                if (hrs > 0.0) Triple(staff, hrs, days) else null
            }
            .sortedWith(compareByDescending<Triple<StaffRow, Double, Int>> { it.second }.thenBy { it.first.cleanName })
    }
    val totalOtHoursAll = remember(snapshot.otEntries) { snapshot.totalOtHoursAll() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KpiCard(
            label = "ROSTERED AGENTS & CCS",
            value = "${staffAgents.size} Staff",
            sub = "$bangiCount Bangi • $hqCount HQ (Tkt 16) • $ccsCount CCS",
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onFilterGroup?.let { fn ->
                {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    fn("all")
                }
            }
        ) {
            if (onFilterGroup != null) {
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "BANGI" to "Filter Bangi ($bangiCount)",
                        "HQ" to "Filter HQ ($hqCount)",
                        "CCS" to "Filter CCS ($ccsCount)"
                    ).forEach { (groupKey, chipLabel) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFilterGroup(groupKey)
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = chipLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        KpiCard(
            label = "AVG AGENTS / DAY",
            value = "$avgTotal / day",
            sub = "Weekday Avg: $avgWeekday • Weekend Avg: $avgWeekend",
            accentColor = MaterialTheme.colorScheme.secondary
        )
        KpiCard(
            label = "TEAM LEADERS (FLOOR MGR)",
            value = "3 Leaders",
            sub = "Ainol (${ainolD}d) • Hazim (${hazimD}d) • Zai (${zaiD}d)" +
                if (onFilterGroup != null) " • Tap to filter" else "",
            accentColor = MaterialTheme.colorScheme.tertiary,
            onClick = onFilterGroup?.let { fn ->
                {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    fn("TL")
                }
            }
        )
        KpiCard(
            label = "${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL.uppercase()} OVERTIME (OT) TRACKER",
            value = "${RosterLogic.formatOtHours(totalOtHoursAll)} (${staffOtLeaderboard.size} staff)",
            sub = "${snapshot.otEntries.size} OT entries logged" +
                if (onFilterStaffOt != null) " • Tap a staff chip to filter their OT days" else "",
            accentColor = OtTeal,
            onClick = onFilterAllOt?.let { fn ->
                {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    fn()
                }
            }
        ) {
            if (staffOtLeaderboard.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    staffOtLeaderboard.forEach { (staff, hrs, _) ->
                        Surface(
                            modifier = Modifier
                                .testTag("ot_leaderboard_chip_${staff.row}")
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (onFilterStaffOt != null) {
                                        Modifier.clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onFilterStaffOt(staff.row)
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            shape = RoundedCornerShape(999.dp),
                            color = OtTealSoft,
                            border = BorderStroke(1.dp, OtTealBorder)
                        ) {
                            Text(
                                text = "${staff.cleanName} • ${RosterLogic.formatOtHours(hrs)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = OtTealText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            if (onFilterAllOt != null || onCopyOtTracker != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onFilterAllOt != null) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFilterAllOt()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, OtTealBorder),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_filter_all_ot_button")
                        ) {
                            Icon(
                                Icons.Default.FilterAlt,
                                contentDescription = null,
                                tint = OtTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Filter OT Staff",
                                color = OtTealText,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (onCopyOtTracker != null) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopyOtTracker()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OtTealBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_copy_ot_tracker_button")
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Copy WhatsApp OT",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    sub: String,
    accentColor: Color,
    onClick: (() -> Unit)? = null,
    extraContent: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onClick)
                } else Modifier
            ),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DarkSlateSurface2.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accentColor, accentColor.copy(alpha = 0.65f))
                        )
                    )
            )
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                extraContent?.invoke()
            }
        }
    }
}

data class DropdownOption<T>(
    val value: T,
    val label: String,
    val isHeader: Boolean = false
)

@Composable
fun <T> AgroDropdownSelector(
    label: String,
    selectedText: String,
    options: List<DropdownOption<T>>,
    onSelect: (T) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (label.isNotEmpty()) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = selectedText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 360.dp)
        ) {
            options.forEach { opt ->
                if (opt.isHeader) {
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                } else {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(opt.value)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AgroCalendarDatePickerField(
    label: String,
    selectedDateIndex: Int?,
    todayDecIndex: Int,
    onSelectDate: (Int?) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    allowClear: Boolean = true,
    clearLabel: String = "Highlight Date: None",
    dialogTitle: String = "Select ${DefaultRosterData.ROSTER_MONTH_LABEL} Date"
) {
    var showDialog by remember { mutableStateOf(false) }

    val selectedText = remember(selectedDateIndex, todayDecIndex, clearLabel) {
        if (selectedDateIndex != null && selectedDateIndex in DefaultRosterData.DATES.indices) {
            val dt = DefaultRosterData.DATES[selectedDateIndex]
            val todayTag = if (selectedDateIndex == todayDecIndex) " [TODAY]" else ""
            val ev = if (dt.event.isNotEmpty()) " • ${dt.event}" else ""
            "${dt.dateLabel} (${dt.dayOfWeek})$ev$todayTag"
        } else {
            clearLabel
        }
    }

    val isHighlighted = selectedDateIndex != null && allowClear

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable { showDialog = true },
        shape = RoundedCornerShape(8.dp),
        color = if (isHighlighted) AgroDateHighlightBg else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) AgroDateHighlightBorder else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (label.isNotEmpty()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHighlighted) AgroDateHighlightBorder else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = selectedText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isHighlighted) {
                    IconButton(
                        onClick = { onSelectDate(null) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("${testTag}_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear selected date",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "Open ${DefaultRosterData.ROSTER_MONTH_LABEL} Calendar",
                    tint = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }

    if (showDialog) {
        DecemberCalendarPickerDialog(
            title = dialogTitle,
            selectedDateIndex = selectedDateIndex,
            todayDecIndex = todayDecIndex,
            allowClear = allowClear,
            clearLabel = clearLabel,
            onSelectDate = { idx ->
                showDialog = false
                onSelectDate(idx)
            },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
fun DecemberCalendarPickerDialog(
    title: String,
    selectedDateIndex: Int?,
    todayDecIndex: Int,
    allowClear: Boolean,
    clearLabel: String,
    onSelectDate: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column {
                CrmtdAccentBar(height = 4.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${DefaultRosterData.ROSTER_MONTH_LABEL} • Mon – Sun",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_calendar_picker_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Calendar Picker")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Weekday Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultRosterData.CALENDAR_WEEKDAYS.forEachIndexed { colIdx, dayName ->
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (colIdx >= 5) AgroRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 5-Week Calendar Grid
                    DefaultRosterData.CALENDAR_WEEKS.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            week.forEachIndexed { colIdx, dIdx ->
                                if (dIdx == null) {
                                    Spacer(modifier = Modifier.weight(1f))
                                } else {
                                    val dt = DefaultRosterData.DATES[dIdx]
                                    val isSelected = dIdx == selectedDateIndex
                                    val isToday = dIdx == todayDecIndex
                                    val isWeekend = colIdx >= 5
                                    val hasEvent = dt.event.isNotEmpty()

                                    val tileBg = when {
                                        isSelected -> AgroRed
                                        isToday -> AgroGreenSoft
                                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                    val tileBorder = when {
                                        isSelected -> BorderStroke(1.5.dp, AgroRed)
                                        isToday -> BorderStroke(1.5.dp, AgroGreen)
                                        hasEvent -> BorderStroke(1.2.dp, AgroGoldBorder)
                                        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    }
                                    val numColor = when {
                                        isSelected -> Color.White
                                        isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                                        isWeekend -> AgroRedDark
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("calendar_picker_day_$dIdx")
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSelectDate(dIdx) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = tileBg,
                                        border = tileBorder
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = DAY_NUMBER_LABELS[dIdx],
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold
                                                ),
                                                color = numColor
                                            )
                                            if (hasEvent || isToday) {
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                isSelected -> Color.White
                                                                hasEvent -> AgroGold
                                                                else -> AgroGreen
                                                            }
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Event Legend
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "1 Jan: New Year • 12 Jan: Training • 19 Jan: Salary • 22 Jan: Thaipusam",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (todayDecIndex in DefaultRosterData.DATES.indices) {
                                Text(
                                    text = "Green border = Today (${DefaultRosterData.DATES[todayDecIndex].dateLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AgroGreen
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    if (allowClear) {
                        OutlinedButton(
                            onClick = { onSelectDate(null) },
                            modifier = Modifier.testTag("calendar_picker_clear_button")
                        ) {
                            Text(clearLabel)
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
fun TextReportDialog(
    state: ReportUiState,
    reportText: String,
    onFormatChange: (ReportFormat) -> Unit,
    onCopy: () -> Unit,
    onSaveTxt: () -> Unit,
    onShareTxt: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column {
                CrmtdAccentBar(height = 4.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Text Report Preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_report_dialog_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Text Report")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AgroDropdownSelector(
                        label = "Report Style",
                        selectedText = state.format.label,
                        options = ReportFormat.entries.map { DropdownOption(it, it.label) },
                        onSelect = onFormatChange,
                        testTag = "report_format_dropdown"
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = reportText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCopy,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_report_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Copy", maxLines = 1)
                    }
                    Button(
                        onClick = onSaveTxt,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_txt_report_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Save .txt", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onShareTxt,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_txt_report_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Share", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun ExportImageDialog(
    state: ExportUiState,
    previewBitmap: Bitmap?,
    cardCount: Int,
    onFormatChange: (ExportImageFormat) -> Unit,
    onColumnsChange: (Int?) -> Unit,
    onLegendChange: (Boolean) -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 820.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column {
                CrmtdAccentBar(height = 4.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Export Filtered Roster Image",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_export_dialog_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Export Dialog")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AgroDropdownSelector(
                            label = "Format",
                            selectedText = state.format.label,
                            options = ExportImageFormat.entries.map { DropdownOption(it, it.label) },
                            onSelect = onFormatChange,
                            testTag = "export_format_dropdown",
                            modifier = Modifier.weight(1f)
                        )
                        val colLabel = when (state.columns) {
                            null -> "Auto Columns"
                            1 -> "1 Column (Mobile)"
                            2 -> "2 Columns"
                            else -> "3 Columns (Wide)"
                        }
                        AgroDropdownSelector(
                            label = "Layout",
                            selectedText = colLabel,
                            options = listOf(
                                DropdownOption(null, "Auto Columns"),
                                DropdownOption(1, "1 Column (Mobile)"),
                                DropdownOption(2, "2 Columns"),
                                DropdownOption(3, "3 Columns (Wide)")
                            ),
                            onSelect = onColumnsChange,
                            testTag = "export_columns_dropdown",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onLegendChange(!state.includeLegend) }
                    ) {
                        Checkbox(checked = state.includeLegend, onCheckedChange = onLegendChange)
                        Text("Include Color Legend", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Exported Roster Preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dims = if (previewBitmap != null) "${previewBitmap.width}×${previewBitmap.height}px" else ""
                    Text(
                        text = "$cardCount staff card${if (cardCount > 1) "s" else ""} • $dims (${state.format.ext.uppercase()})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onShare,
                            colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_export_image_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Image")
                        }
                        Button(
                            onClick = onSave,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_export_image_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save ${state.format.ext.uppercase()}")
                        }
                    }
                }
            }
        }
    }
}
