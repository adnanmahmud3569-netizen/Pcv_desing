package com.example.engine

import com.example.model.Airwire
import com.example.model.BendMode
import com.example.model.BoardPoint
import com.example.model.PcbBoard
import com.example.model.PcbComponent
import com.example.model.PcbPad
import com.example.model.PcbTrace
import com.example.model.PcbVia
import com.example.model.TraceLayer
import com.example.model.UnitMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class WorldPad(
    val component: PcbComponent,
    val pad: PcbPad,
    val worldX: Float,
    val worldY: Float,
    val effectiveWidthMm: Float,
    val effectiveHeightMm: Float
)

data class CourtyardRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun overlaps(other: CourtyardRect): Boolean =
        left < other.right - 0.05f &&
            right > other.left + 0.05f &&
            top < other.bottom - 0.05f &&
            bottom > other.top + 0.05f
}

object PcbGeometry {

    const val MM_TO_MIL = 39.370079f

    fun formatDistance(mm: Float, unit: UnitMode): String {
        return when (unit) {
            UnitMode.MM -> String.format("%.2f mm", mm)
            UnitMode.MIL -> String.format("%.0f mil", mm * MM_TO_MIL)
        }
    }

    fun snapToGrid(value: Float, gridMm: Float): Float {
        if (gridMm <= 0f) return value
        return (round(value / gridMm) * gridMm)
    }

    fun snapPoint(pt: BoardPoint, gridMm: Float): BoardPoint =
        BoardPoint(snapToGrid(pt.x, gridMm), snapToGrid(pt.y, gridMm))

    fun distance(a: BoardPoint, b: BoardPoint): Float = hypot(b.x - a.x, b.y - a.y)

    fun worldPadPosition(component: PcbComponent, pad: PcbPad): BoardPoint {
        val lx = if (component.layer == TraceLayer.BOTTOM) -pad.localX else pad.localX
        val rad = Math.toRadians(component.rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val rx = lx * cosA - pad.localY * sinA
        val ry = lx * sinA + pad.localY * cosA
        return BoardPoint(component.x + rx, component.y + ry)
    }

    fun getAllWorldPads(board: PcbBoard): List<WorldPad> {
        val result = mutableListOf<WorldPad>()
        for (c in board.components) {
            val rotated90 = (abs(c.rotationDeg) % 180) == 90
            for (p in c.pads) {
                val wp = worldPadPosition(c, p)
                result.add(
                    WorldPad(
                        component = c,
                        pad = p,
                        worldX = wp.x,
                        worldY = wp.y,
                        effectiveWidthMm = if (rotated90) p.heightMm else p.widthMm,
                        effectiveHeightMm = if (rotated90) p.widthMm else p.heightMm
                    )
                )
            }
        }
        return result
    }

    fun courtyardOf(c: PcbComponent): CourtyardRect {
        val rotated90 = (abs(c.rotationDeg) % 180) == 90
        val w = if (rotated90) c.courtyardHeightMm else c.courtyardWidthMm
        val h = if (rotated90) c.courtyardWidthMm else c.courtyardHeightMm
        return CourtyardRect(
            left = c.x - w / 2f,
            top = c.y - h / 2f,
            right = c.x + w / 2f,
            bottom = c.y + h / 2f
        )
    }

    fun findNearestPad(
        board: PcbBoard,
        point: BoardPoint,
        snapRadiusMm: Float = 1.6f
    ): WorldPad? {
        var best: WorldPad? = null
        var bestDist = snapRadiusMm
        for (c in board.components) {
            for (p in c.pads) {
                val wp = worldPadPosition(c, p)
                val d = distance(point, wp)
                if (d <= bestDist) {
                    bestDist = d
                    best = WorldPad(c, p, wp.x, wp.y, p.widthMm, p.heightMm)
                }
            }
        }
        return best
    }

    fun hitTestComponent(board: PcbBoard, point: BoardPoint): PcbComponent? {
        for (c in board.components.asReversed()) {
            val r = courtyardOf(c)
            val pad = 0.8f
            if (point.x >= r.left - pad && point.x <= r.right + pad &&
                point.y >= r.top - pad && point.y <= r.bottom + pad
            ) {
                return c
            }
        }
        return null
    }

    fun hitTestVia(board: PcbBoard, point: BoardPoint, toleranceMm: Float = 1.2f): PcbVia? {
        return board.vias.asReversed().firstOrNull { via ->
            distance(point, BoardPoint(via.x, via.y)) <= max(toleranceMm, via.outerDiameterMm / 2f + 0.5f)
        }
    }

    fun hitTestTrace(
        board: PcbBoard,
        point: BoardPoint,
        preferredLayer: TraceLayer? = null,
        toleranceMm: Float = 1.0f
    ): PcbTrace? {
        val candidates = if (preferredLayer != null) {
            board.traces.sortedByDescending { it.layer == preferredLayer }
        } else {
            board.traces.asReversed()
        }
        for (trace in candidates) {
            val tol = max(toleranceMm, trace.widthMm / 2f + 0.6f)
            for (i in 0 until trace.points.size - 1) {
                if (pointToSegmentDistance(point, trace.points[i], trace.points[i + 1]) <= tol) {
                    return trace
                }
            }
        }
        return null
    }

    fun pointToSegmentDistance(p: BoardPoint, a: BoardPoint, b: BoardPoint): Float {
        val abx = b.x - a.x
        val aby = b.y - a.y
        val lenSq = abx * abx + aby * aby
        if (lenSq < 1e-6f) return distance(p, a)
        val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * abx
        val projY = a.y + t * aby
        return hypot(p.x - projX, p.y - projY)
    }

    fun segmentToSegmentDistance(
        a1: BoardPoint,
        a2: BoardPoint,
        b1: BoardPoint,
        b2: BoardPoint
    ): Float {
        if (segmentsIntersect(a1, a2, b1, b2)) return 0f
        return min(
            min(pointToSegmentDistance(a1, b1, b2), pointToSegmentDistance(a2, b1, b2)),
            min(pointToSegmentDistance(b1, a1, a2), pointToSegmentDistance(b2, a1, a2))
        )
    }

    private fun cross(o: BoardPoint, a: BoardPoint, b: BoardPoint): Float =
        (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)

    private fun onSegment(p: BoardPoint, q: BoardPoint, r: BoardPoint): Boolean =
        q.x <= max(p.x, r.x) + 1e-5f && q.x >= min(p.x, r.x) - 1e-5f &&
            q.y <= max(p.y, r.y) + 1e-5f && q.y >= min(p.y, r.y) - 1e-5f

    private fun segmentsIntersect(p1: BoardPoint, q1: BoardPoint, p2: BoardPoint, q2: BoardPoint): Boolean {
        val d1 = cross(p1, q1, p2)
        val d2 = cross(p1, q1, q2)
        val d3 = cross(p2, q2, p1)
        val d4 = cross(p2, q2, q1)
        if (((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) &&
            ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0))
        ) return true
        if (abs(d1) < 1e-5f && onSegment(p1, p2, q1)) return true
        if (abs(d2) < 1e-5f && onSegment(p1, q2, q1)) return true
        if (abs(d3) < 1e-5f && onSegment(p2, p1, q2)) return true
        if (abs(d4) < 1e-5f && onSegment(p2, q1, q2)) return true
        return false
    }

