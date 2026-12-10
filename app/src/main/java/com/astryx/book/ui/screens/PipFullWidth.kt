package com.astryx.book.ui.screens

import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * In PiP a WebView keeps the width it had on the full screen: it's measured at that width and at
 * the height that gives the PiP window's shape, then drawn scaled down into the window. Facebook's
 * page never sees the PiP window's width, which it answered by drawing its screens again (a reel's
 * video unmounted and PiP closed, 2026-12-10, see PIP_HOLD_PAGE_WIDTH_JS), by writing it into its
 * `vpd` cookie, and by keeping a zoom after PiP. A PiP window passes no touches to the app, so none
 * need mapping back. Chromium caps the page's visual viewport at the window's own height: focus
 * mode sizes the video to the layout viewport then (`__astryxPipFit`).
 *
 * A WebView first laid out in PiP (one that replaced a lost renderer there) has no full width to
 * keep and gets the window's, as before.
 */
fun Modifier.pipKeepsFullWidth(inPip: Boolean): Modifier = composed {
    // The width outside PiP. Kept as a plain value: a state written during layout would lay out again.
    val fullWidth = remember { IntArray(1) }
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val keep = inPip && constraints.hasBoundedWidth && constraints.hasBoundedHeight &&
            width in 1 until fullWidth[0]
        if (!keep) {
            if (!inPip && constraints.hasBoundedWidth) fullWidth[0] = width
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        } else {
            val scale = width.toFloat() / fullWidth[0]
            val placeable = measurable.measure(
                Constraints.fixed(fullWidth[0], (constraints.maxHeight / scale).roundToInt())
            )
            layout(width, constraints.maxHeight) {
                placeable.placeWithLayer(0, 0) {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
            }
        }
    }
}
