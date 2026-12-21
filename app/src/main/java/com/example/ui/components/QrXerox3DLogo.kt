package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ButterYellow
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LightYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SunYellow
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight, smooth 3D-extruded QR Xerox logo.
 * Set [animate] = false for compact header/footer instances to keep cold-start frames fast.
 */
@Composable
fun QrXerox3DLogo(
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    interactive: Boolean = true,
    showOrbitRing: Boolean = true,
    showShadow: Boolean = true,
    animate: Boolean = true
) {
    val density = LocalDensity.current.density
    var spinTarget by remember { mutableFloatStateOf(0f) }
    val spinAngle by animateFloatAsState(
        targetValue = spinTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "logo_tap_spin"
    )

    val orbitPhase: Float
    val floatPhase: Float
    val sheenProgress: Float

    if (animate) {
        val transition = rememberInfiniteTransition(label = "qr_xerox_3d_logo")
        val animOrbit by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_phase"
        )
        val animFloat by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "float_phase"
        )
        val animSheen by transition.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sheen_sweep"
        )
        orbitPhase = animOrbit
        floatPhase = animFloat
        sheenProgress = animSheen
    } else {
        orbitPhase = 0.35f
        floatPhase = 0.5f
        sheenProgress = -2f
    }

    val tiltY = if (animate) sin(orbitPhase) * 16f + spinAngle else spinAngle
    val tiltX = if (animate) cos(orbitPhase * 0.9f) * 8f else 0f
    val floatOffsetY = if (animate) (floatPhase - 0.5f) * (size.value * 0.06f) else 0f
    val shadowScale = 0.88f + (1f - floatPhase) * 0.16f

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "QR Xerox animated 3D logo" }
            .let {
                if (interactive) {
                    it.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { spinTarget += 360f }
                } else it
            },
        contentAlignment = Alignment.Center
    ) {
        // Cached sunlit halo behind the 3D emblem
        if (animate) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val r = this.size.minDimension * 0.50f
                        val haloCenter = Offset(this.size.width / 2f, this.size.height / 2f)
                        val haloBrush = Brush.radialGradient(
                            colors = listOf(
                                SunYellow.copy(alpha = 0.40f),
                                LightYellow.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = haloCenter,
                            radius = r
                        )
                        onDrawBehind {
                            drawCircle(brush = haloBrush, radius = r, center = haloCenter)
                        }
                    }
            )
        }

        // Lightweight ground shadow
        if (showShadow) {
            Canvas(
                modifier = Modifier
                    .size(size * 0.68f, size * 0.14f)
                    .align(Alignment.BottomCenter)
                    .offset(y = -(size * 0.05f))
                    .graphicsLayer {
                        scaleX = shadowScale
                        scaleY = shadowScale
                        alpha = 0.34f - floatPhase * 0.10f
                    }
            ) {
                drawOval(color = Color(0x66B45309))
            }
        }

        // Fast GPU-friendly orbital ring (solid/gradient-free sweep avoids shader compile stall)
        if (showOrbitRing) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        cameraDistance = 12f * density
                        rotationX = 68f
                        rotationY = 10f * sin(orbitPhase)
                        rotationZ = -18f
                    }
            ) {
                val r = this.size.minDimension * 0.45f
                drawCircle(
                    color = GoldYellow.copy(alpha = 0.72f),
                    radius = r,
                    center = center,
                    style = Stroke(width = (this.size.minDimension * 0.022f).coerceAtLeast(2f))
                )
                val dotPos = Offset(
                    x = center.x + r * cos(orbitPhase),
                    y = center.y + r * sin(orbitPhase)
                )
                drawCircle(
                    color = PureWhite,
                    radius = this.size.minDimension * 0.040f,
                    center = dotPos
                )
                drawCircle(
                    color = GoldPrimary,
                    radius = this.size.minDimension * 0.024f,
                    center = dotPos
                )
            }
        }

        // 3D Extruded QR Xerox Prism Card
        val slabFraction = if (showOrbitRing) 0.64f else 0.86f
        Box(
            modifier = Modifier
                .size(size * slabFraction)
                .graphicsLayer {
                    cameraDistance = 12f * density
                    rotationY = tiltY
                    rotationX = tiltX
                    translationY = floatOffsetY * density
                }
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val corner = CornerRadius(w * 0.24f, w * 0.24f)
                    val faceBrush = Brush.linearGradient(
                        colors = listOf(PureWhite, LightYellow, ButterYellow.copy(alpha = 0.85f)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                    val rimStroke = Stroke(width = (w * 0.036f).coerceAtLeast(1.8f))
                    onDrawBehind {
                        val depthShiftX = if (animate) -sin(orbitPhase) * w * 0.07f else -w * 0.03f
                        val depthShiftY = h * 0.075f

                        // Deepest extruded bronze layer
                        drawRoundRect(
                            color = Color(0xFFB45309),
                            topLeft = Offset(depthShiftX * 1.1f, depthShiftY * 1.1f),
                            size = Size(w, h),
                            cornerRadius = corner
                        )

                        // Mid extruded sunlit yellow slab
                        drawRoundRect(
                            color = GoldYellow,
                            topLeft = Offset(depthShiftX * 0.55f, depthShiftY * 0.55f),
                            size = Size(w, h),
                            cornerRadius = corner
                        )

                        // Crisp white & light-yellow front face
                        drawRoundRect(
                            brush = faceBrush,
                            topLeft = Offset.Zero,
                            size = Size(w, h),
                            cornerRadius = corner
                        )

                        // Bevel rim
                        drawRoundRect(
                            color = GoldPrimary.copy(alpha = 0.55f),
                            topLeft = Offset.Zero,
                            size = Size(w, h),
                            cornerRadius = corner,
                            style = rimStroke
                        )

                        drawQrPrismEmblem(w, h)

                        if (animate && sheenProgress > -0.5f && sheenProgress < 1.5f) {
                            val sheenX = w * sheenProgress
                            val sheenPath = Path().apply {
                                moveTo(sheenX - w * 0.20f, 0f)
                                lineTo(sheenX + w * 0.04f, 0f)
                                lineTo(sheenX - w * 0.26f, h)
                                lineTo(sheenX - w * 0.50f, h)
                                close()
                            }
                            drawPath(
                                path = sheenPath,
                                color = PureWhite.copy(alpha = 0.38f)
                            )
                        }
                    }
                }
        )
    }
}

