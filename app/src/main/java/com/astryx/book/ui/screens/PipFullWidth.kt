package com.astryx.book.ui.screens

import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * SPIKE (2026-12-10): in PiP the page keeps the width it had on the full screen. The WebView is
 * measured at that width, and at the height that gives the PiP window's shape, then drawn scaled
 * down into the window. Facebook's page then never sees the PiP window's width, which it answers
 * by drawing its screens again (the reel's video unmounted, PIP_HOLD_PAGE_WIDTH_JS), writing it
 * into its vpd cookie, or keeping a zoom after PiP. A PiP window takes no touches into the page, so
 * nothing needs mapping back.
 */
fun Modifier.pipKeepsFullWidth(inPip: Boolean): Modifier = composed {
    // The width outside PiP, kept as a plain value: a state written during layout would lay out again.
    val fullWidth = remember { IntArray(1) }
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val keep = inPip && constraints.hasBoundedWidth && constraints.hasBoundedHeight &&
            fullWidth[0] > width && width > 0
        if (!keep) {
            if (!inPip && constraints.hasBoundedWidth) fullWidth[0] = width
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        } else {
            val scale = width.toFloat() / fullWidth[0]
            val placeable = measurable.measure(Constraints.fixed(fullWidth[0], (height / scale).roundToInt()))
            layout(width, height) {
                placeable.placeWithLayer(0, 0) {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
            }
        }
    }
}
