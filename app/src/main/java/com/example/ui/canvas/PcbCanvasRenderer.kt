package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.engine.PcbGeometry
import com.example.model.Airwire
import com.example.model.BendMode
import com.example.model.BoardPoint
import com.example.model.DrcIssue
import com.example.model.DrcSeverity
import com.example.model.EditorMode
import com.example.model.LayerVisibility
import com.example.model.MeasurementLine
import com.example.model.PadShape
import com.example.model.PcbBoard
import com.example.model.PcbComponent
import com.example.model.PcbTrace
import com.example.model.TraceLayer
import com.example.model.UnitMode
import com.example.ui.theme.CadVoid
import com.example.ui.theme.DrcError
import com.example.ui.theme.DrcWarning
import com.example.ui.theme.LayerBoardEdge
import com.example.ui.theme.LayerBotCopper
import com.example.ui.theme.LayerBotCopperActive
import com.example.ui.theme.LayerCourtyard
import com.example.ui.theme.LayerGridMajor
import com.example.ui.theme.LayerGridMinor
import com.example.ui.theme.LayerMeasure
import com.example.ui.theme.LayerPadGold
import com.example.ui.theme.LayerPadGoldInner
import com.example.ui.theme.LayerRatsnest
import com.example.ui.theme.LayerSilkscreen
import com.example.ui.theme.LayerTopCopper
import com.example.ui.theme.LayerTopCopperActive
import com.example.ui.theme.LayerViaRing
import com.example.ui.theme.PcbTeal
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

data class CanvasTransform(
    val scalePxPerMm: Float,
    val offsetX: Float,
    val offsetY: Float,
    val mirrorX: Boolean = false,
    val boardWidthMm: Float = 50f
) {
    fun worldToScreen(xMm: Float, yMm: Float): Offset {
        val wx = if (mirrorX) boardWidthMm - xMm else xMm
        return Offset(offsetX + wx * scalePxPerMm, offsetY + yMm * scalePxPerMm)
    }

    fun screenToWorld(pos: Offset): BoardPoint {
        val rawX = (pos.x - offsetX) / scalePxPerMm
        val wx = if (mirrorX) boardWidthMm - rawX else rawX
        val wy = (pos.y - offsetY) / scalePxPerMm
        return BoardPoint(wx, wy)
    }
}

object PcbCanvasRenderer {

