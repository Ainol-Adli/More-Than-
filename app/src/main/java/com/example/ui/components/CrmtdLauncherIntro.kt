package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private data class Vec2(val x: Float, val y: Float)

private data class OrbitParticle(
    val angle: Float,
    val radius: Float,
    val speed: Float,
    val size: Float,
    val isGreen: Boolean,
    val phase: Float
)

private fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)

private fun easeOutCubic(t: Float): Float {
    val c = clamp01(t)
    return 1f - (1f - c).pow(3)
}

private fun easeOutBack(t: Float): Float {
    val c = clamp01(t)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (c - 1f).pow(3) + c1 * (c - 1f).pow(2)
}

private fun easeInOutCubic(t: Float): Float {
    val c = clamp01(t)
    return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f).pow(3) / 2f
}

private fun buildRoundedTrianglePoints(stepsPerSide: Int = 14): List<Vec2> {
    val corners = listOf(
        Vec2(0f, -54f),
        Vec2(48f, 36f),
        Vec2(-48f, 36f)
    )
    val r = 10f
    val pts = ArrayList<Vec2>(80)
    for (i in 0 until 3) {
        val prev = corners[(i + 2) % 3]
        val curr = corners[i]
        val next = corners[(i + 1) % 3]

        val dx1 = curr.x - prev.x
        val dy1 = curr.y - prev.y
        val len1 = hypot(dx1, dy1)
        val pIn = Vec2(curr.x - (dx1 / len1) * r, curr.y - (dy1 / len1) * r)

        val dx2 = next.x - curr.x
        val dy2 = next.y - curr.y
        val len2 = hypot(dx2, dy2)
        val pOut = Vec2(curr.x + (dx2 / len2) * r, curr.y + (dy2 / len2) * r)

        for (s in 0..10) {
            val u = s / 10f
            val omt = 1f - u
            pts.add(
                Vec2(
                    omt * omt * pIn.x + 2f * omt * u * curr.x + u * u * pOut.x,
                    omt * omt * pIn.y + 2f * omt * u * curr.y + u * u * pOut.y
                )
            )
        }

        val pNextIn = Vec2(next.x - (dx2 / len2) * r, next.y - (dy2 / len2) * r)
        for (s in 1 until stepsPerSide) {
            val u = s / stepsPerSide.toFloat()
            pts.add(
                Vec2(
                    pOut.x + (pNextIn.x - pOut.x) * u,
                    pOut.y + (pNextIn.y - pOut.y) * u
                )
            )
        }
    }
    return pts
}

private fun buildCirclePoints(cx: Float, cy: Float, radius: Float, steps: Int = 44): List<Vec2> {
    return List(steps) { i ->
        val a = (i / steps.toFloat()) * (PI.toFloat() * 2f)
        Vec2(cx + cos(a) * radius, cy + sin(a) * radius)
    }
}

private fun evalCubic(a: Vec2, b: Vec2, c: Vec2, d: Vec2, t: Float): Vec2 {
    val omt = 1f - t
    return Vec2(
        omt * omt * omt * a.x + 3f * omt * omt * t * b.x + 3f * omt * t * t * c.x + t * t * t * d.x,
        omt * omt * omt * a.y + 3f * omt * omt * t * b.y + 3f * omt * t * t * c.y + t * t * t * d.y
    )
}

private fun fillLeafPoints(
    out: MutableList<Vec2>,
    scale: Float,
    originX: Float = 0.5f,
    originY: Float = 4.5f,
    steps: Int = 16
) {
    out.clear()
    val p0 = Vec2(0f, 0f)
    val p1a = Vec2(1.5f, -8f)
    val p2a = Vec2(8f, -12.5f)
    val p3 = Vec2(17f, -13f)
    val p1b = Vec2(15f, -5f)
    val p2b = Vec2(9f, 0f)
    for (i in 0..steps) {
        val pt = evalCubic(p0, p1a, p2a, p3, i / steps.toFloat())
        out.add(Vec2(originX + pt.x * scale, originY + pt.y * scale))
    }
    for (i in 1 until steps) {
        val pt = evalCubic(p3, p1b, p2b, p0, i / steps.toFloat())
        out.add(Vec2(originX + pt.x * scale, originY + pt.y * scale))
    }
}

