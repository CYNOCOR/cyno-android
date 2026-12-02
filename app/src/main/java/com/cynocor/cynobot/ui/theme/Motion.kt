package com.cynocor.cynobot.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Emil Kowalski-inspired easing & tactile motion primitives:
 * fast, purposeful ease-out curves and subtle physical press scale (0.97).
 */
val EaseOutQuint = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
val AppleEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

fun Modifier.pressScale(pressedScale: Float = 0.965f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

/**
 * Exact Apple-inspired Light Design System tokens matching cyno/control/ui.html (PC Cyno Control).
 */
object AppleLight {
    val Bg = Color(0xFFF5F5F7)
    val Surface = Color(0xFFFFFFFF)
    val Fill = Color(0x0D1D1D1F)         // rgba(29, 29, 31, 0.05)
    val FillStrong = Color(0x141D1D1F)   // rgba(29, 29, 31, 0.08)
    val Hairline = Color(0x141D1D1F)     // rgba(29, 29, 31, 0.08)
    val Ink = Color(0xFF1D1D1F)
    val Ink2 = Color(0x9E1D1D1F)         // rgba(29, 29, 31, 0.62)
    val Ink3 = Color(0x611D1D1F)         // rgba(29, 29, 31, 0.38)
    val Accent = Color(0xFF0071E3)       // Apple Blue
    val Green = Color(0xFF28CD41)
    val Orange = Color(0xFFFF9500)
    val Red = Color(0xFFFF3B30)
}
