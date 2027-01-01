package com.example.model

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class EditorMode(val labelEn: String, val labelBn: String) {
    LAYOUT("Layout", "লেআউট"),
    ROUTE("Route", "রাউট"),
    PREVIEW("3D / 2D", "প্রিভিউ")
}

enum class ActiveTool(val labelEn: String, val labelBn: String) {
    SELECT("Select", "সিলেক্ট"),
    TRACE("Trace", "ট্রেস"),
    VIA("Via", "ভায়া"),
    MEASURE("Measure", "মাপ"),
    ERASE("Erase", "মুছুন")
}

enum class TraceLayer(val shortLabel: String, val fullLabel: String) {
    TOP("TOP", "Top Copper"),
    BOTTOM("BOT", "Bottom Copper")
}

enum class BendMode(val label: String) {
    DEG_45("45°"),
    ORTHO("90°"),
    FREE("Free")
}

enum class UnitMode(val suffix: String) {
    MM("mm"),
    MIL("mil")
}

enum class PadShape {
    CIRCLE,
    RECT,
    OVAL
}

enum class SolderMaskColor(
    val displayName: String,
    val maskHex: Long,
    val copperTintHex: Long,
    val silkHex: Long
) {
    EMERALD("Emerald Green", 0xFF0B4635, 0xFF14694F, 0xFFEDF2F4),
    MATTE_BLACK("Matte Black", 0xFF161A1D, 0xFF2B3136, 0xFFECEFF1),
    ROYAL_BLUE("Royal Blue", 0xFF0E3366, 0xFF184D96, 0xFFEDF2F4),
    RUBY_RED("Ruby Red", 0xFF6B1420, 0xFF911E2D, 0xFFEDF2F4),
    PEARL_WHITE("Pearl White", 0xFFE8ECEF, 0xFFD0D8DE, 0xFF1E293B)
}

enum class FootprintCategory(val labelEn: String, val labelBn: String) {
    PASSIVE("Passive", "প্যাসিভ"),
    SEMICONDUCTOR("Semiconductors", "সেমিকন্ডাক্টর"),
    IC("IC Packages", "আইসি"),
    CONNECTOR("Connectors", "কানেক্টর"),
    MECHANICAL("Mechanical", "মেকানিক্যাল")
}

@JsonClass(generateAdapter = true)
data class BoardPoint(
    val x: Float,
    val y: Float
)

@JsonClass(generateAdapter = true)
data class PcbPad(
    val number: String,
    val localX: Float, // mm from component center
    val localY: Float, // mm from component center
    val widthMm: Float,
    val heightMm: Float,
    val drillMm: Float, // 0f for SMD pads
    val shape: PadShape = PadShape.CIRCLE,
    val netName: String = ""
)

@JsonClass(generateAdapter = true)
data class SilkscreenRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

@JsonClass(generateAdapter = true)
data class PcbComponent(
    val id: String = UUID.randomUUID().toString(),
    val footprintId: String,
    val designator: String,
    val value: String,
    val x: Float, // mm from board top-left
    val y: Float, // mm from board top-left
    val rotationDeg: Int = 0, // 0, 90, 180, 270
    val layer: TraceLayer = TraceLayer.TOP,
    val courtyardWidthMm: Float,
    val courtyardHeightMm: Float,
    val silkRect: SilkscreenRect? = null,
    val isLocked: Boolean = false,
    val pads: List<PcbPad> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PcbTrace(
    val id: String = UUID.randomUUID().toString(),
    val netName: String = "",
    val layer: TraceLayer = TraceLayer.TOP,
    val widthMm: Float = 0.4f,
    val points: List<BoardPoint> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PcbVia(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val outerDiameterMm: Float = 0.8f,
    val drillMm: Float = 0.4f,
    val netName: String = ""
)

@JsonClass(generateAdapter = true)
data class MountingHole(
    val x: Float,
    val y: Float,
    val drillMm: Float = 3.2f
)

@JsonClass(generateAdapter = true)
data class DesignRules(
    val minClearanceMm: Float = 0.2f,
    val minTraceWidthMm: Float = 0.2f,
    val edgeClearanceMm: Float = 0.5f
)

@JsonClass(generateAdapter = true)
data class PcbBoard(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val widthMm: Float = 50f,
    val heightMm: Float = 35f,
    val cornerRadiusMm: Float = 2f,
    val maskColor: SolderMaskColor = SolderMaskColor.EMERALD,
    val components: List<PcbComponent> = emptyList(),
    val traces: List<PcbTrace> = emptyList(),
    val vias: List<PcbVia> = emptyList(),
    val mountingHoles: List<MountingHole> = emptyList(),
    val rules: DesignRules = DesignRules(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class LayerVisibility(
    val topCopper: Boolean = true,
    val bottomCopper: Boolean = true,
    val silkscreen: Boolean = true,
    val pads: Boolean = true,
    val ratsnest: Boolean = true,
    val courtyard: Boolean = true,
    val boardOutline: Boolean = true,
    val grid: Boolean = true
)

data class Airwire(
    val netName: String,
    val start: BoardPoint,
    val end: BoardPoint,
    val startLabel: String,
    val endLabel: String
)

enum class DrcSeverity { ERROR, WARNING }

enum class DrcType {
    CLEARANCE_VIOLATION,
    COURTYARD_OVERLAP,
    BOARD_OUT_OF_BOUNDS,
    UNROUTED_NET,
    THIN_TRACE
}

data class DrcIssue(
    val id: String = UUID.randomUUID().toString(),
    val type: DrcType,
    val severity: DrcSeverity,
    val titleEn: String,
    val titleBn: String,
    val description: String,
    val location: BoardPoint
)

data class MeasurementLine(
    val start: BoardPoint,
    val end: BoardPoint
)