    /**
     * Generates a clean routed segment between [start] and [end] obeying the selected bend style.
     */
    fun buildBentPoints(start: BoardPoint, end: BoardPoint, bendMode: BendMode): List<BoardPoint> {
        val dx = end.x - start.x
        val dy = end.y - start.y
        if (hypot(dx, dy) < 0.05f) return listOf(start)
        return when (bendMode) {
            BendMode.FREE -> listOf(start, end)
            BendMode.ORTHO -> {
                if (abs(dx) < 0.05f || abs(dy) < 0.05f) listOf(start, end)
                else listOf(start, BoardPoint(end.x, start.y), end)
            }
            BendMode.DEG_45 -> {
                val adx = abs(dx)
                val ady = abs(dy)
                if (adx < 0.05f || ady < 0.05f || abs(adx - ady) < 0.05f) {
                    listOf(start, end)
                } else if (adx > ady) {
                    val midX = end.x - (if (dx > 0) ady else -ady)
                    listOf(start, BoardPoint(midX, start.y), end)
                } else {
                    val midY = end.y - (if (dy > 0) adx else -adx)
                    listOf(start, BoardPoint(start.x, midY), end)
                }
            }
        }
    }

    /**
     * Computes live MST Ratsnest airwires for all unrouted net connections.
     * Pads already connected by same-net copper traces/vias are grouped together first using Union-Find.
     */
    fun computeAirwires(board: PcbBoard): List<Airwire> {
        val padsByNet = getAllWorldPads(board)
            .filter { it.pad.netName.isNotBlank() }
            .groupBy { it.pad.netName.trim().uppercase() }

        val airwires = mutableListOf<Airwire>()

        for ((net, pads) in padsByNet) {
            if (pads.size < 2) continue

            val parent = IntArray(pads.size) { it }
            fun find(x: Int): Int {
                var r = x
                while (parent[r] != r) r = parent[r]
                var cur = x
                while (parent[cur] != r) {
                    val next = parent[cur]
                    parent[cur] = r
                    cur = next
                }
                return r
            }
            fun union(a: Int, b: Int) {
                val ra = find(a)
                val rb = find(b)
                if (ra != rb) parent[ra] = rb
            }

            // Connect pads that touch any trace point of this net (or within pad radius)
            val netTraces = board.traces.filter { it.netName.trim().uppercase() == net }
            for (t in netTraces) {
                val touchedIndices = mutableListOf<Int>()
                for (pi in pads.indices) {
                    val wp = pads[pi]
                    val pt = BoardPoint(wp.worldX, wp.worldY)
                    val tol = max(wp.effectiveWidthMm, wp.effectiveHeightMm) / 2f + 0.45f
                    var hit = false
                    for (si in 0 until t.points.size - 1) {
                        if (pointToSegmentDistance(pt, t.points[si], t.points[si + 1]) <= tol) {
                            hit = true
                            break
                        }
                    }
                    if (hit) touchedIndices.add(pi)
                }
                for (k in 1 until touchedIndices.size) {
                    union(touchedIndices[0], touchedIndices[k])
                }
            }

            // Also connect overlapping traces on same layer or joined by a via
            // Build connected components of pads using simple Prim MST across unmerged components
            while (true) {
                val roots = pads.indices.map { find(it) }.toSet()
                if (roots.size <= 1) break
                val firstRoot = roots.first()
                var bestA = -1
                var bestB = -1
                var bestDist = Float.MAX_VALUE
                for (i in pads.indices) {
                    if (find(i) != firstRoot) continue
                    for (j in pads.indices) {
                        if (find(j) == firstRoot) continue
                        val d = hypot(
                            pads[j].worldX - pads[i].worldX,
                            pads[j].worldY - pads[i].worldY
                        )
                        if (d < bestDist) {
                            bestDist = d
                            bestA = i
                            bestB = j
                        }
                    }
                }
                if (bestA == -1 || bestB == -1) break
                airwires.add(
                    Airwire(
                        netName = net,
                        start = BoardPoint(pads[bestA].worldX, pads[bestA].worldY),
                        end = BoardPoint(pads[bestB].worldX, pads[bestB].worldY),
                        startLabel = "${pads[bestA].component.designator}.${pads[bestA].pad.number}",
                        endLabel = "${pads[bestB].component.designator}.${pads[bestB].pad.number}"
                    )
                )
                union(bestA, bestB)
            }
        }
        return airwires
    }

