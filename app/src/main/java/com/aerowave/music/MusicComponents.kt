package com.aerowave.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AeroWaveSeekBar(
    currentPosition: Long,
    duration: Long,
    onSeek: (Long) -> Unit
) {
    val progress = if (duration > 0L) {
        currentPosition.toFloat() / duration.toFloat()
    } else {
        0f
    }.coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(duration) {
                    detectTapGestures { offset ->
                        if (duration > 0L && size.width > 0) {
                            val fraction =
                                (offset.x / size.width)
                                    .coerceIn(0f, 1f)

                            onSeek((fraction * duration).toLong())
                        }
                    }
                }
                .pointerInput(duration) {
                    detectDragGestures { change, _ ->
                        change.consume()

                        if (duration > 0L && size.width > 0) {
                            val fraction =
                                (change.position.x / size.width)
                                    .coerceIn(0f, 1f)

                            onSeek((fraction * duration).toLong())
                        }
                    }
                }
        ) {
            val centerY = size.height / 2f
            val radius = 5.dp.toPx()
            val start = radius
            val end = size.width - radius
            val progressEnd = start + (end - start) * progress

            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(start, centerY),
                end = Offset(end, centerY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawLine(
                color = Color(0xFF073F60),
                start = Offset(start, centerY),
                end = Offset(progressEnd, centerY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawCircle(
                color = Color.White,
                radius = radius,
                center = Offset(progressEnd, centerY)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                formatTime(currentPosition),
                color = Color.White,
                fontSize = 11.sp
            )

            Text(
                formatTime(duration),
                color = Color.White,
                fontSize = 11.sp
            )
        }
    }
}