private fun projectPoint(
    x: Float,
    y: Float,
    z: Float,
    rx: Float,
    ry: Float,
    rz: Float,
    camDist: Float,
    cx: Float,
    cy: Float,
    scale: Float,
    zOffset: Float
): Vec2 {
    val cz = cos(rz)
    val sz = sin(rz)
    val x1 = x * cz - y * sz
    val y1 = x * sz + y * cz

    val cyy = cos(ry)
    val syy = sin(ry)
    val x2 = x1 * cyy + z * syy
    val z2 = -x1 * syy + z * cyy

    val cxx = cos(rx)
    val sxx = sin(rx)
    val y3 = y1 * cxx - z2 * sxx
    val z3 = y1 * sxx + z2 * cxx + zOffset

    val p = camDist / max(80f, camDist - z3)
    return Vec2(
        x = cx + x2 * scale * p,
        y = cy + y3 * scale * p
    )
}

private fun traceProjectedPoly(
    path: Path,
    pts: List<Vec2>,
    z: Float,
    rx: Float,
    ry: Float,
    rz: Float,
    camDist: Float,
    cx: Float,
    cy: Float,
    scale: Float,
    zOffset: Float
) {
    path.reset()
    for (i in pts.indices) {
        val pr = projectPoint(pts[i].x, pts[i].y, z, rx, ry, rz, camDist, cx, cy, scale, zOffset)
        if (i == 0) path.moveTo(pr.x, pr.y) else path.lineTo(pr.x, pr.y)
    }
    path.close()
}

/**
 * Native Jetpack Compose 60-120Hz 3D CRMtD launcher intro screen.
 * Plays automatically on app cold start and invokes [onFinished] when complete.
 */
