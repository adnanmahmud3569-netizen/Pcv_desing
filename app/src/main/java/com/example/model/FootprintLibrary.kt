package com.example.model

data class FootprintTemplate(
    val id: String,
    val name: String,
    val designatorPrefix: String,
    val defaultValue: String,
    val category: FootprintCategory,
    val description: String,
    val courtyardWidthMm: Float,
    val courtyardHeightMm: Float,
    val silkRect: SilkscreenRect?,
    val pads: List<PcbPad>
) {
    fun instantiate(
        designator: String,
        x: Float,
        y: Float,
        rotationDeg: Int = 0,
        layer: TraceLayer = TraceLayer.TOP,
        value: String = defaultValue
    ): PcbComponent = PcbComponent(
        footprintId = id,
        designator = designator,
        value = value,
        x = x,
        y = y,
        rotationDeg = rotationDeg,
        layer = layer,
        courtyardWidthMm = courtyardWidthMm,
        courtyardHeightMm = courtyardHeightMm,
        silkRect = silkRect,
        pads = pads.map { it.copy() }
    )
}

object FootprintLibrary {

    private fun dipPads(pinCount: Int, rowSpacingMm: Float = 7.62f, pitchMm: Float = 2.54f): List<PcbPad> {
        val halfPins = pinCount / 2
        val halfHeight = ((halfPins - 1) * pitchMm) / 2f
        val list = mutableListOf<PcbPad>()
        for (i in 0 until halfPins) {
            val py = -halfHeight + i * pitchMm
            list.add(
                PcbPad(
                    number = "${i + 1}",
                    localX = -rowSpacingMm / 2f,
                    localY = py,
                    widthMm = 1.6f,
                    heightMm = 1.6f,
                    drillMm = 0.8f,
                    shape = if (i == 0) PadShape.RECT else PadShape.CIRCLE
                )
            )
        }
        for (i in 0 until halfPins) {
            val py = halfHeight - i * pitchMm
            list.add(
                PcbPad(
                    number = "${halfPins + i + 1}",
                    localX = rowSpacingMm / 2f,
                    localY = py,
                    widthMm = 1.6f,
                    heightMm = 1.6f,
                    drillMm = 0.8f,
                    shape = PadShape.CIRCLE
                )
            )
        }
        return list
    }

    private fun headerPads(pinCount: Int, pitchMm: Float = 2.54f): List<PcbPad> {
        val half = ((pinCount - 1) * pitchMm) / 2f
        return (0 until pinCount).map { i ->
            PcbPad(
                number = "${i + 1}",
                localX = 0f,
                localY = -half + i * pitchMm,
                widthMm = 1.7f,
                heightMm = 1.7f,
                drillMm = 1.0f,
                shape = if (i == 0) PadShape.RECT else PadShape.CIRCLE
            )
        }
    }

