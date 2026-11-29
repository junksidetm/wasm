package com.mrdartsidetm.wasm.util

import kotlin.math.min

/**
 * Pure-Kotlin geometry engine derived from the Figma `Chat Bubble` SVG (`475 x 135`, body `432 x 133`, `rx = 16`).
 *
 * Keeps the sweeping top-corner tail at a constant aspect-ratio-locked size while allowing the
 * rectangular body (`16.dp` corner radius) to grow dynamically to fit any message text or media.
 */
object WasmChatBubbleGeometry {

    // Exact SVG measurements relative to (bodyRight, bodyTop) for the outgoing top-right tail
    const val CORNER_RADIUS_DP = 16f
    const val MESSAGE_AREA_HORIZONTAL_PADDING_DP = 10f
    const val MESSAGE_AREA_TOP_PADDING_DP = 9f
    const val FOOTER_TOP_SPACING_DP = 3f
    const val FOOTER_END_PADDING_DP = 9f
    const val FOOTER_BOTTOM_PADDING_DP = 5f

    // Compact tail scale (~13.5dp protrusion x 11.1dp drop) keeping exact SVG aspect ratio and tight edge alignment
    const val DEFAULT_TAIL_SCALE = 0.32f

    // Raw SVG tail offsets (in SVG units where rx = 16)
    const val RAW_TAIL_START_INSET = 28.771f
    const val RAW_TAIL_PROTRUSION_MAX = 42.300f
    const val RAW_TAIL_TOP_RISE = 1.34062f
    const val RAW_TAIL_DROP = 34.71578f

    const val RAW_C1_X1 = -7.421f
    const val RAW_C1_Y1 = -0.76805f
    const val RAW_C1_X2 = 29.969f
    const val RAW_C1_Y2 = -1.92003f
    const val RAW_C1_EX = 40.500f
    const val RAW_C1_EY = -1.000f

    const val RAW_C2_X1 = 49.165f
    const val RAW_C2_Y1 = -0.24293f
    const val RAW_C2_X2 = 25.051f
    const val RAW_C2_Y2 = 14.09408f
    const val RAW_C2_EX = 0f
    const val RAW_C2_EY = 34.71578f

    data class TailMetricsPx(
        val bodyRight: Float,
        val bodyTop: Float,
        val bodyBottom: Float,
        val cornerRadius: Float,
        val tailProtrusion: Float,
        val tailStartX: Float,
        val tailEndY: Float,
        val c1x1: Float,
        val c1y1: Float,
        val c1x2: Float,
        val c1y2: Float,
        val c1ex: Float,
        val c1ey: Float,
        val c2x1: Float,
        val c2y1: Float,
        val c2x2: Float,
        val c2y2: Float,
        val c2ex: Float,
        val c2ey: Float
    )

    fun tailProtrusionDp(tailScale: Float = DEFAULT_TAIL_SCALE): Float =
        RAW_TAIL_PROTRUSION_MAX * tailScale

    fun tailTopRiseDp(tailScale: Float = DEFAULT_TAIL_SCALE): Float =
        RAW_TAIL_TOP_RISE * tailScale

    /**
     * Computes exact outgoing (tail-on-right) control points in pixel space `[0..width, 0..height]`.
     * Clamps horizontal inset and vertical drop only if the bubble is smaller than minimum safe bounds,
     * preserving the SVG tail aspect ratio for all normal message bubbles.
     */
    fun computeOutgoingTailMetrics(
        width: Float,
        height: Float,
        cornerRadiusPx: Float,
        density: Float,
        tailScale: Float = DEFAULT_TAIL_SCALE
    ): TailMetricsPx {
        val baseScale = (tailScale * density).coerceAtLeast(0.01f)
        val rawProtrusion = RAW_TAIL_PROTRUSION_MAX * baseScale
        val protrusion = rawProtrusion.coerceAtMost((width * 0.45f).coerceAtLeast(1f))
        val effectiveProtrusionScale = protrusion / RAW_TAIL_PROTRUSION_MAX

        val bodyRight = (width - protrusion).coerceAtLeast(2f)
        val r = cornerRadiusPx.coerceAtMost(min(bodyRight * 0.48f, height * 0.48f))

        val maxTopRise = (height - r) * 0.12f
        val topRise = (RAW_TAIL_TOP_RISE * effectiveProtrusionScale).coerceAtMost(maxTopRise.coerceAtLeast(0f))
        val bodyTop = topRise
        val bodyBottom = height

        val maxSafeInset = (bodyRight - r).coerceAtLeast(1f)
        val maxSafeDrop = (bodyBottom - bodyTop - r).coerceAtLeast(1f)

        val insetScale = min(effectiveProtrusionScale, maxSafeInset / RAW_TAIL_START_INSET)
        val dropScale = min(effectiveProtrusionScale, maxSafeDrop / RAW_TAIL_DROP)

        return TailMetricsPx(
            bodyRight = bodyRight,
            bodyTop = bodyTop,
            bodyBottom = bodyBottom,
            cornerRadius = r,
            tailProtrusion = protrusion,
            tailStartX = bodyRight - RAW_TAIL_START_INSET * insetScale,
            tailEndY = bodyTop + RAW_TAIL_DROP * dropScale,
            c1x1 = bodyRight + RAW_C1_X1 * insetScale,
            c1y1 = bodyTop + RAW_C1_Y1 * effectiveProtrusionScale,
            c1x2 = bodyRight + RAW_C1_X2 * effectiveProtrusionScale,
            c1y2 = bodyTop + RAW_C1_Y2 * effectiveProtrusionScale,
            c1ex = bodyRight + RAW_C1_EX * effectiveProtrusionScale,
            c1ey = bodyTop + RAW_C1_EY * effectiveProtrusionScale,
            c2x1 = bodyRight + RAW_C2_X1 * effectiveProtrusionScale,
            c2y1 = bodyTop + RAW_C2_Y1 * effectiveProtrusionScale,
            c2x2 = bodyRight + RAW_C2_X2 * effectiveProtrusionScale,
            c2y2 = bodyTop + RAW_C2_Y2 * dropScale,
            c2ex = bodyRight + RAW_C2_EX * effectiveProtrusionScale,
            c2ey = bodyTop + RAW_C2_EY * dropScale
        )
    }
}
