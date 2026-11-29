package com.mrdartsidetm.wasm.ui.components

import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mrdartsidetm.wasm.util.WasmChatBubbleGeometry

object WasmChatBubbleMetrics {
    val CornerRadius: Dp = WasmChatBubbleGeometry.CORNER_RADIUS_DP.dp
    val TailProtrusion: Dp = WasmChatBubbleGeometry.tailProtrusionDp().dp
    val TailTopRise: Dp = WasmChatBubbleGeometry.tailTopRiseDp().dp
    val MessageAreaHorizontalPadding: Dp = WasmChatBubbleGeometry.MESSAGE_AREA_HORIZONTAL_PADDING_DP.dp
    val MessageAreaTopPadding: Dp = WasmChatBubbleGeometry.MESSAGE_AREA_TOP_PADDING_DP.dp
    val FooterTopSpacing: Dp = WasmChatBubbleGeometry.FOOTER_TOP_SPACING_DP.dp
    val FooterEndPadding: Dp = WasmChatBubbleGeometry.FOOTER_END_PADDING_DP.dp
    val FooterBottomPadding: Dp = WasmChatBubbleGeometry.FOOTER_BOTTOM_PADDING_DP.dp
}

/**
 * Custom Figma speech-bubble [Shape]:
 * - When [hasTail] is true (first message in a sender run), renders the exact sweeping top-corner tail
 *   anchored at a fixed aspect-ratio size while the `16.dp`-rounded rectangular body scales freely.
 * - When [hasTail] is false (subsequent messages from the same sender without a break), renders a
 *   clean `16.dp` rounded rectangle.
 */
class WasmChatBubbleShape(
    private val isOutgoing: Boolean,
    private val hasTail: Boolean,
    private val cornerRadius: Dp = WasmChatBubbleMetrics.CornerRadius,
    private val tailScale: Float = WasmChatBubbleGeometry.DEFAULT_TAIL_SCALE
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radiusPx = with(density) { cornerRadius.toPx() }
        if (!hasTail || size.width <= 0f || size.height <= 0f) {
            val r = radiusPx.coerceAtMost(minOf(size.width, size.height) * 0.5f)
            return Outline.Rounded(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = CornerRadius(r, r)
                )
            )
        }

        val m = WasmChatBubbleGeometry.computeOutgoingTailMetrics(
            width = size.width,
            height = size.height,
            cornerRadiusPx = radiusPx,
            density = density.density,
            tailScale = tailScale
        )

        val r = m.cornerRadius
        val path = Path().apply {
            // Start after top-left corner arc
            moveTo(r, m.bodyTop)
            // Straight top edge to tail root
            lineTo(m.tailStartX, m.bodyTop)
            // Sweeping upper tail curve to tip
            cubicTo(m.c1x1, m.c1y1, m.c1x2, m.c1y2, m.c1ex, m.c1ey)
            // Underside tail curve back down to body right edge
            cubicTo(m.c2x1, m.c2y1, m.c2x2, m.c2y2, m.c2ex, m.c2ey)
            // Right edge down to bottom-right corner
            lineTo(m.bodyRight, m.bodyBottom - r)
            arcTo(
                rect = Rect(m.bodyRight - 2f * r, m.bodyBottom - 2f * r, m.bodyRight, m.bodyBottom),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            // Bottom edge to bottom-left corner
            lineTo(r, m.bodyBottom)
            arcTo(
                rect = Rect(0f, m.bodyBottom - 2f * r, 2f * r, m.bodyBottom),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            // Left edge to top-left corner
            lineTo(0f, m.bodyTop + r)
            arcTo(
                rect = Rect(0f, m.bodyTop, 2f * r, m.bodyTop + 2f * r),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            close()
        }

        val tailOnRight = if (layoutDirection == LayoutDirection.Ltr) isOutgoing else !isOutgoing
        if (!tailOnRight) {
            val matrix = Matrix().apply {
                setScale(-1f, 1f)
                postTranslate(size.width, 0f)
            }
            path.asAndroidPath().transform(matrix)
        }

        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is WasmChatBubbleShape) return false
        return isOutgoing == other.isOutgoing &&
            hasTail == other.hasTail &&
            cornerRadius == other.cornerRadius &&
            tailScale == other.tailScale
    }

    override fun hashCode(): Int {
        var result = isOutgoing.hashCode()
        result = 31 * result + hasTail.hashCode()
        result = 31 * result + cornerRadius.hashCode()
        result = 31 * result + tailScale.hashCode()
        return result
    }
}

/**
 * Shared chat bubble container used by both WhatsApp and Instagram chat screens.
 *
 * - First message in a consecutive sender block (`isFirstInGroup == true`) uses [WasmChatBubbleShape]
 *   with the aspect-ratio-locked Figma tail protruding into the outer margin.
 * - Subsequent messages from the same sender without a break (`isFirstInGroup == false`) render as a
 *   `16.dp` rounded rectangle aligned vertically with the body of the first message.
 * - Message text and attachments sit strictly inside the `Mesage Area` bounds (`14.dp` horizontal,
 *   `13.dp` top) without drawing any inner white placeholder rectangle, while the timestamp/ticks
 *   sit in the bottom footer strip.
 */
