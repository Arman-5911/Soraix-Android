package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.example.ui.theme.JapaneseHanko
import com.example.ui.theme.JapaneseInk

/**
 * Pure-vector Compose translation of soraix.vercel.app /brand/noir-seal.svg:
 * Minimalist vermilion hanko stamp seal with 黒 (Kuro / Dark) strokes.
 */
@Composable
fun NoirHankoSeal(
    modifier: Modifier = Modifier,
    sealColor: Color = JapaneseHanko,
    alpha: Float = 1f,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 96f
        val sy = size.height / 96f
        val c = sealColor.copy(alpha = alpha)
        val cSoft = sealColor.copy(alpha = alpha * 0.55f)

        drawRoundRect(
            color = c,
            topLeft = Offset(8f * sx, 8f * sy),
            size = Size(80f * sx, 80f * sy),
            cornerRadius = CornerRadius(8f * sx, 8f * sy),
            style = Stroke(width = 4.5f * sx),
        )
        drawRoundRect(
            color = cSoft,
            topLeft = Offset(15f * sx, 15f * sy),
            size = Size(66f * sx, 66f * sy),
            cornerRadius = CornerRadius(4f * sx, 4f * sy),
            style = Stroke(width = 1.5f * sx),
        )

        // 黒 (Kuro) character strokes
        drawRect(
            color = c,
            topLeft = Offset(28f * sx, 23f * sy),
            size = Size(40f * sx, 24f * sy),
            style = Stroke(width = 4.2f * sx, cap = StrokeCap.Square, join = StrokeJoin.Miter),
        )
        drawLine(c, Offset(28f * sx, 35f * sy), Offset(68f * sx, 35f * sy), strokeWidth = 3.4f * sx, cap = StrokeCap.Square)
        drawLine(c, Offset(48f * sx, 23f * sy), Offset(48f * sx, 63f * sy), strokeWidth = 4.2f * sx, cap = StrokeCap.Square)
        drawLine(c, Offset(30f * sx, 55f * sy), Offset(66f * sx, 55f * sy), strokeWidth = 3.8f * sx, cap = StrokeCap.Square)
        drawLine(c, Offset(24f * sx, 63f * sy), Offset(72f * sx, 63f * sy), strokeWidth = 4.2f * sx, cap = StrokeCap.Square)

        // Four base strokes
        drawLine(c, Offset(28f * sx, 70f * sy), Offset(24f * sx, 76f * sy), strokeWidth = 3.6f * sx, cap = StrokeCap.Square)
        drawLine(c, Offset(41f * sx, 70f * sy), Offset(40f * sx, 76f * sy), strokeWidth = 3.6f * sx, cap = StrokeCap.Square)
        drawLine(c, Offset(55f * sx, 70f * sy), Offset(56f * sx, 76f * sy), strokeWidth = 3.6f * sx, cap = StrokeCap.Square)
        drawLine(c, Offset(68f * sx, 70f * sy), Offset(72f * sx, 76f * sy), strokeWidth = 3.6f * sx, cap = StrokeCap.Square)
    }
}

/**
 * Pure-vector Compose translation of soraix.vercel.app /brand/noir-watermark.svg:
 * Vertical kanji seal column 空 (Sora/Sky) · 門 (Mon/Portal) · 星 (Hoshi/Star).
 */