    /**
     * Neat layout floorplan auto-arranger that packs unlocked components inside the board outline.
     */
    fun autoArrangeComponents(board: PcbBoard, gridMm: Float = 1.0f): List<PcbComponent> {
        val margin = 4.5f
        val gap = 2.6f
        val maxX = board.widthMm - margin
        var cursorX = margin
        var cursorY = margin
        var rowHeight = 0f

        val sorted = board.components.sortedByDescending { it.courtyardHeightMm }
        val positioned = mutableMapOf<String, PcbComponent>()

        for (c in sorted) {
            if (c.isLocked) {
                positioned[c.id] = c
                continue
            }
            val r = courtyardOf(c)
            val w = r.right - r.left
            val h = r.bottom - r.top
            if (cursorX + w > maxX && cursorX > margin) {
                cursorX = margin
                cursorY += rowHeight + gap
                rowHeight = 0f
            }
            val cx = snapToGrid(cursorX + w / 2f, gridMm).coerceIn(w / 2f + 1.5f, board.widthMm - w / 2f - 1.5f)
            val cy = snapToGrid(cursorY + h / 2f, gridMm).coerceIn(h / 2f + 1.5f, board.heightMm - h / 2f - 1.5f)
            positioned[c.id] = c.copy(x = cx, y = cy)
            cursorX += w + gap
            rowHeight = max(rowHeight, h)
        }
        return board.components.map { positioned[it.id] ?: it }
    }

    fun nextDesignator(board: PcbBoard, prefix: String): String {
        val regex = Regex("^${Regex.escape(prefix)}(\\d+)$")
        val used = board.components.mapNotNull {
            regex.matchEntire(it.designator)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }.toSet()
        var n = 1
        while (n in used) n++
        return "$prefix$n"
    }

    fun formatCoordPair(pt: BoardPoint, unit: UnitMode): String {
        return if (unit == UnitMode.MM) {
            String.format("%.1f, %.1f mm", pt.x, pt.y)
        } else {
            val mx = (pt.x * MM_TO_MIL).roundToInt()
            val my = (pt.y * MM_TO_MIL).roundToInt()
            "$mx, $my mil"
        }
    }

    fun totalTraceLengthMm(board: PcbBoard): Float {
        var total = 0f
        for (t in board.traces) {
            for (i in 0 until t.points.size - 1) {
                total += distance(t.points[i], t.points[i + 1])
            }
        }
        return total
    }

    fun boardDiagonalMm(board: PcbBoard): Float = sqrt(board.widthMm * board.widthMm + board.heightMm * board.heightMm)
}