private fun DrawScope.drawQrPrismEmblem(w: Float, h: Float) {
    val pad = w * 0.17f
    val finderSize = w * 0.26f
    val r = CornerRadius(w * 0.05f, w * 0.05f)
    val innerR = CornerRadius(w * 0.025f, w * 0.025f)
    val strokeW = (w * 0.042f).coerceAtLeast(1.5f)

    fun drawFinder(topLeft: Offset, outerColor: Color, centerColor: Color) {
        drawRoundRect(
            color = outerColor,
            topLeft = topLeft,
            size = Size(finderSize, finderSize),
            cornerRadius = r,
            style = Stroke(width = strokeW)
        )
        val dotSize = finderSize * 0.44f
        val dotOffset = (finderSize - dotSize) / 2f
        drawRoundRect(
            color = centerColor,
            topLeft = Offset(topLeft.x + dotOffset, topLeft.y + dotOffset),
            size = Size(dotSize, dotSize),
            cornerRadius = innerR
        )
    }

    drawFinder(Offset(pad, pad), EspressoInk, GoldPrimary)
    drawFinder(Offset(w - pad - finderSize, pad), EspressoInk, EspressoInk)
    drawFinder(Offset(pad, h - pad - finderSize), EspressoInk, EspressoInk)

    val bx = w - pad - finderSize
    val by = h - pad - finderSize
    drawRoundRect(
        color = GoldYellow,
        topLeft = Offset(bx, by),
        size = Size(finderSize, finderSize),
        cornerRadius = r
    )
    drawLine(
        color = EspressoInk,
        start = Offset(bx + finderSize * 0.22f, by + finderSize * 0.34f),
        end = Offset(bx + finderSize * 0.78f, by + finderSize * 0.34f),
        strokeWidth = (w * 0.032f).coerceAtLeast(1.3f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = EspressoInk,
        start = Offset(bx + finderSize * 0.22f, by + finderSize * 0.54f),
        end = Offset(bx + finderSize * 0.66f, by + finderSize * 0.54f),
        strokeWidth = (w * 0.032f).coerceAtLeast(1.3f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = GoldPrimary,
        start = Offset(bx + finderSize * 0.22f, by + finderSize * 0.74f),
        end = Offset(bx + finderSize * 0.78f, by + finderSize * 0.74f),
        strokeWidth = (w * 0.035f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round
    )

    val dotR = w * 0.035f
    drawCircle(color = GoldPrimary, radius = dotR, center = Offset(w * 0.5f, h * 0.5f))
    drawCircle(color = PureWhite, radius = dotR * 0.45f, center = Offset(w * 0.5f, h * 0.5f))
}
