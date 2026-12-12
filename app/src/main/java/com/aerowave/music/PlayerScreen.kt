
package com.aerowave.music

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AeroWavePlayerScreen(
    song: Song?,
    isPlaying: Boolean,
    currentPosition: Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    val ocean = Color(0xFF063B59)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF102D43),
                        Color(0xFF087C91),
                        Color(0xFF063B59)
                    )
                )
            )
            .padding(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "AeroWave",
                        color = Color.White,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "OCEAN EDITION",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        letterSpacing = 3.sp
                    )
                }

                TextButton(onClick = onOpenLibrary) {
                    Text("BIBLIOTECA", color = Color.White)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF75DDE0),
                                Color(0xFF126D91)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (song?.artwork != null) {
                    Image(
                        bitmap = song.artwork.asImageBitmap(),
                        contentDescription = "Carátula del álbum",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        "♫",
                        color = Color.White,
                        fontSize = 100.sp
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    song?.title ?: "El sonido del océano",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    song?.artist ?: "Selecciona una canción",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 15.sp
                )
            }

            AeroWaveSeekBar(
                currentPosition = currentPosition,
                duration = duration,
                onSeek = onSeek
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onPrevious) {
                    Text("|◀", color = Color.White, fontSize = 28.sp)
                }

                TextButton(onClick = onPlayPause) {
                    Text(
                        if (isPlaying) "Ⅱ" else "▶",
                        color = Color.White,
                        fontSize = 38.sp
                    )
                }

                TextButton(onClick = onNext) {
                    Text("▶|", color = Color.White, fontSize = 28.sp)
                }
            }

            Text(
                "YOUR MUSIC, YOUR ATMOSPHERE",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 9.sp,
                letterSpacing = 2.sp
            )
        }
    }
}
