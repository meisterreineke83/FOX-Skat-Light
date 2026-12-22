package io.github.foxskat.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.gridUnitsAsDp

private const val VIEWPORT = 48f

/** Line drawings (48 × 48) for buttons the SDK has no icon for. */
enum class Pictogram(val pathData: String) {
    /** Table with one column per player, for the score sheet. */
    TABLE("M6 8H42V40H6Z M6 17H42 M6 28.5H42 M18 8V40 M30 8V40"),
}

@Composable
fun PictogramView(pictogram: Pictogram, sizeUnits: Float, modifier: Modifier = Modifier) {
    val path = remember(pictogram) { PathParser().parsePathString(pictogram.pathData).toPath() }
    val color = LightThemeTokens.colors.content
    Canvas(modifier.size(sizeUnits.gridUnitsAsDp())) {
        scale(size.minDimension / VIEWPORT, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