@Composable
fun NoirKanjiWatermark(
    modifier: Modifier = Modifier,
    inkColor: Color = JapaneseInk,
    accentColor: Color = JapaneseHanko,
    alpha: Float = 0.14f,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 120f
        val sy = size.height / 420f
        val ink = inkColor.copy(alpha = alpha)
        val hanko = accentColor.copy(alpha = (alpha * 1.4f).coerceAtMost(0.9f))

        // Hairline guides
        drawLine(inkColor.copy(alpha = alpha * 0.55f), Offset(60f * sx, 8f * sy), Offset(60f * sx, 28f * sy), strokeWidth = 1.4f * sx)
        drawLine(accentColor.copy(alpha = alpha * 0.9f), Offset(60f * sx, 392f * sy), Offset(60f * sx, 412f * sy), strokeWidth = 1.4f * sx)

        // 空 (Sora / Sky)
        translate(left = 20f * sx, top = 42f * sy) {
            drawLine(ink, Offset(40f * sx, 2f * sy), Offset(40f * sx, 12f * sy), strokeWidth = 5.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(10f * sx, 14f * sy), Offset(70f * sx, 14f * sy), strokeWidth = 5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(12f * sx, 14f * sy), Offset(8f * sx, 29f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(68f * sx, 14f * sy), Offset(72f * sx, 29f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(29f * sx, 22f * sy), Offset(16f * sx, 39f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(51f * sx, 22f * sy), Offset(64f * sx, 39f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(22f * sx, 48f * sy), Offset(58f * sx, 48f * sy), strokeWidth = 5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(40f * sx, 48f * sy), Offset(40f * sx, 72f * sy), strokeWidth = 5.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(14f * sx, 72f * sy), Offset(66f * sx, 72f * sy), strokeWidth = 5.5f * sx, cap = StrokeCap.Square)
        }

        // Divider diamond 1
        drawPath(
            path = Path().apply {
                moveTo(60f * sx, 136f * sy)
                lineTo(66f * sx, 142f * sy)
                lineTo(60f * sx, 148f * sy)
                lineTo(54f * sx, 142f * sy)
                close()
            },
            color = hanko,
        )

        // 門 (Mon / Portal)
        translate(left = 20f * sx, top = 168f * sy) {
            drawLine(ink, Offset(10f * sx, 6f * sy), Offset(10f * sx, 74f * sy), strokeWidth = 5.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(10f * sx, 6f * sy), Offset(33f * sx, 6f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(33f * sx, 6f * sy), Offset(33f * sx, 34f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(33f * sx, 34f * sy), Offset(10f * sx, 34f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(10f * sx, 20f * sy), Offset(33f * sx, 20f * sy), strokeWidth = 3.8f * sx, cap = StrokeCap.Square)

            drawLine(ink, Offset(70f * sx, 6f * sy), Offset(70f * sx, 74f * sy), strokeWidth = 5.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(70f * sx, 6f * sy), Offset(47f * sx, 6f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(47f * sx, 6f * sy), Offset(47f * sx, 34f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(47f * sx, 34f * sy), Offset(70f * sx, 34f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(47f * sx, 20f * sy), Offset(70f * sx, 20f * sy), strokeWidth = 3.8f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(70f * sx, 74f * sy), Offset(58f * sx, 74f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
        }

        // Divider diamond 2
        drawPath(
            path = Path().apply {
                moveTo(60f * sx, 266f * sy)
                lineTo(66f * sx, 272f * sy)
                lineTo(60f * sx, 278f * sy)
                lineTo(54f * sx, 272f * sy)
                close()
            },
            color = hanko,
        )

        // 星 (Hoshi / Star)
        translate(left = 20f * sx, top = 296f * sy) {
            drawRect(
                color = ink,
                topLeft = Offset(20f * sx, 4f * sy),
                size = Size(40f * sx, 28f * sy),
                style = Stroke(width = 4.5f * sx, cap = StrokeCap.Square, join = StrokeJoin.Miter),
            )
            drawLine(ink, Offset(20f * sx, 18f * sy), Offset(60f * sx, 18f * sy), strokeWidth = 3.8f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(22f * sx, 38f * sy), Offset(14f * sx, 52f * sy), strokeWidth = 4f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(20f * sx, 46f * sy), Offset(62f * sx, 46f * sy), strokeWidth = 4.5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(40f * sx, 34f * sy), Offset(40f * sx, 74f * sy), strokeWidth = 5f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(22f * sx, 60f * sy), Offset(58f * sx, 60f * sy), strokeWidth = 4.2f * sx, cap = StrokeCap.Square)
            drawLine(ink, Offset(12f * sx, 74f * sy), Offset(68f * sx, 74f * sy), strokeWidth = 5f * sx, cap = StrokeCap.Square)
        }
    }
}