@Composable
fun WasmChatBubbleContainer(
    isOutgoing: Boolean,
    isFirstInGroup: Boolean,
    backgroundColor: Color = Color.Unspecified,
    backgroundBrush: Brush? = null,
    hasFooter: Boolean = true,
    modifier: Modifier = Modifier,
    minBodyWidth: Dp = 88.dp,
    maxBodyWidth: Dp = 286.dp,
    footer: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val tailProtrusion = WasmChatBubbleMetrics.TailProtrusion
    val topRise = if (isFirstInGroup) WasmChatBubbleMetrics.TailTopRise else 0.dp
    val bubbleShape = remember(isOutgoing, isFirstInGroup) {
        if (isFirstInGroup) {
            WasmChatBubbleShape(isOutgoing = isOutgoing, hasTail = true)
        } else {
            RoundedCornerShape(WasmChatBubbleMetrics.CornerRadius)
        }
    }

    val outerMarginModifier = if (!isFirstInGroup) {
        Modifier.padding(
            start = if (isOutgoing) 0.dp else tailProtrusion,
            end = if (isOutgoing) tailProtrusion else 0.dp
        )
    } else {
        Modifier
    }

    val innerTailPaddingModifier = if (isFirstInGroup) {
        Modifier.padding(
            start = if (isOutgoing) 0.dp else tailProtrusion,
            end = if (isOutgoing) tailProtrusion else 0.dp
        )
    } else {
        Modifier
    }

    val backgroundModifier = if (backgroundBrush != null) {
        Modifier.background(backgroundBrush)
    } else {
        Modifier.background(backgroundColor)
    }

    Box(
        modifier = modifier
            .then(outerMarginModifier)
            .clip(bubbleShape)
            .then(backgroundModifier)
    ) {
        Column(
            modifier = Modifier
                .then(innerTailPaddingModifier)
                .widthIn(min = minBodyWidth, max = maxBodyWidth)
        ) {
            Column(
                modifier = Modifier.padding(
                    start = WasmChatBubbleMetrics.MessageAreaHorizontalPadding,
                    end = WasmChatBubbleMetrics.MessageAreaHorizontalPadding,
                    top = WasmChatBubbleMetrics.MessageAreaTopPadding + topRise,
                    bottom = if (hasFooter) 0.dp else WasmChatBubbleMetrics.MessageAreaTopPadding
                ),
                content = content
            )

            if (hasFooter) {
                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(
                            start = WasmChatBubbleMetrics.MessageAreaHorizontalPadding,
                            end = WasmChatBubbleMetrics.FooterEndPadding,
                            top = WasmChatBubbleMetrics.FooterTopSpacing,
                            bottom = WasmChatBubbleMetrics.FooterBottomPadding
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    content = footer
                )
            }
        }
    }
}

private const val DOUBLE_TICK_VIEWBOX_WIDTH = 19.6f
private const val DOUBLE_TICK_VIEWBOX_HEIGHT = 14.8f

// Exact SVG paths from Double Tick (stroke0_2095_919 & stroke2_2095_919), shifted by (-404.0, -117.3)
private const val DOUBLE_TICK_RIGHT_PATH =
    "M17.598 1.244C17.762 1.022 18.075 0.974 18.297 1.138C18.519 1.302 18.566 1.616 18.402 1.838L9.557 13.804L4.646 8.894L5.354 8.187L9.442 12.276L17.598 1.244Z"
private const val DOUBLE_TICK_LEFT_PATH =
    "M13.951 1.244C14.115 1.022 14.428 0.974 14.65 1.138C14.872 1.302 14.92 1.615 14.756 1.837L5.91 13.804L1 8.894L1.707 8.187L5.796 12.276L13.951 1.244Z"

/**
 * Exact Figma `Double Tick` icon with crisp outer cutout stroke separating the two overlapping checkmarks.
 */
@Composable
fun WasmDoubleTick(
    tickColor: Color = Color(0xFF0078D4),
    outlineColor: Color = Color.White,
    modifier: Modifier = Modifier.size(width = 18.dp, height = 13.5.dp)
) {
    val rightTickPath = remember { PathParser().parsePathString(DOUBLE_TICK_RIGHT_PATH).toPath() }
    val leftTickPath = remember { PathParser().parsePathString(DOUBLE_TICK_LEFT_PATH).toPath() }

    Canvas(
        modifier = modifier.semantics { contentDescription = "Read" }
    ) {
        val sx = size.width / DOUBLE_TICK_VIEWBOX_WIDTH
        val sy = size.height / DOUBLE_TICK_VIEWBOX_HEIGHT
        val strokeStyle = Stroke(
            width = 2.0f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        withTransform({
            scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
        }) {
            drawPath(path = rightTickPath, color = outlineColor, style = strokeStyle)
            drawPath(path = rightTickPath, color = tickColor)
            drawPath(path = leftTickPath, color = outlineColor, style = strokeStyle)
            drawPath(path = leftTickPath, color = tickColor)
        }
    }
}