    private val labelPaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }

    private val dimPaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }

    private val dashCourtyard = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    private val dashRatsnest = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    private val dashCrosshair = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

    fun DrawScope.drawGrid(
        board: PcbBoard,
        t: CanvasTransform,
        gridMm: Float
    ) {
        val step = gridMm.coerceAtLeast(0.5f)
        val topLeft = t.screenToWorld(Offset.Zero)
        val bottomRight = t.screenToWorld(Offset(size.width, size.height))
        val minX = min(topLeft.x, bottomRight.x)
        val maxX = max(topLeft.x, bottomRight.x)
        val minY = min(topLeft.y, bottomRight.y)
        val maxY = max(topLeft.y, bottomRight.y)

        // Skip overly dense minor grid lines when zoomed far out
        val effectiveStep = if (step * t.scalePxPerMm < 10f) step * 2f else step
        val startX = floor(minX / effectiveStep) * effectiveStep
        val startY = floor(minY / effectiveStep) * effectiveStep

        var x = startX
        var safety = 0
        while (x <= maxX && safety < 140) {
            val sx = t.worldToScreen(x, 0f).x
            val isMajor = kotlin.math.abs(x % 5f) < 0.01f
            drawLine(
                color = if (isMajor) LayerGridMajor else LayerGridMinor,
                start = Offset(sx, 0f),
                end = Offset(sx, size.height),
                strokeWidth = if (isMajor) 1.4f else 0.8f
            )
            x += effectiveStep
            safety++
        }

        var y = startY
        safety = 0
        while (y <= maxY && safety < 140) {
            val sy = t.worldToScreen(0f, y).y
            val isMajor = kotlin.math.abs(y % 5f) < 0.01f
            drawLine(
                color = if (isMajor) LayerGridMajor else LayerGridMinor,
                start = Offset(0f, sy),
                end = Offset(size.width, sy),
                strokeWidth = if (isMajor) 1.4f else 0.8f
            )
            y += effectiveStep
            safety++
        }

        // Origin marker (0, 0)
        val origin = t.worldToScreen(0f, 0f)
        drawLine(PcbTeal.copy(alpha = 0.5f), Offset(origin.x - 10f, origin.y), Offset(origin.x + 10f, origin.y), 1.5f)
        drawLine(PcbTeal.copy(alpha = 0.5f), Offset(origin.x, origin.y - 10f), Offset(origin.x, origin.y + 10f), 1.5f)
    }

    fun DrawScope.drawBoardSubstrate(
        board: PcbBoard,
        t: CanvasTransform,
        isPreview: Boolean,
        showOutline: Boolean,
        unitMode: UnitMode
    ) {
        val topLeft = if (t.mirrorX) t.worldToScreen(board.widthMm, 0f) else t.worldToScreen(0f, 0f)
        val w = board.widthMm * t.scalePxPerMm
        val h = board.heightMm * t.scalePxPerMm
        val cr = board.cornerRadiusMm * t.scalePxPerMm

        if (isPreview) {
            // Drop shadow for realistic manufactured PCB look
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(topLeft.x + 6f, topLeft.y + 8f),
                size = Size(w, h),
                cornerRadius = CornerRadius(cr, cr)
            )
            drawRoundRect(
                color = Color(board.maskColor.maskHex),
                topLeft = topLeft,
                size = Size(w, h),
                cornerRadius = CornerRadius(cr, cr)
            )
        } else {
            // Subtle dark substrate inside outline so layout area stands out clearly
            drawRoundRect(
                color = Color(0xFF0E1D1B).copy(alpha = 0.65f),
                topLeft = topLeft,
                size = Size(w, h),
                cornerRadius = CornerRadius(cr, cr)
            )
        }

        if (showOutline || isPreview) {
            drawRoundRect(
                color = if (isPreview) Color(0xFFBFA054).copy(alpha = 0.8f) else LayerBoardEdge,
                topLeft = topLeft,
                size = Size(w, h),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = if (isPreview) 2.2f else 2.0f)
            )
        }

        // Mounting holes
        board.mountingHoles.forEach { mh ->
            val center = t.worldToScreen(mh.x, mh.y)
            val holeR = (mh.drillMm / 2f) * t.scalePxPerMm
            val ringR = holeR + 0.8f * t.scalePxPerMm
            drawCircle(
                color = LayerPadGold.copy(alpha = if (isPreview) 0.9f else 0.45f),
                radius = ringR,
                center = center
            )
            drawCircle(
                color = CadVoid,
                radius = holeR,
                center = center
            )
        }

        // Dimension callouts in Layout and Preview mode
        if (t.scalePxPerMm >= 4f) {
            dimPaint.textSize = (t.scalePxPerMm * 0.95f).coerceIn(22f, 32f)
            dimPaint.color = (if (isPreview) PcbTeal else LayerBoardEdge).copy(alpha = 0.85f).toArgb()
            val widthLabel = PcbGeometry.formatDistance(board.widthMm, unitMode)
            val heightLabel = PcbGeometry.formatDistance(board.heightMm, unitMode)
            drawContext.canvas.nativeCanvas.drawText(
                widthLabel,
                topLeft.x + w / 2f,
                topLeft.y - 12f,
                dimPaint
            )
            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.rotate(-90f, topLeft.x - 14f, topLeft.y + h / 2f)
            drawContext.canvas.nativeCanvas.drawText(
                heightLabel,
                topLeft.x - 14f,
                topLeft.y + h / 2f,
                dimPaint
            )
            drawContext.canvas.nativeCanvas.restore()
        }
    }

    fun DrawScope.drawTraces(
        traces: List<PcbTrace>,
        t: CanvasTransform,
        selectedTraceId: String?,
        activeLayer: TraceLayer,
        isPreview: Boolean,
        copperTint: Color,
        alphaScale: Float
    ) {
        traces.forEach { trace ->
            if (trace.points.size < 2) return@forEach
            val path = Path().apply {
                val p0 = t.worldToScreen(trace.points[0].x, trace.points[0].y)
                moveTo(p0.x, p0.y)
                for (i in 1 until trace.points.size) {
                    val pi = t.worldToScreen(trace.points[i].x, trace.points[i].y)
                    lineTo(pi.x, pi.y)
                }
            }
            val isSelected = trace.id == selectedTraceId
            val strokePx = (trace.widthMm * t.scalePxPerMm).coerceAtLeast(2.2f)
            val baseColor = when {
                isPreview -> copperTint
                trace.layer == TraceLayer.TOP -> if (isSelected) LayerTopCopperActive else LayerTopCopper
                else -> if (isSelected) LayerBotCopperActive else LayerBotCopper
            }
            val effectiveAlpha = when {
                isPreview -> alphaScale
                isSelected -> 1f
                trace.layer == activeLayer -> 0.92f
                else -> 0.45f
            }

            if (isSelected) {
                drawPath(
                    path = path,
                    color = PcbTeal.copy(alpha = 0.55f),
                    style = Stroke(
                        width = strokePx + 7f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
            drawPath(
                path = path,
                color = baseColor.copy(alpha = effectiveAlpha),
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }

    fun DrawScope.drawAirwires(
        airwires: List<Airwire>,
        t: CanvasTransform
    ) {
        airwires.forEach { aw ->
            val p1 = t.worldToScreen(aw.start.x, aw.start.y)
            val p2 = t.worldToScreen(aw.end.x, aw.end.y)
            drawLine(
                color = LayerRatsnest.copy(alpha = 0.72f),
                start = p1,
                end = p2,
                strokeWidth = 1.6f,
                pathEffect = dashRatsnest
            )
        }
    }

    fun DrawScope.drawComponentsAndPads(
        board: PcbBoard,
        t: CanvasTransform,
        editorMode: EditorMode,
        layers: LayerVisibility,
        selectedComponentId: String?,
        overlappingIds: Set<String>
    ) {
        val isPreview = editorMode == EditorMode.PREVIEW
        val silkColor = if (isPreview) Color(board.maskColor.silkHex) else LayerSilkscreen

        board.components.forEach { comp ->
            val isSelected = comp.id == selectedComponentId && !isPreview
            val isOverlap = comp.id in overlappingIds && !isPreview
            val center = t.worldToScreen(comp.x, comp.y)

            // Courtyard box in Layout Mode
            if (!isPreview && layers.courtyard) {
                val rect = PcbGeometry.courtyardOf(comp)
                val tl = t.worldToScreen(rect.left, rect.top)
                val br = t.worldToScreen(rect.right, rect.bottom)
                val minX = min(tl.x, br.x)
                val minY = min(tl.y, br.y)
                val cw = kotlin.math.abs(br.x - tl.x)
                val ch = kotlin.math.abs(br.y - tl.y)

                if (isSelected) {
                    drawRoundRect(
                        color = PcbTeal.copy(alpha = 0.14f),
                        topLeft = Offset(minX, minY),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                if (isOverlap) {
                    drawRoundRect(
                        color = DrcError.copy(alpha = 0.18f),
                        topLeft = Offset(minX, minY),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                drawRoundRect(
                    color = when {
                        isOverlap -> DrcError
                        isSelected -> PcbTeal
                        else -> LayerCourtyard.copy(alpha = if (editorMode == EditorMode.LAYOUT) 0.55f else 0.2f)
                    },
                    topLeft = Offset(minX, minY),
                    size = Size(cw, ch),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(
                        width = if (isSelected || isOverlap) 2.2f else 1.1f,
                        pathEffect = if (isSelected) null else dashCourtyard
                    )
                )
            }

            // Silkscreen body outline
            if (layers.silkscreen || isPreview) {
                comp.silkRect?.let { sr ->
                    val effectiveAngle = if (t.mirrorX) -comp.rotationDeg.toFloat() else comp.rotationDeg.toFloat()
                    rotate(degrees = effectiveAngle, pivot = center) {
                        val sx = center.x + (if (t.mirrorX) -(sr.x + sr.width) else sr.x) * t.scalePxPerMm
                        val sy = center.y + sr.y * t.scalePxPerMm
                        drawRect(
                            color = silkColor.copy(
                                alpha = if (comp.layer == TraceLayer.TOP || isPreview) 0.92f else 0.45f
                            ),
                            topLeft = Offset(sx, sy),
                            size = Size(sr.width * t.scalePxPerMm, sr.height * t.scalePxPerMm),
                            style = Stroke(width = if (isPreview) 2.0f else 1.6f)
                        )
                    }
                }
            }

            // Pads
            if (layers.pads || isPreview) {
                comp.pads.forEach { pad ->
                    val wp = PcbGeometry.worldPadPosition(comp, pad)
                    val pScreen = t.worldToScreen(wp.x, wp.y)
                    val rot90 = (kotlin.math.abs(comp.rotationDeg) % 180) == 90
                    val pw = (if (rot90) pad.heightMm else pad.widthMm) * t.scalePxPerMm
                    val ph = (if (rot90) pad.widthMm else pad.heightMm) * t.scalePxPerMm
                    val padColor = when {
                        pad.drillMm > 0f -> LayerPadGold
                        comp.layer == TraceLayer.TOP -> if (isPreview) LayerPadGold else LayerTopCopperActive
                        else -> if (isPreview) LayerPadGold else LayerBotCopperActive
                    }

                    if (pad.shape == PadShape.RECT) {
                        drawRoundRect(
                            color = padColor,
                            topLeft = Offset(pScreen.x - pw / 2f, pScreen.y - ph / 2f),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(2.5f, 2.5f)
                        )
                    } else {
                        val radius = max(pw, ph) / 2f
                        drawCircle(color = padColor, radius = radius, center = pScreen)
                        if (isPreview) {
                            drawCircle(
                                color = LayerPadGoldInner.copy(alpha = 0.45f),
                                radius = radius * 0.72f,
                                center = pScreen,
                                style = Stroke(width = 1.2f)
                            )
                        }
                    }

                    if (pad.drillMm > 0f) {
                        drawCircle(
                            color = CadVoid,
                            radius = (pad.drillMm / 2f) * t.scalePxPerMm,
                            center = pScreen
                        )
                    }
                }
            }

            // Designator silkscreen text
            if ((layers.silkscreen || isPreview) && t.scalePxPerMm >= 3.8f) {
                val rect = PcbGeometry.courtyardOf(comp)
                val labelPos = t.worldToScreen(comp.x, rect.top - 0.55f)
                labelPaint.color = (if (isSelected) PcbTeal else silkColor).toArgb()
                labelPaint.textSize = (t.scalePxPerMm * 1.15f).coerceIn(16f, 30f)
                labelPaint.isFakeBoldText = isSelected || isPreview
                drawContext.canvas.nativeCanvas.drawText(
                    comp.designator,
                    labelPos.x,
                    labelPos.y,
                    labelPaint
                )

                // Value label in Layout Mode when zoomed in
                if (editorMode == EditorMode.LAYOUT && t.scalePxPerMm >= 9.5f && comp.value.isNotBlank()) {
                    val valPos = t.worldToScreen(comp.x, rect.bottom + 1.35f)
                    labelPaint.color = LayerCourtyard.toArgb()
                    labelPaint.textSize = (t.scalePxPerMm * 0.85f).coerceIn(14f, 22f)
                    labelPaint.isFakeBoldText = false
                    drawContext.canvas.nativeCanvas.drawText(
                        comp.value,
                        valPos.x,
                        valPos.y,
                        labelPaint
                    )
                }
            }
        }
    }

    fun DrawScope.drawVias(
        board: PcbBoard,
        t: CanvasTransform,
        selectedViaId: String?,
        isPreview: Boolean
    ) {
        board.vias.forEach { via ->
            val center = t.worldToScreen(via.x, via.y)
            val outerR = (via.outerDiameterMm / 2f) * t.scalePxPerMm
            val drillR = (via.drillMm / 2f) * t.scalePxPerMm
            val isSelected = via.id == selectedViaId && !isPreview
            if (isSelected) {
                drawCircle(color = PcbTeal.copy(alpha = 0.55f), radius = outerR + 6f, center = center)
            }
            drawCircle(
                color = if (isPreview) LayerPadGold else LayerViaRing,
                radius = outerR,
                center = center
            )
            drawCircle(color = CadVoid, radius = drillR, center = center)
        }
    }

    fun DrawScope.drawActiveTracePreview(
        points: List<BoardPoint>,
        hoverPoint: BoardPoint?,
        activeLayer: TraceLayer,
        widthMm: Float,
        bendMode: BendMode,
        t: CanvasTransform
    ) {
        val color = if (activeLayer == TraceLayer.TOP) LayerTopCopperActive else LayerBotCopperActive
        val strokePx = (widthMm * t.scalePxPerMm).coerceAtLeast(3f)

        if (points.size >= 2) {
            val path = Path().apply {
                val p0 = t.worldToScreen(points[0].x, points[0].y)
                moveTo(p0.x, p0.y)
                for (i in 1 until points.size) {
                    val pi = t.worldToScreen(points[i].x, points[i].y)
                    lineTo(pi.x, pi.y)
                }
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        if (points.isNotEmpty() && hoverPoint != null) {
            val previewSeg = PcbGeometry.buildBentPoints(points.last(), hoverPoint, bendMode)
            if (previewSeg.size >= 2) {
                val path = Path().apply {
                    val p0 = t.worldToScreen(previewSeg[0].x, previewSeg[0].y)
                    moveTo(p0.x, p0.y)
                    for (i in 1 until previewSeg.size) {
                        val pi = t.worldToScreen(previewSeg[i].x, previewSeg[i].y)
                        lineTo(pi.x, pi.y)
                    }
                }
                drawPath(
                    path = path,
                    color = color.copy(alpha = 0.72f),
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )
            }
        }

        // Crosshair reticle at hover point so finger never obscures routing tip
        hoverPoint?.let { hp ->
            val sp = t.worldToScreen(hp.x, hp.y)
            drawLine(PcbTeal.copy(alpha = 0.7f), Offset(sp.x - 24f, sp.y), Offset(sp.x + 24f, sp.y), 1.4f, pathEffect = dashCrosshair)
            drawLine(PcbTeal.copy(alpha = 0.7f), Offset(sp.x, sp.y - 24f), Offset(sp.x, sp.y + 24f), 1.4f, pathEffect = dashCrosshair)
            drawCircle(color = PcbTeal, radius = 5f, center = sp, style = Stroke(width = 2f))
        }
    }

    fun DrawScope.drawDrcMarkers(
        issues: List<DrcIssue>,
        t: CanvasTransform
    ) {
        issues.filter { it.severity == DrcSeverity.ERROR }.forEach { issue ->
            val p = t.worldToScreen(issue.location.x, issue.location.y)
            drawCircle(color = DrcError.copy(alpha = 0.25f), radius = 18f, center = p)
            drawCircle(color = DrcError, radius = 12f, center = p, style = Stroke(width = 2.2f))
        }
        issues.filter { it.severity == DrcSeverity.WARNING }.take(6).forEach { issue ->
            val p = t.worldToScreen(issue.location.x, issue.location.y)
            drawCircle(color = DrcWarning.copy(alpha = 0.8f), radius = 8f, center = p, style = Stroke(width = 1.6f))
        }
    }

    fun DrawScope.drawMeasurement(
        line: MeasurementLine,
        t: CanvasTransform,
        unitMode: UnitMode
    ) {
        val p1 = t.worldToScreen(line.start.x, line.start.y)
        val p2 = t.worldToScreen(line.end.x, line.end.y)
        drawLine(LayerMeasure, p1, p2, strokeWidth = 2.4f)
        drawCircle(LayerMeasure, radius = 6f, center = p1)
        drawCircle(LayerMeasure, radius = 6f, center = p2)

        val dist = PcbGeometry.distance(line.start, line.end)
        val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f - 18f)
        val text = PcbGeometry.formatDistance(dist, unitMode)
        dimPaint.textSize = 26f
        dimPaint.color = LayerMeasure.toArgb()
        drawContext.canvas.nativeCanvas.drawText(text, mid.x, mid.y, dimPaint)
    }

    fun computeOverlappingComponentIds(board: PcbBoard): Set<String> {
        val ids = mutableSetOf<String>()
        for (i in board.components.indices) {
            val a = board.components[i]
            val ra = PcbGeometry.courtyardOf(a)
            for (j in i + 1 until board.components.size) {
                val b = board.components[j]
                if (a.layer != b.layer) continue
                if (ra.overlaps(PcbGeometry.courtyardOf(b))) {
                    ids.add(a.id)
                    ids.add(b.id)
                }
            }
        }
        return ids
    }
}
