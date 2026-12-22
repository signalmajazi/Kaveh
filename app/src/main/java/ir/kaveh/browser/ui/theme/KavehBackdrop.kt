package ir.kaveh.browser.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlin.math.abs
import kotlin.math.sin

/**
 * Built-in "Bing-style" backdrops. Illustrated scenes are drawn procedurally with Compose Canvas
 * so they need no network; the bundled winter photos are real images from drawable-nodpi.
 * [KavehBackground] adds a dim veil on top so cards and labels stay readable.
 */
@Composable
fun SceneBackdrop(sceneId: String, modifier: Modifier = Modifier) {
    val photoRes = ThemeCatalog.scenes.firstOrNull { it.id == sceneId }?.drawableRes
    if (photoRes != null) {
        Image(
            painter = painterResource(photoRes),
            contentDescription = null,
            modifier = modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        return
    }
    Canvas(modifier = modifier) {
        when (sceneId) {
            "ocean" -> drawOcean(sceneId)
            "aurora" -> drawAurora(sceneId)
            "desert" -> drawDesert(sceneId)
            "lake" -> drawLake(sceneId)
            "stars" -> drawStars(sceneId)
            else -> drawDawn(sceneId)
        }
        // Subtle vignette keeps the top/bottom bars legible on every scene.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.Black.copy(alpha = 0.10f),
                    Color.Transparent,
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.14f),
                ),
            ),
        )
    }
}

private fun DrawScope.drawSky(top: Color, mid: Color, bottom: Color, split: Float = 0.55f) {
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to top,
                0.55f * split / 0.55f to mid,
                split to bottom,
            ),
        ),
    )
}

private fun DrawScope.sun(center: Offset, radius: Float, core: Color, halo: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(halo, halo.copy(alpha = 0.35f), Color.Transparent),
            center = center,
            radius = radius * 4.2f,
        ),
        radius = radius * 4.2f,
        center = center,
    )
    drawCircle(color = core, radius = radius, center = center)
}

private fun DrawScope.ridge(
    baseY: Float,
    amplitude: Float,
    seed: Float,
    color: Color,
    peaks: Int = 5,
) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0f, baseY)
        var x = 0f
        val step = w / peaks
        var i = 0
        while (x <= w + step) {
            val peakX = x + step / 2f
            val peakY = baseY - amplitude * (0.55f + 0.45f * abs(sin(seed + i * 1.7f)))
            lineTo(peakX, peakY)
            lineTo(x + step, baseY - amplitude * 0.1f * abs(sin(seed * 2f + i)))
            x += step
            i++
        }
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawDawn(sceneId: String) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF2E3A6E),
                Color(0xFF7C5C97),
                Color(0xFFE58A7B),
                Color(0xFFF6C27A),
            ),
        ),
    )
    sun(
        center = Offset(size.width * 0.68f, size.height * 0.50f),
        radius = size.minDimension * 0.075f,
        core = Color(0xFFFFF1C9),
        halo = Color(0xFFFFD48A),
    )
    ridge(size.height * 0.58f, size.height * 0.20f, 1.2f, Color(0xB3423A73), peaks = 4)
    ridge(size.height * 0.66f, size.height * 0.16f, 3.4f, Color(0xD92B2A5A), peaks = 5)
    ridge(size.height * 0.76f, size.height * 0.13f, 5.1f, Color(0xF01B1D42), peaks = 4)
    // Mist near the valley floor.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, Color(0x40FFE3C2), Color.Transparent),
            startY = size.height * 0.62f,
            endY = size.height * 0.82f,
        ),
        topLeft = Offset(0f, size.height * 0.62f),
        size = Size(size.width, size.height * 0.20f),
    )
}

