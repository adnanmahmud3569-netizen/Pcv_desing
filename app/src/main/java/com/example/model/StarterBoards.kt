package com.example.model

object StarterBoards {

    fun createAll(): List<PcbBoard> = listOf(
        createNe555Blinker(),
        createPowerRegulator()
    )

    private fun createNe555Blinker(): PcbBoard {
        val j1 = FootprintLibrary.findById("HDR_1X2")!!.instantiate(
            designator = "J1", value = "9V IN", x = 6f, y = 18f
        ).copy(
            pads = FootprintLibrary.findById("HDR_1X2")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "VCC" else "GND")
            }
        )

        val u1 = FootprintLibrary.findById("DIP_8")!!.instantiate(
            designator = "U1", value = "NE555", x = 23f, y = 17.5f
        ).copy(
            pads = FootprintLibrary.findById("DIP_8")!!.pads.mapIndexed { i, p ->
                val net = when (i + 1) {
                    1 -> "GND"
                    2 -> "TRIG"
                    3 -> "OUT"
                    4 -> "VCC"
                    5 -> "CTRL"
                    6 -> "TRIG"
                    7 -> "DIS"
                    8 -> "VCC"
                    else -> ""
                }
                p.copy(netName = net)
            }
        )

        val r1 = FootprintLibrary.findById("R_AXIAL_10MM")!!.instantiate(
            designator = "R1", value = "10kΩ", x = 23f, y = 7f
        ).copy(
            pads = FootprintLibrary.findById("R_AXIAL_10MM")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "VCC" else "DIS")
            }
        )

        val r2 = FootprintLibrary.findById("R_AXIAL_10MM")!!.instantiate(
            designator = "R2", value = "470Ω", x = 35f, y = 10f, rotationDeg = 90
        ).copy(
            pads = FootprintLibrary.findById("R_AXIAL_10MM")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "OUT" else "LED_A")
            }
        )

        val c1 = FootprintLibrary.findById("C_ELEC_D5")!!.instantiate(
            designator = "C1", value = "47µF", x = 14f, y = 27f
        ).copy(
            pads = FootprintLibrary.findById("C_ELEC_D5")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "TRIG" else "GND")
            }
        )

        val led1 = FootprintLibrary.findById("LED_5MM")!!.instantiate(
            designator = "LED1", value = "RED", x = 39f, y = 23f
        ).copy(
            pads = FootprintLibrary.findById("LED_5MM")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "LED_A" else "GND")
            }
        )

        // Partial real copper routing so users see both routed traces & live ratsnest airwires
        val traces = listOf(
            PcbTrace(
                netName = "VCC",
                layer = TraceLayer.TOP,
                widthMm = 0.6f,
                points = listOf(
                    BoardPoint(6f, 16.73f),
                    BoardPoint(6f, 7f),
                    BoardPoint(17.92f, 7f)
                )
            ),
            PcbTrace(
                netName = "GND",
                layer = TraceLayer.BOTTOM,
                widthMm = 0.6f,
                points = listOf(
                    BoardPoint(6f, 19.27f),
                    BoardPoint(6f, 29f),
                    BoardPoint(15.27f, 29f),
                    BoardPoint(15.27f, 27f)
                )
            ),
            PcbTrace(
                netName = "OUT",
                layer = TraceLayer.TOP,
                widthMm = 0.4f,
                points = listOf(
                    BoardPoint(19.19f, 18.77f),
                    BoardPoint(14f, 18.77f),
                    BoardPoint(14f, 13f),
                    BoardPoint(28f, 13f)
                )
            ),
            PcbTrace(
                netName = "LED_A",
                layer = TraceLayer.TOP,
                widthMm = 0.4f,
                points = listOf(
                    BoardPoint(35f, 15.08f),
                    BoardPoint(35f, 23f),
                    BoardPoint(37.73f, 23f)
                )
            )
        )

        val vias = listOf(
            PcbVia(x = 28f, y = 13f, outerDiameterMm = 0.9f, drillMm = 0.45f, netName = "OUT")
        )

        return PcbBoard(
            id = "starter-ne555",
            name = "NE555 LED Blinker",
            widthMm = 48f,
            heightMm = 35f,
            cornerRadiusMm = 2.5f,
            maskColor = SolderMaskColor.EMERALD,
            components = listOf(j1, u1, r1, r2, c1, led1),
            traces = traces,
            vias = vias,
            mountingHoles = listOf(
                MountingHole(3.5f, 3.5f),
                MountingHole(44.5f, 3.5f),
                MountingHole(3.5f, 31.5f),
                MountingHole(44.5f, 31.5f)
            )
        )
    }

    private fun createPowerRegulator(): PcbBoard {
        val jIn = FootprintLibrary.findById("HDR_1X2")!!.instantiate(
            designator = "J1", value = "12V IN", x = 5.5f, y = 15f
        ).copy(
            pads = FootprintLibrary.findById("HDR_1X2")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "VIN" else "GND")
            }
        )

        val d1 = FootprintLibrary.findById("D_DO41")!!.instantiate(
            designator = "D1", value = "1N4007", x = 14f, y = 9f
        ).copy(
            pads = FootprintLibrary.findById("D_DO41")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "VPROT" else "VIN")
            }
        )

        val u1 = FootprintLibrary.findById("TO_220")!!.instantiate(
            designator = "U1", value = "LM7805", x = 21f, y = 15f
        ).copy(
            pads = FootprintLibrary.findById("TO_220")!!.pads.mapIndexed { i, p ->
                val net = when (i) {
                    0 -> "VPROT"
                    1 -> "GND"
                    else -> "5V"
                }
                p.copy(netName = net)
            }
        )

        val cIn = FootprintLibrary.findById("C_ELEC_D5")!!.instantiate(
            designator = "C1", value = "470µF", x = 13f, y = 21f
        ).copy(
            pads = FootprintLibrary.findById("C_ELEC_D5")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "VPROT" else "GND")
            }
        )

        val cOut = FootprintLibrary.findById("C_DISC_5MM")!!.instantiate(
            designator = "C2", value = "100nF", x = 29f, y = 21f
        ).copy(
            pads = FootprintLibrary.findById("C_DISC_5MM")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "5V" else "GND")
            }
        )

        val jOut = FootprintLibrary.findById("HDR_1X2")!!.instantiate(
            designator = "J2", value = "5V OUT", x = 35.5f, y = 15f
        ).copy(
            pads = FootprintLibrary.findById("HDR_1X2")!!.pads.mapIndexed { i, p ->
                p.copy(netName = if (i == 0) "5V" else "GND")
            }
        )

        val traces = listOf(
            PcbTrace(
                netName = "VIN",
                layer = TraceLayer.TOP,
                widthMm = 0.8f,
                points = listOf(
                    BoardPoint(5.5f, 13.73f),
                    BoardPoint(5.5f, 9f),
                    BoardPoint(19.08f, 9f)
                )
            ),
            PcbTrace(
                netName = "VPROT",
                layer = TraceLayer.TOP,
                widthMm = 0.8f,
                points = listOf(
                    BoardPoint(8.92f, 9f),
                    BoardPoint(8.92f, 12f),
                    BoardPoint(18.46f, 12f),
                    BoardPoint(18.46f, 15.5f)
                )
            ),
            PcbTrace(
                netName = "5V",
                layer = TraceLayer.TOP,
                widthMm = 0.8f,
                points = listOf(
                    BoardPoint(23.54f, 15.5f),
                    BoardPoint(26.46f, 15.5f),
                    BoardPoint(26.46f, 21f),
                    BoardPoint(26.46f, 13.73f),
                    BoardPoint(35.5f, 13.73f)
                )
            ),
            PcbTrace(
                netName = "GND",
                layer = TraceLayer.BOTTOM,
                widthMm = 1.0f,
                points = listOf(
                    BoardPoint(5.5f, 16.27f),
                    BoardPoint(14.27f, 21f),
                    BoardPoint(21f, 15.5f),
                    BoardPoint(31.54f, 21f),
                    BoardPoint(35.5f, 16.27f)
                )
            )
        )

        return PcbBoard(
            id = "starter-lm7805",
            name = "5V Power Regulator",
            widthMm = 42f,
            heightMm = 30f,
            cornerRadiusMm = 2f,
            maskColor = SolderMaskColor.ROYAL_BLUE,
            components = listOf(jIn, d1, u1, cIn, cOut, jOut),
            traces = traces,
            vias = emptyList(),
            mountingHoles = listOf(
                MountingHole(3f, 3f),
                MountingHole(39f, 3f),
                MountingHole(3f, 27f),
                MountingHole(39f, 27f)
            )
        )
    }
}