    val templates: List<FootprintTemplate> = listOf(
        // Passive
        FootprintTemplate(
            id = "R_AXIAL_10MM",
            name = "Resistor Axial",
            designatorPrefix = "R",
            defaultValue = "10kΩ",
            category = FootprintCategory.PASSIVE,
            description = "THT 1/4W · 10.16mm pitch",
            courtyardWidthMm = 12.6f,
            courtyardHeightMm = 3.6f,
            silkRect = SilkscreenRect(-3.4f, -1.2f, 6.8f, 2.4f),
            pads = listOf(
                PcbPad("1", -5.08f, 0f, 1.6f, 1.6f, 0.8f, PadShape.CIRCLE),
                PcbPad("2", 5.08f, 0f, 1.6f, 1.6f, 0.8f, PadShape.CIRCLE)
            )
        ),
        FootprintTemplate(
            id = "R_0805",
            name = "Resistor 0805",
            designatorPrefix = "R",
            defaultValue = "1kΩ",
            category = FootprintCategory.PASSIVE,
            description = "SMD 2012 metric · 2 pads",
            courtyardWidthMm = 3.6f,
            courtyardHeightMm = 2.0f,
            silkRect = SilkscreenRect(-0.9f, -0.7f, 1.8f, 1.4f),
            pads = listOf(
                PcbPad("1", -0.95f, 0f, 1.0f, 1.3f, 0f, PadShape.RECT),
                PcbPad("2", 0.95f, 0f, 1.0f, 1.3f, 0f, PadShape.RECT)
            )
        ),
        FootprintTemplate(
            id = "C_DISC_5MM",
            name = "Cap Ceramic Disc",
            designatorPrefix = "C",
            defaultValue = "100nF",
            category = FootprintCategory.PASSIVE,
            description = "THT ceramic · 5.08mm pitch",
            courtyardWidthMm = 7.4f,
            courtyardHeightMm = 3.4f,
            silkRect = SilkscreenRect(-2.6f, -1.3f, 5.2f, 2.6f),
            pads = listOf(
                PcbPad("1", -2.54f, 0f, 1.5f, 1.5f, 0.7f, PadShape.CIRCLE),
                PcbPad("2", 2.54f, 0f, 1.5f, 1.5f, 0.7f, PadShape.CIRCLE)
            )
        ),
        FootprintTemplate(
            id = "C_ELEC_D5",
            name = "Cap Electrolytic",
            designatorPrefix = "C",
            defaultValue = "100µF",
            category = FootprintCategory.PASSIVE,
            description = "THT radial Ø5mm · 2.54mm pitch",
            courtyardWidthMm = 5.6f,
            courtyardHeightMm = 5.6f,
            silkRect = SilkscreenRect(-2.5f, -2.5f, 5.0f, 5.0f),
            pads = listOf(
                PcbPad("+", -1.27f, 0f, 1.5f, 1.5f, 0.8f, PadShape.RECT),
                PcbPad("-", 1.27f, 0f, 1.5f, 1.5f, 0.8f, PadShape.CIRCLE)
            )
        ),
        FootprintTemplate(
            id = "C_0805",
            name = "Cap SMD 0805",
            designatorPrefix = "C",
            defaultValue = "10µF",
            category = FootprintCategory.PASSIVE,
            description = "SMD 2012 metric · 2 pads",
            courtyardWidthMm = 3.6f,
            courtyardHeightMm = 2.0f,
            silkRect = SilkscreenRect(-0.9f, -0.7f, 1.8f, 1.4f),
            pads = listOf(
                PcbPad("1", -0.95f, 0f, 1.0f, 1.3f, 0f, PadShape.RECT),
                PcbPad("2", 0.95f, 0f, 1.0f, 1.3f, 0f, PadShape.RECT)
            )
        ),
        // Semiconductors
        FootprintTemplate(
            id = "LED_5MM",
            name = "LED 5mm THT",
            designatorPrefix = "LED",
            defaultValue = "RED",
            category = FootprintCategory.SEMICONDUCTOR,
            description = "THT Ø5mm · 2.54mm pitch",
            courtyardWidthMm = 6.2f,
            courtyardHeightMm = 6.2f,
            silkRect = SilkscreenRect(-2.7f, -2.7f, 5.4f, 5.4f),
            pads = listOf(
                PcbPad("A", -1.27f, 0f, 1.6f, 1.6f, 0.8f, PadShape.CIRCLE),
                PcbPad("K", 1.27f, 0f, 1.6f, 1.6f, 0.8f, PadShape.RECT)
            )
        ),
        FootprintTemplate(
            id = "LED_0805",
            name = "LED SMD 0805",
            designatorPrefix = "LED",
            defaultValue = "GRN",
            category = FootprintCategory.SEMICONDUCTOR,
            description = "SMD indicator LED",
            courtyardWidthMm = 3.8f,
            courtyardHeightMm = 2.2f,
            silkRect = SilkscreenRect(-0.9f, -0.7f, 1.8f, 1.4f),
            pads = listOf(
                PcbPad("A", -1.0f, 0f, 1.0f, 1.3f, 0f, PadShape.RECT),
                PcbPad("K", 1.0f, 0f, 1.0f, 1.3f, 0f, PadShape.RECT)
            )
        ),
        FootprintTemplate(
            id = "D_DO41",
            name = "Diode DO-41",
            designatorPrefix = "D",
            defaultValue = "1N4007",
            category = FootprintCategory.SEMICONDUCTOR,
            description = "THT power diode · 10.16mm",
            courtyardWidthMm = 12.6f,
            courtyardHeightMm = 3.8f,
            silkRect = SilkscreenRect(-3.2f, -1.4f, 6.4f, 2.8f),
            pads = listOf(
                PcbPad("K", -5.08f, 0f, 1.8f, 1.8f, 1.0f, PadShape.RECT),
                PcbPad("A", 5.08f, 0f, 1.8f, 1.8f, 1.0f, PadShape.CIRCLE)
            )
        ),
        FootprintTemplate(
            id = "TO_92",
            name = "Transistor TO-92",
            designatorPrefix = "Q",
            defaultValue = "2N2222",
            category = FootprintCategory.SEMICONDUCTOR,
            description = "THT NPN/PNP · 1.27mm offset",
            courtyardWidthMm = 5.4f,
            courtyardHeightMm = 4.6f,
            silkRect = SilkscreenRect(-2.4f, -2.0f, 4.8f, 4.0f),
            pads = listOf(
                PcbPad("1", -1.27f, 0.8f, 1.2f, 1.2f, 0.7f, PadShape.CIRCLE),
                PcbPad("2", 0f, -0.8f, 1.2f, 1.2f, 0.7f, PadShape.CIRCLE),
                PcbPad("3", 1.27f, 0.8f, 1.2f, 1.2f, 0.7f, PadShape.CIRCLE)
            )
        ),
        FootprintTemplate(
            id = "TO_220",
            name = "Regulator TO-220",
            designatorPrefix = "U",
            defaultValue = "LM7805",
            category = FootprintCategory.SEMICONDUCTOR,
            description = "THT 3-pin power · 2.54mm",
            courtyardWidthMm = 10.6f,
            courtyardHeightMm = 5.0f,
            silkRect = SilkscreenRect(-5.0f, -2.2f, 10.0f, 4.4f),
            pads = listOf(
                PcbPad("IN", -2.54f, 0.5f, 1.8f, 1.8f, 1.0f, PadShape.RECT),
                PcbPad("GND", 0f, 0.5f, 1.8f, 1.8f, 1.0f, PadShape.CIRCLE),
                PcbPad("OUT", 2.54f, 0.5f, 1.8f, 1.8f, 1.0f, PadShape.CIRCLE)
            )
        ),
        // ICs
        FootprintTemplate(
            id = "DIP_8",
            name = "IC DIP-8",
            designatorPrefix = "U",
            defaultValue = "NE555",
            category = FootprintCategory.IC,
            description = "8-pin DIP · 7.62mm row",
            courtyardWidthMm = 10.4f,
            courtyardHeightMm = 10.4f,
            silkRect = SilkscreenRect(-3.0f, -4.6f, 6.0f, 9.2f),
            pads = dipPads(8)
        ),
        FootprintTemplate(
            id = "DIP_16",
            name = "IC DIP-16",
            designatorPrefix = "U",
            defaultValue = "74HC595",
            category = FootprintCategory.IC,
            description = "16-pin DIP · 7.62mm row",
            courtyardWidthMm = 10.4f,
            courtyardHeightMm = 20.6f,
            silkRect = SilkscreenRect(-3.0f, -9.8f, 6.0f, 19.6f),
            pads = dipPads(16)
        ),
        FootprintTemplate(
            id = "SOIC_8",
            name = "IC SOIC-8",
            designatorPrefix = "U",
            defaultValue = "LM358",
            category = FootprintCategory.IC,
            description = "SMD 8-pin · 1.27mm pitch",
            courtyardWidthMm = 7.4f,
            courtyardHeightMm = 5.4f,
            silkRect = SilkscreenRect(-2.0f, -2.5f, 4.0f, 5.0f),
            pads = buildList {
                val ys = listOf(-1.905f, -0.635f, 0.635f, 1.905f)
                ys.forEachIndexed { idx, y ->
                    add(PcbPad("${idx + 1}", -2.6f, y, 1.5f, 0.65f, 0f, PadShape.RECT))
                }
                ys.reversed().forEachIndexed { idx, y ->
                    add(PcbPad("${idx + 5}", 2.6f, y, 1.5f, 0.65f, 0f, PadShape.RECT))
                }
            }
        ),
        // Connectors
        FootprintTemplate(
            id = "HDR_1X2",
            name = "Pin Header 1×2",
            designatorPrefix = "J",
            defaultValue = "PWR",
            category = FootprintCategory.CONNECTOR,
            description = "2.54mm pitch · 2 pins",
            courtyardWidthMm = 3.2f,
            courtyardHeightMm = 5.6f,
            silkRect = SilkscreenRect(-1.3f, -2.54f, 2.6f, 5.08f),
            pads = headerPads(2)
        ),
        FootprintTemplate(
            id = "HDR_1X4",
            name = "Pin Header 1×4",
            designatorPrefix = "J",
            defaultValue = "I2C",
            category = FootprintCategory.CONNECTOR,
            description = "2.54mm pitch · 4 pins",
            courtyardWidthMm = 3.2f,
            courtyardHeightMm = 10.6f,
            silkRect = SilkscreenRect(-1.3f, -5.08f, 2.6f, 10.16f),
            pads = headerPads(4)
        ),
        FootprintTemplate(
            id = "HDR_1X8",
            name = "Pin Header 1×8",
            designatorPrefix = "J",
            defaultValue = "BUS",
            category = FootprintCategory.CONNECTOR,
            description = "2.54mm pitch · 8 pins",
            courtyardWidthMm = 3.2f,
            courtyardHeightMm = 20.8f,
            silkRect = SilkscreenRect(-1.3f, -10.16f, 2.6f, 20.32f),
            pads = headerPads(8)
        ),
        FootprintTemplate(
            id = "SW_TACT",
            name = "Tactile Switch",
            designatorPrefix = "SW",
            defaultValue = "BTN",
            category = FootprintCategory.CONNECTOR,
            description = "6×6mm push button · 4 pins",
            courtyardWidthMm = 7.4f,
            courtyardHeightMm = 6.6f,
            silkRect = SilkscreenRect(-3.0f, -3.0f, 6.0f, 6.0f),
            pads = listOf(
                PcbPad("1", -3.25f, -2.25f, 1.6f, 1.6f, 1.0f, PadShape.CIRCLE),
                PcbPad("2", 3.25f, -2.25f, 1.6f, 1.6f, 1.0f, PadShape.CIRCLE),
                PcbPad("3", -3.25f, 2.25f, 1.6f, 1.6f, 1.0f, PadShape.CIRCLE),
                PcbPad("4", 3.25f, 2.25f, 1.6f, 1.6f, 1.0f, PadShape.CIRCLE)
            )
        ),
        // Mechanical
        FootprintTemplate(
            id = "HOLE_M3",
            name = "Mounting Hole M3",
            designatorPrefix = "H",
            defaultValue = "M3",
            category = FootprintCategory.MECHANICAL,
            description = "Ø3.2mm NPTH screw hole",
            courtyardWidthMm = 6.0f,
            courtyardHeightMm = 6.0f,
            silkRect = null,
            pads = listOf(
                PcbPad("1", 0f, 0f, 5.2f, 5.2f, 3.2f, PadShape.CIRCLE)
            )
        )
    )

    fun findById(id: String): FootprintTemplate? = templates.firstOrNull { it.id == id }
}