private fun DrawScope.drawOcean(sceneId: String) {
    val horizon = size.height * 0.50f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF8FD3F4), Color(0xFFCBEBF7), Color(0xFFFFE9C4)),
            endY = horizon,
        ),
        size = Size(size.width, horizon),
    )
    sun(
        center = Offset(size.width * 0.75f, size.height * 0.30f),
        radius = size.minDimension * 0.065f,
        core = Color(0xFFFFF6D8),
        halo = Color(0xFFFFE29A),
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF2C8FB5), Color(0xFF1C6A8A), Color(0xFF0E4660)),
            startY = horizon,
            endY = size.height,
        ),
        topLeft = Offset(0f, horizon),
        size = Size(size.width, size.height - horizon),
    )
    // Sun reflection on the water.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0x80FFEAAD), Color.Transparent),
            startY = horizon,
            endY = horizon + size.height * 0.22f,
        ),
        topLeft = Offset(size.width * 0.70f, horizon),
        size = Size(size.width * 0.10f, size.height * 0.22f),
    )
    // Sparkling wave strokes.
    for (i in 0..7) {
        val y = horizon + (size.height - horizon) * (0.08f + i * 0.115f)
        val path = Path().apply {
            moveTo(0f, y)
            val steps = 10
            for (s in 1..steps) {
                val x = size.width * s / steps
                val amp = size.height * 0.006f * (1 + i * 0.15f)
                lineTo(x, y + amp * sin(i * 1.3f + s * 1.1f))
            }
        }
        drawPath(path, Color.White.copy(alpha = 0.20f - i * 0.015f), style = Stroke(width = 3f))
    }
    // Curving sandy shore at the bottom.
    val shore = Path().apply {
        moveTo(0f, size.height * 0.84f)
        cubicTo(
            size.width * 0.30f, size.height * 0.78f,
            size.width * 0.55f, size.height * 0.96f,
            size.width, size.height * 0.86f,
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(shore, Color(0xFFE9D2A4))
    val wetSand = Path().apply {
        moveTo(0f, size.height * 0.84f)
        cubicTo(
            size.width * 0.30f, size.height * 0.78f,
            size.width * 0.55f, size.height * 0.96f,
            size.width, size.height * 0.86f,
        )
        lineTo(size.width, size.height * 0.885f)
        cubicTo(
            size.width * 0.55f, size.height * 0.985f,
            size.width * 0.30f, size.height * 0.805f,
            0f, size.height * 0.865f,
        )
        close()
    }
    drawPath(wetSand, Color(0xFFC9B07C))
}

private fun DrawScope.drawAurora(sceneId: String) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF050B1F), Color(0xFF0B1B3A), Color(0xFF12305A)),
        ),
    )
    drawStarField(Color.White, count = 70, seed = 7f, topFraction = 0.62f)
    // Aurora curtains.
    val bands = listOf(
        Triple(Color(0xFF3CFFB0), 0.20f, 0f),
        Triple(Color(0xFF48C6FF), 0.27f, 1.1f),
        Triple(Color(0xFFB07CFF), 0.34f, 2.4f),
    )
    bands.forEachIndexed { index, (color, heightFraction, phase) ->
        val baseY = size.height * heightFraction
        val path = Path().apply {
            moveTo(0f, baseY)
            val steps = 12
            for (s in 1..steps) {
                val x = size.width * s / steps
                val y = baseY + sin(phase + s * 0.9f) * size.height * 0.035f
                lineTo(x, y)
            }
            lineTo(size.width, baseY + size.height * 0.22f)
            for (s in steps downTo 0) {
                val x = size.width * s / steps
                val y = baseY + size.height * 0.16f + sin(phase + s * 0.6f) * size.height * 0.05f
                lineTo(x, y)
            }
            close()
        }
        drawPath(
            path,
            Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.05f)),
                startY = baseY,
                endY = baseY + size.height * 0.25f,
            ),
        )
        // Bright leading edge.
        val edge = Path().apply {
            moveTo(0f, baseY)
            val steps = 12
            for (s in 1..steps) {
                lineTo(size.width * s / steps, baseY + sin(phase + s * 0.9f) * size.height * 0.035f)
            }
        }
        drawPath(edge, color.copy(alpha = 0.65f - index * 0.10f), style = Stroke(width = 5f))
    }
    ridge(size.height * 0.72f, size.height * 0.15f, 2.0f, Color(0xFF0B1630), peaks = 4)
    ridge(size.height * 0.82f, size.height * 0.10f, 4.3f, Color(0xFF060C1E), peaks = 5)
}

private fun DrawScope.drawDesert(sceneId: String) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFF6B26B), Color(0xFFF9D39B), Color(0xFFFCE8C4)),
        ),
    )
    sun(
        center = Offset(size.width * 0.30f, size.height * 0.30f),
        radius = size.minDimension * 0.10f,
        core = Color(0xFFFFF4D2),
        halo = Color(0xFFFFD08A),
    )
    fun dune(baseY: Float, crest: Float, color: Color, phase: Float) {
        val path = Path().apply {
            moveTo(0f, size.height)
            lineTo(0f, baseY)
            cubicTo(
                size.width * 0.25f, baseY - crest * (0.8f + phase),
                size.width * 0.45f, baseY + crest * 0.5f,
                size.width * 0.65f, baseY - crest * (0.5f + phase * 0.6f),
            )
            cubicTo(
                size.width * 0.80f, baseY - crest * 0.2f,
                size.width * 0.92f, baseY + crest * 0.3f,
                size.width, baseY - crest * 0.15f,
            )
            lineTo(size.width, size.height)
            close()
        }
        drawPath(
            path,
            Brush.verticalGradient(
                listOf(color, color.copy(alpha = 0.86f)),
                startY = baseY - crest,
                endY = size.height,
            ),
        )
    }
    dune(size.height * 0.60f, size.height * 0.10f, Color(0xFFE2A45C), 0.2f)
    dune(size.height * 0.72f, size.height * 0.12f, Color(0xFFC98440), 0.6f)
    dune(size.height * 0.86f, size.height * 0.10f, Color(0xFFA9652C), 0.1f)
}

