package app.realmepods.companion.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Clean sculpted vector-style artwork representing realme Buds Air 6
 * (left earbud, right earbud, and rounded pebble charging case with LED dot).
 */
@Composable
fun LeftEarbudArt(modifier: Modifier = Modifier, dimmed: Boolean = false) {
    val alpha = if (dimmed) 0.42f else 1f
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Silicone ear tip angled left
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE6E8EE).copy(alpha = alpha), Color(0xFFB5BAC5).copy(alpha = alpha)),
                center = Offset(w * 0.30f, h * 0.30f),
                radius = w * 0.24f
            ),
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.30f, h * 0.27f)
        )

        // Outer acoustic nozzle collar
        drawOval(
            color = Color(0xFF23252C).copy(alpha = alpha),
            topLeft = Offset(w * 0.22f, h * 0.24f),
            size = Size(w * 0.11f, h * 0.12f)
        )

        // Stem (sculpted vertical gradient)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFFC8CCD4).copy(alpha = alpha),
                    Color(0xFFF6F7FA).copy(alpha = alpha),
                    Color(0xFFD5D9E1).copy(alpha = alpha)
                )
            ),
            topLeft = Offset(w * 0.50f, h * 0.36f),
            size = Size(w * 0.20f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )

        // Bottom metallic charging contact ring
        drawRoundRect(
            color = Color(0xFF9EA4B0).copy(alpha = alpha),
            topLeft = Offset(w * 0.51f, h * 0.87f),
            size = Size(w * 0.18f, h * 0.045f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )

        // Earbud body head
        val body = Path().apply {
            moveTo(w * 0.32f, h * 0.20f)
            cubicTo(w * 0.45f, h * 0.07f, w * 0.74f, h * 0.11f, w * 0.76f, h * 0.34f)
            cubicTo(w * 0.77f, h * 0.50f, w * 0.62f, h * 0.56f, w * 0.44f, h * 0.48f)
            cubicTo(w * 0.31f, h * 0.42f, w * 0.26f, h * 0.28f, w * 0.32f, h * 0.20f)
            close()
        }
        drawPath(
            path = body,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFCFDFF).copy(alpha = alpha),
                    Color(0xFFDFE2E8).copy(alpha = alpha),
                    Color(0xFFBFC4CF).copy(alpha = alpha)
                ),
                start = Offset(w * 0.35f, h * 0.10f),
                end = Offset(w * 0.72f, h * 0.52f)
            )
        )

        // Signature dark acoustic mesh pill
        drawRoundRect(
            color = Color(0xFF282A31).copy(alpha = alpha),
            topLeft = Offset(w * 0.54f, h * 0.24f),
            size = Size(w * 0.09f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
    }
}

@Composable
fun RightEarbudArt(modifier: Modifier = Modifier, dimmed: Boolean = false) {
    val alpha = if (dimmed) 0.42f else 1f
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Silicone ear tip angled right
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE6E8EE).copy(alpha = alpha), Color(0xFFB5BAC5).copy(alpha = alpha)),
                center = Offset(w * 0.70f, h * 0.30f),
                radius = w * 0.24f
            ),
            topLeft = Offset(w * 0.56f, h * 0.16f),
            size = Size(w * 0.30f, h * 0.27f)
        )

        drawOval(
            color = Color(0xFF23252C).copy(alpha = alpha),
            topLeft = Offset(w * 0.67f, h * 0.24f),
            size = Size(w * 0.11f, h * 0.12f)
        )

        // Stem
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFFD5D9E1).copy(alpha = alpha),
                    Color(0xFFF6F7FA).copy(alpha = alpha),
                    Color(0xFFC8CCD4).copy(alpha = alpha)
                )
            ),
            topLeft = Offset(w * 0.30f, h * 0.36f),
            size = Size(w * 0.20f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )

        drawRoundRect(
            color = Color(0xFF9EA4B0).copy(alpha = alpha),
            topLeft = Offset(w * 0.31f, h * 0.87f),
            size = Size(w * 0.18f, h * 0.045f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )

        // Body head
        val body = Path().apply {
            moveTo(w * 0.68f, h * 0.20f)
            cubicTo(w * 0.55f, h * 0.07f, w * 0.26f, h * 0.11f, w * 0.24f, h * 0.34f)
            cubicTo(w * 0.23f, h * 0.50f, w * 0.38f, h * 0.56f, w * 0.56f, h * 0.48f)
            cubicTo(w * 0.69f, h * 0.42f, w * 0.74f, h * 0.28f, w * 0.68f, h * 0.20f)
            close()
        }
        drawPath(
            path = body,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFCFDFF).copy(alpha = alpha),
                    Color(0xFFDFE2E8).copy(alpha = alpha),
                    Color(0xFFBFC4CF).copy(alpha = alpha)
                ),
                start = Offset(w * 0.65f, h * 0.10f),
                end = Offset(w * 0.28f, h * 0.52f)
            )
        )

        drawRoundRect(
            color = Color(0xFF282A31).copy(alpha = alpha),
            topLeft = Offset(w * 0.37f, h * 0.24f),
            size = Size(w * 0.09f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
    }
}

@Composable
fun ChargingCaseArt(
    modifier: Modifier = Modifier,
    caseLevel: Int = 0,
    charging: Boolean = false,
    dimmed: Boolean = false
) {
    val alpha = if (dimmed) 0.42f else 1f
    val ledColor = when {
        charging -> Color(0xFFFFD60A)
        caseLevel in 1..20 -> Color(0xFFFF453A)
        caseLevel > 20 -> Color(0xFF30D158)
        else -> Color(0xFF8E929B)
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Rounded pebble body
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xFFFAFAFC).copy(alpha = alpha),
                    Color(0xFFE4E7EE).copy(alpha = alpha),
                    Color(0xFFC9CED8).copy(alpha = alpha)
                )
            ),
            topLeft = Offset(w * 0.06f, h * 0.16f),
            size = Size(w * 0.88f, h * 0.70f),
            cornerRadius = CornerRadius(w * 0.26f, w * 0.26f)
        )

        // Lid seam line
        drawLine(
            color = Color(0x45555B66).copy(alpha = alpha),
            start = Offset(w * 0.08f, h * 0.40f),
            end = Offset(w * 0.92f, h * 0.40f),
            strokeWidth = h * 0.016f
        )

        // Subtle rim reflection
        drawRoundRect(
            color = Color(0x40FFFFFF).copy(alpha = alpha),
            topLeft = Offset(w * 0.07f, h * 0.17f),
            size = Size(w * 0.86f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.25f, w * 0.25f),
            style = Stroke(width = h * 0.012f)
        )

        // Status LED dot
        drawCircle(
            color = ledColor.copy(alpha = alpha),
            radius = w * 0.028f,
            center = Offset(w * 0.50f, h * 0.54f)
        )
    }
}
