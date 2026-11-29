package com.mrdartsidetm.wasm.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [WasmChatBubbleGeometry] verifying fixed SVG tail aspect ratio,
 * dynamic rectangular body expansion, and corner-safe clamping on compact bubbles.
 */
class WasmChatBubbleGeometryTest {

    @Test
    fun testTailSizeRemainsFixedRegardlessOfBubbleBodySize() {
        val density = 3.0f
        val cornerPx = WasmChatBubbleGeometry.CORNER_RADIUS_DP * density

        val shortBubble = WasmChatBubbleGeometry.computeOutgoingTailMetrics(
            width = 360f,
            height = 180f,
            cornerRadiusPx = cornerPx,
            density = density
        )
        val wideTallBubble = WasmChatBubbleGeometry.computeOutgoingTailMetrics(
            width = 960f,
            height = 720f,
            cornerRadiusPx = cornerPx,
            density = density
        )

        // Tail protrusion and tail drop must stay constant as the message rectangle grows
        assertEquals(shortBubble.tailProtrusion, wideTallBubble.tailProtrusion, 0.001f)
        assertEquals(
            shortBubble.tailEndY - shortBubble.bodyTop,
            wideTallBubble.tailEndY - wideTallBubble.bodyTop,
            0.001f
        )
        assertEquals(
            shortBubble.bodyRight - shortBubble.tailStartX,
            wideTallBubble.bodyRight - wideTallBubble.tailStartX,
            0.001f
        )
    }

    @Test
    fun testTailPreservesExactSvgAspectRatio() {
        val density = 2.0f
        val cornerPx = WasmChatBubbleGeometry.CORNER_RADIUS_DP * density
        val m = WasmChatBubbleGeometry.computeOutgoingTailMetrics(
            width = 600f,
            height = 280f,
            cornerRadiusPx = cornerPx,
            density = density
        )

        val expectedRatio = WasmChatBubbleGeometry.RAW_TAIL_PROTRUSION_MAX / WasmChatBubbleGeometry.RAW_TAIL_DROP
        val actualRatio = m.tailProtrusion / (m.tailEndY - m.bodyTop)
        assertEquals(expectedRatio, actualRatio, 0.001f)
    }

    @Test
    fun testCompactBubbleClampsTailBeforeCornerOverlap() {
        val density = 3.0f
        val cornerPx = WasmChatBubbleGeometry.CORNER_RADIUS_DP * density
        val tiny = WasmChatBubbleGeometry.computeOutgoingTailMetrics(
            width = 160f,
            height = 110f,
            cornerRadiusPx = cornerPx,
            density = density
        )

        assertTrue("Tail start must stay right of top-left corner arc", tiny.tailStartX >= tiny.cornerRadius)
        assertTrue("Tail end must stay above bottom-right corner arc", tiny.tailEndY <= tiny.bodyBottom - tiny.cornerRadius)
        assertTrue("Tip control point must remain within container width", tiny.c1ex <= 160f)
    }
}