private fun DrawScope.drawLake(sceneId: String) {
    val horizon = size.height * 0.56f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF9FD8F0), Color(0xFFDDF1FA), Color(0xFFFFF6E4)),
            endY = horizon,
        ),
        size = Size(size.width, horizon),
    )
    sun(
        center = Offset(size.width * 0.22f, size.height * 0.22f),
        radius = size.minDimension * 0.05f,
        core = Color(0xFFFFF8DC),
        halo = Color(0xFFFFE7A8),
    )
    ridge(horizon, size.height * 0.17f, 2.6f, Color(0xFF7C97B4), peaks = 5)
    ridge(horizon, size.height * 0.10f, 4.8f, Color(0xFF5C7896), peaks = 4)
    // Lake with a soft reflected sky.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF7FB7D6), Color(0xFF4C88AE), Color(0xFF2C5C7C)),
            startY = horizon,
            endY = size.height,
        ),
        topLeft = Offset(0f, horizon),
        size = Size(size.width, size.height - horizon),
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0x66DDF1FA), Color.Transparent),
            startY = horizon,
            endY = horizon + size.height * 0.25f,
        ),
        topLeft = Offset(0f, horizon),
        size = Size(size.width, size.height * 0.25f),
    )
    // Pine tree silhouettes along the shore.
    val treeColor = Color(0xF01E3A33)
    val trees = listOf(0.06f, 0.12f, 0.18f, 0.78f, 0.86f, 0.93f)
    trees.forEachIndexed { index, fx ->
        val x = size.width * fx
        val h = size.height * (0.10f + (index % 3) * 0.028f)
        val base = horizon + size.height * 0.02f
        val tree = Path().apply {
            moveTo(x, base - h)
            lineTo(x + h * 0.30f, base)
            lineTo(x - h * 0.30f, base)
            close()
        }
        drawPath(tree, treeColor)
        drawRect(
            color = treeColor,
            topLeft = Offset(x - h * 0.045f, base),
            size = Size(h * 0.09f, size.height * 0.03f),
        )
    }
    // Ripples.
    for (i in 0..4) {
        val y = horizon + (size.height - horizon) * (0.18f + i * 0.16f)
        drawLine(
            color = Color.White.copy(alpha = 0.20f),
            start = Offset(size.width * 0.15f, y),
            end = Offset(size.width * 0.45f, y),
            strokeWidth = 3f,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.14f),
            start = Offset(size.width * 0.55f, y + 6f),
            end = Offset(size.width * 0.85f, y + 6f),
            strokeWidth = 3f,
        )
    }
}

private fun DrawScope.drawStars(sceneId: String) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF050714), Color(0xFF0A1230), Color(0xFF16224A)),
        ),
    )
    // Milky way band.
    val band = Path().apply {
        moveTo(0f, size.height * 0.50f)
        cubicTo(
            size.width * 0.3f, size.height * 0.30f,
            size.width * 0.6f, size.height * 0.42f,
            size.width, size.height * 0.10f,
        )
        lineTo(size.width, size.height * 0.24f)
        cubicTo(
            size.width * 0.62f, size.height * 0.54f,
            size.width * 0.32f, size.height * 0.44f,
            0f, size.height * 0.62f,
        )
        close()
    }
    drawPath(
        band,
        Brush.verticalGradient(
            listOf(Color(0x33B7A8FF), Color(0x1A8FA8FF), Color.Transparent),
        ),
    )
    drawStarField(Color.White, count = 150, seed = 3.3f, topFraction = 0.75f)
    ridge(size.height * 0.76f, size.height * 0.14f, 1.5f, Color(0xFF0A1024), peaks = 4)
    ridge(size.height * 0.86f, size.height * 0.10f, 3.9f, Color(0xFF05080F), peaks = 5)
}

/** Deterministic star field: same stars every time the scene is drawn (no flicker on recompose). */
private fun DrawScope.drawStarField(color: Color, count: Int, seed: Float, topFraction: Float) {
    var state = (seed * 1000f).toInt() * 2654435761L.toInt()
    fun next(): Float {
        // Linear congruential generator.
        state = state * 1664525 + 1013904223
        return ((state ushr 8) and 0xFFFF) / 65535f
    }
    for (i in 0 until count) {
        val x = next() * size.width
        val y = next() * size.height * topFraction
        val r = 1.2f + next() * 2.6f
        val alpha = 0.35f + next() * 0.6f
        drawCircle(color = color.copy(alpha = alpha), radius = r, center = Offset(x, y))
    }
}