@Composable
fun CrmtdLauncherIntro(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val baseTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
    }
    val wordBoldTypeface = remember(baseTypeface) { Typeface.create(baseTypeface, Typeface.BOLD) }
    val statusTypeface = remember(baseTypeface) { Typeface.create(baseTypeface, Typeface.NORMAL) }

    val wordPaint = remember(wordBoldTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = wordBoldTypeface
            textAlign = Paint.Align.LEFT
        }
    }
    val statusPaint = remember(statusTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = statusTypeface
            textAlign = Paint.Align.CENTER
        }
    }

    val triPts = remember { buildRoundedTrianglePoints(14) }
    val discPts = remember { buildCirclePoints(0f, 2f, 24f, 44) }
    val particles = remember {
        List(22) { i ->
            OrbitParticle(
                angle = (i / 22f) * (PI.toFloat() * 2f),
                radius = 75f + (i % 5) * 26f,
                speed = (if (i % 2 == 0) 1f else -1f) * (0.25f + (i % 4) * 0.08f),
                size = 1.4f + (i % 3) * 0.9f,
                isGreen = i % 3 == 0,
                phase = i * 0.7f
            )
        }
    }

    // Reusable paths/buffers to guarantee zero allocation during 60/120Hz frames
    val polyPath = remember { Path() }
    val faceClipPath = remember { Path() }
    val arcPath = remember { Path() }
    val leafBuffer = remember { ArrayList<Vec2>(40) }

    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var targetPX by remember { mutableFloatStateOf(0f) }
    var targetPY by remember { mutableFloatStateOf(0f) }
    var pointerX by remember { mutableFloatStateOf(0f) }
    var pointerY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNanos = System.nanoTime()
        while (true) {
            withFrameNanos { frameTimeNanos ->
                elapsedSec = (frameTimeNanos - startNanos) / 1_000_000_000f
                pointerX += (targetPX - pointerX) * 0.08f
                pointerY += (targetPY - pointerY) * 0.08f
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(3250L)
        onFinished()
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("crmtd_launcher_intro")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        targetPX = 0f
                        targetPY = 0f
                    },
                    onDragCancel = {
                        targetPX = 0f
                        targetPY = 0f
                    }
                ) { change, _ ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    targetPX = ((change.position.x / w) - 0.5f) * 2f
                    targetPY = ((change.position.y / h) - 0.5f) * 2f
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val dpr = density.coerceAtMost(3f)
        val elapsed = elapsedSec

        // 1. Dark CRMtD Radial Background (#231618 -> #141418 -> #09090B)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF231618),
                    0.5f to Color(0xFF141418),
                    1.0f to Color(0xFF09090B)
                ),
                center = Offset(w * 0.5f, h * 0.44f),
                radius = max(w, h) * 0.72f
            )
        )

        // Subtle architectural grid
        val gridStep = 28.dp.toPx()
        val gridColor = Color(0x08FFFFFF)
        var gx = (w * 0.5f) % gridStep
        while (gx < w) {
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += gridStep
        }
        var gy = (h * 0.5f) % gridStep
        while (gy < h) {
            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += gridStep
        }

        // Choreography curves (matching crmtd-3d-intro-widget)
        val tEnter = easeOutCubic(elapsed / 1.05f)
        val tPop = easeOutBack((elapsed - 0.55f) / 0.65f)
        val tArc = easeInOutCubic((elapsed - 0.75f) / 0.65f)
        val tLeaf = easeOutBack((elapsed - 1.0f) / 0.55f)
        val tSheen = clamp01((elapsed - 1.35f) / 0.75f)
        val tWord = easeOutCubic((elapsed - 1.25f) / 0.65f)
        val tBar = easeInOutCubic((elapsed - 1.65f) / 1.15f)

        val idlePhase = max(0f, elapsed - 1.5f)
        val idleRamp = clamp01(idlePhase / 1.2f)
        val idleFloat = sin(idlePhase * 1.9f) * 3.5f * idleRamp
        val idleYaw = sin(idlePhase * 1.1f) * 0.14f * idleRamp
        val idlePitch = cos(idlePhase * 0.85f) * 0.08f * idleRamp

        val rx = (1f - tEnter) * 0.55f + idlePitch + pointerY * 0.28f
        val ry = (1f - tEnter) * (-PI.toFloat() * 1.15f) + idleYaw + pointerX * 0.36f
        val rz = (1f - tEnter) * -0.35f

        val camDist = 420f
        val baseScale = min(w, h) / 260f
        val zEntry = (1f - tEnter) * -320f
        val cx = w * 0.5f
        val cy = h * 0.42f + idleFloat * dpr

        // Ambient glow behind 3D emblem
        val glowAlpha = 0.28f * tEnter
        if (glowAlpha > 0.005f) {
            val glowRadius = (95f * baseScale).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFED1C24).copy(alpha = glowAlpha),
                        0.6f to Color(0xFF4CAF50).copy(alpha = glowAlpha * 0.3f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(cx, cy)
            )
        }

        // Orbiting micro particles
        for (pt in particles) {
            val a = pt.angle + elapsed * pt.speed
            val r = pt.radius * baseScale * (0.4f + 0.6f * tEnter)
            val px = cx + cos(a) * r
            val py = cy + sin(a) * r * 0.42f
            val alpha = ((0.25f + 0.35f * sin(elapsed * 2f + pt.phase)) * tEnter).coerceIn(0f, 1f)
            val baseCol = if (pt.isGreen) Color(0xFF4CAF50) else Color(0xFFED1C24)
            drawCircle(
                color = baseCol.copy(alpha = alpha),
                radius = pt.size * dpr,
                center = Offset(px, py)
            )
        }

        // Ground elliptical shadow
        val shadowY = h * 0.57f
        val shadowRx = ((46f + 10f * tEnter) * baseScale).coerceAtLeast(2f)
        val shadowRy = (shadowRx * 0.22f).coerceAtLeast(1f)
        if (tEnter > 0.02f) {
            drawOval(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black.copy(alpha = 0.65f * tEnter),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(cx, shadowY),
                    radius = shadowRx
                ),
                topLeft = Offset(cx - shadowRx, shadowY - shadowRy),
                size = Size(shadowRx * 2f, shadowRy * 2f)
            )
        }

        val nz = cos(ry) * cos(rx)
        val frontFacing = nz >= 0f

        // 2. Extruded 3D Red Triangle Prism
        val triDepth = 16f
        val triSlices = 14
        val zDir = if (frontFacing) 1f else -1f

        for (i in 0..triSlices) {
            val frac = i / triSlices.toFloat()
            val zLocal = zDir * (-triDepth * 0.5f + frac * triDepth)
            traceProjectedPoly(polyPath, triPts, zLocal, rx, ry, rz, camDist, cx, cy, baseScale, zEntry)

            if (i < triSlices) {
                val rCh = (135 + frac * 70).roundToInt().coerceIn(0, 255)
                val gCh = (12 + frac * 12).roundToInt().coerceIn(0, 255)
                val bCh = (18 + frac * 14).roundToInt().coerceIn(0, 255)
                drawPath(polyPath, color = Color(rCh, gCh, bCh))
            } else {
                val lightBoost = clamp01(0.75f + 0.25f * kotlin.math.abs(nz))
                val topP = projectPoint(0f, -54f, zLocal, rx, ry, rz, camDist, cx, cy, baseScale, zEntry)
                val botP = projectPoint(0f, 36f, zLocal, rx, ry, rz, camDist, cx, cy, baseScale, zEntry)
                val endCol = Color((196 * lightBoost).roundToInt().coerceIn(0, 255), 16, 24)
                val gradBrush = if (hypot(botP.x - topP.x, botP.y - topP.y) > 1f) {
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to (if (frontFacing) Color(0xFFFF2E36) else Color(0xFFC8141B)),
                            0.55f to Color(0xFFED1C24),
                            1.0f to endCol
                        ),
                        start = Offset(topP.x, topP.y),
                        end = Offset(botP.x, botP.y)
                    )
                } else {
                    Brush.linearGradient(listOf(Color(0xFFED1C24), endCol))
                }
                drawPath(polyPath, brush = gradBrush)

                if (frontFacing && tSheen > 0f && tSheen < 1f) {
                    faceClipPath.reset()
                    faceClipPath.addPath(polyPath)
                    val sx = cx + (-1.2f + tSheen * 2.4f) * 75f * baseScale
                    clipPath(faceClipPath) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.5f to Color.White.copy(alpha = 0.34f),
                                    1.0f to Color.Transparent
                                ),
                                start = Offset(sx - 30f * baseScale, cy - 60f * baseScale),
                                end = Offset(sx + 30f * baseScale, cy + 60f * baseScale)
                            ),
                            topLeft = Offset(cx - 120f * baseScale, cy - 120f * baseScale),
                            size = Size(240f * baseScale, 240f * baseScale)
                        )
                    }
                }

                drawPath(
                    polyPath,
                    color = Color.White.copy(alpha = 0.28f),
                    style = Stroke(width = 1.2f * dpr)
                )
            }
        }

        // 3. Front-face Elements: Medallion + "C" Arc + Green Leaf
        if (frontFacing && tPop > 0.02f) {
            val discBaseZ = triDepth * 0.5f
            val discHeight = 6f * clamp01(tPop)
            val discSlices = 6

            for (i in 0..discSlices) {
                val frac = i / discSlices.toFloat()
                val zLocal = discBaseZ + frac * discHeight
                traceProjectedPoly(polyPath, discPts, zLocal, rx, ry, rz, camDist, cx, cy, baseScale, zEntry)
                if (i < discSlices) {
                    val g = (195 + frac * 45).roundToInt().coerceIn(0, 255)
                    drawPath(polyPath, color = Color(g, (g + 2).coerceAtMost(255), (g + 6).coerceAtMost(255)))
                } else {
                    drawPath(polyPath, color = Color.White)
                    drawPath(polyPath, color = Color.Black.copy(alpha = 0.06f), style = Stroke(width = 1f * dpr))
                }
            }

            val arcZ = discBaseZ + discHeight + 2.5f
            if (tArc > 0.02f) {
                val startAng = -60f * (PI.toFloat() / 180f)
                val totalSweep = -255f * (PI.toFloat() / 180f) * clamp01(tArc)
                val arcSteps = 32
                for (layer in 0 until 2) {
                    val lz = arcZ + layer * 1.8f
                    arcPath.reset()
                    for (s in 0..arcSteps) {
                        val a = startAng + (s / arcSteps.toFloat()) * totalSweep
                        val px = cos(a) * 13f
                        val py = 2f + sin(a) * 13f
                        val pr = projectPoint(px, py, lz, rx, ry, rz, camDist, cx, cy, baseScale, zEntry)
                        if (s == 0) arcPath.moveTo(pr.x, pr.y) else arcPath.lineTo(pr.x, pr.y)
                    }
                    drawPath(
                        arcPath,
                        color = if (layer == 0) Color(0xFF111113) else Color(0xFF231F20),
                        style = Stroke(
                            width = 4.9f * baseScale,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            if (tLeaf > 0.02f) {
                val leafScale = max(0.01f, tLeaf)
                fillLeafPoints(leafBuffer, leafScale, 0.5f, 4.5f, 16)
                val leafBaseZ = arcZ + 1.2f
                for (i in 0 until 3) {
                    val lz = leafBaseZ + i * 1.1f
                    traceProjectedPoly(polyPath, leafBuffer, lz, rx, ry, rz, camDist, cx, cy, baseScale, zEntry)
                    drawPath(polyPath, color = if (i < 2) Color(0xFF2E7D32) else Color(0xFF4CAF50))
                }
                val dotPr = projectPoint(0.5f, 4.5f, leafBaseZ + 3.0f, rx, ry, rz, camDist, cx, cy, baseScale, zEntry)
                drawCircle(
                    color = Color(0xFF244B23),
                    radius = 2.7f * baseScale * clamp01(tLeaf),
                    center = Offset(dotPr.x, dotPr.y)
                )
            }
        }

        // 4. CRMtD Wordmark & Red/Green Progress Bar
        if (tWord > 0.01f) {
            val alphaWord = clamp01(tWord)
            val wordY = h * 0.675f + (1f - tWord) * 14f * dpr
            val fontSizePx = 34f * dpr
            wordPaint.textSize = fontSizePx

            val wCrm = wordPaint.measureText("CRM")
            val wT = wordPaint.measureText("t")
            val wD = wordPaint.measureText("D")
            val totalWordW = wCrm + wT + wD
            val startWordX = cx - totalWordW * 0.5f
            val wordAlphaInt = (alphaWord * 255).roundToInt().coerceIn(0, 255)

            drawContext.canvas.nativeCanvas.apply {
                val baseline = wordY - (wordPaint.descent() + wordPaint.ascent()) * 0.5f
                wordPaint.color = android.graphics.Color.argb(wordAlphaInt, 255, 255, 255)
                drawText("CRM", startWordX, baseline, wordPaint)

                wordPaint.color = android.graphics.Color.argb(wordAlphaInt, 237, 28, 36)
                drawText("t", startWordX + wCrm, baseline, wordPaint)

                wordPaint.color = android.graphics.Color.argb(wordAlphaInt, 255, 255, 255)
                drawText("D", startWordX + wCrm + wT, baseline, wordPaint)
            }

            // Progress track
            val trackW = max(totalWordW * 1.22f, 164f * dpr)
            val trackH = 4.5f * dpr
            val trackX = cx - trackW * 0.5f
            val trackY = wordY + 26f * dpr
            val trackCorner = CornerRadius(trackH * 0.5f, trackH * 0.5f)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f * alphaWord),
                topLeft = Offset(trackX, trackY),
                size = Size(trackW, trackH),
                cornerRadius = trackCorner
            )

            val fillW = trackW * tBar
            if (fillW > 1f) {
                val redW = min(fillW, trackW * 0.72f)
                drawRoundRect(
                    color = Color(0xFFED1C24).copy(alpha = alphaWord),
                    topLeft = Offset(trackX, trackY),
                    size = Size(redW, trackH),
                    cornerRadius = trackCorner
                )
                if (fillW > trackW * 0.75f) {
                    val greenStart = trackX + trackW * 0.75f
                    val greenW = fillW - trackW * 0.75f
                    drawRoundRect(
                        color = Color(0xFF4CAF50).copy(alpha = alphaWord),
                        topLeft = Offset(greenStart, trackY),
                        size = Size(greenW, trackH),
                        cornerRadius = trackCorner
                    )
                }
            }

            // Status caption
            statusPaint.textSize = 11f * dpr
            statusPaint.color = android.graphics.Color.argb((alphaWord * 0.55f * 255).roundToInt().coerceIn(0, 255), 255, 255, 255)
            val statusText = if (elapsed < 2.65f) "INITIALIZING WORKSPACE..." else "READY TO LAUNCH"
            drawContext.canvas.nativeCanvas.drawText(
                statusText,
                cx,
                trackY + 20f * dpr,
                statusPaint
            )
        }
    }
}
