package com.example.engine

import com.example.model.BoardPoint
import com.example.model.DrcIssue
import com.example.model.DrcSeverity
import com.example.model.DrcType
import com.example.model.PcbBoard

object DrcEngine {

    fun check(board: PcbBoard): List<DrcIssue> {
        val issues = mutableListOf<DrcIssue>()
        val rules = board.rules

        // 1. Component courtyard overlaps (Layout Mode critical check)
        for (i in board.components.indices) {
            val a = board.components[i]
            val rectA = PcbGeometry.courtyardOf(a)
            for (j in i + 1 until board.components.size) {
                val b = board.components[j]
                if (a.layer != b.layer) continue
                val rectB = PcbGeometry.courtyardOf(b)
                if (rectA.overlaps(rectB)) {
                    issues.add(
                        DrcIssue(
                            type = DrcType.COURTYARD_OVERLAP,
                            severity = DrcSeverity.ERROR,
                            titleEn = "Overlap: ${a.designator} & ${b.designator}",
                            titleBn = "কম্পোনেন্ট ওভারল্যাপ: ${a.designator} ও ${b.designator}",
                            description = "Courtyards collide on ${a.layer.shortLabel}. Move components apart in Layout Mode.",
                            location = BoardPoint((a.x + b.x) / 2f, (a.y + b.y) / 2f)
                        )
                    )
                }
            }
        }

        // 2. Out-of-bounds components
        for (c in board.components) {
            val r = PcbGeometry.courtyardOf(c)
            if (r.left < rules.edgeClearanceMm || r.top < rules.edgeClearanceMm ||
                r.right > board.widthMm - rules.edgeClearanceMm ||
                r.bottom > board.heightMm - rules.edgeClearanceMm
            ) {
                issues.add(
                    DrcIssue(
                        type = DrcType.BOARD_OUT_OF_BOUNDS,
                        severity = DrcSeverity.WARNING,
                        titleEn = "Edge Clearance: ${c.designator}",
                        titleBn = "বোর্ড বর্ডার সতর্কতা: ${c.designator}",
                        description = "${c.designator} is closer than ${rules.edgeClearanceMm} mm to board edge.",
                        location = BoardPoint(c.x, c.y)
                    )
                )
            }
        }

        // 3. Thin trace warnings
        for (t in board.traces) {
            if (t.widthMm + 1e-4f < rules.minTraceWidthMm && t.points.isNotEmpty()) {
                issues.add(
                    DrcIssue(
                        type = DrcType.THIN_TRACE,
                        severity = DrcSeverity.WARNING,
                        titleEn = "Thin Trace (${t.widthMm}mm)",
                        titleBn = "সরু ট্রেস (${t.widthMm}mm)",
                        description = "Trace on ${t.layer.shortLabel} is narrower than rule min (${rules.minTraceWidthMm} mm).",
                        location = t.points.first()
                    )
                )
            }
        }

        // 4. Trace-to-trace clearance / short check on same layer for different nets
        for (i in board.traces.indices) {
            val t1 = board.traces[i]
            val net1 = t1.netName.trim().uppercase()
            for (j in i + 1 until board.traces.size) {
                val t2 = board.traces[j]
                if (t1.layer != t2.layer) continue
                val net2 = t2.netName.trim().uppercase()
                if (net1.isNotEmpty() && net1 == net2) continue

                var foundViolation = false
                for (a in 0 until t1.points.size - 1) {
                    if (foundViolation) break
                    for (b in 0 until t2.points.size - 1) {
                        val centerDist = PcbGeometry.segmentToSegmentDistance(
                            t1.points[a], t1.points[a + 1],
                            t2.points[b], t2.points[b + 1]
                        )
                        val edgeClearance = centerDist - (t1.widthMm / 2f + t2.widthMm / 2f)
                        if (edgeClearance < rules.minClearanceMm - 0.01f) {
                            val mid = BoardPoint(
                                (t1.points[a].x + t2.points[b].x) / 2f,
                                (t1.points[a].y + t2.points[b].y) / 2f
                            )
                            val isShort = edgeClearance <= 0.0f
                            issues.add(
                                DrcIssue(
                                    type = DrcType.CLEARANCE_VIOLATION,
                                    severity = DrcSeverity.ERROR,
                                    titleEn = if (isShort) "Short on ${t1.layer.shortLabel}" else "Clearance on ${t1.layer.shortLabel}",
                                    titleBn = if (isShort) "${t1.layer.shortLabel}-এ শর্ট সার্কিট" else "${t1.layer.shortLabel}-এ ক্লিয়ারেন্স কম",
                                    description = if (isShort) {
                                        "Traces ${net1.ifEmpty { "?" }} & ${net2.ifEmpty { "?" }} overlap."
                                    } else {
                                        String.format("Gap %.2f mm < min %.2f mm.", edgeClearance.coerceAtLeast(0f), rules.minClearanceMm)
                                    },
                                    location = mid
                                )
                            )
                            foundViolation = true
                            break
                        }
                    }
                }
            }
        }

        // 5. Unrouted ratsnest airwires
        val airwires = PcbGeometry.computeAirwires(board)
        for (aw in airwires) {
            issues.add(
                DrcIssue(
                    type = DrcType.UNROUTED_NET,
                    severity = DrcSeverity.WARNING,
                    titleEn = "Unrouted Net: ${aw.netName}",
                    titleBn = "অসম্পূর্ণ নেট: ${aw.netName}",
                    description = "Connect ${aw.startLabel} → ${aw.endLabel}",
                    location = BoardPoint((aw.start.x + aw.end.x) / 2f, (aw.start.y + aw.end.y) / 2f)
                )
            )
        }

        return issues.sortedBy { if (it.severity == DrcSeverity.ERROR) 0 else 1 }
    }
}
