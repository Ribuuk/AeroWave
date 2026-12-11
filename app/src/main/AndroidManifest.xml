
package com.aerowave.music

import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

data class Song(
    val title: String,
    val artist: String,
    val uri: Uri
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AeroWaveApp() }
    }
}

@Composable
fun AeroWaveApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }

    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var selectedSong by remember { mutableStateOf<Song?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    val loadSongs = {
        val found = mutableListOf<Song>()
        val cursor = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST
            ),
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )

        cursor?.use {
            val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)

            while (it.moveToNext()) {
                val id = it.getLong(idCol)
                found.add(
                    Song(
                        it.getString(titleCol) ?: "Sin título",
                        it.getString(artistCol) ?: "Artista desconocido",
                        ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                    )
                )
            }
        }
        songs = found
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) loadSongs()
    }

    val darkBlue = Color(0xFF075477)
    val aqua = Color(0xFFB9F5F4)
    val glass = Color.White.copy(alpha = 0.22f)

    val background = Brush.verticalGradient(
        listOf(
            Color(0xFFBDF8F5),
            Color(0xFF62C8D9),
            Color(0xFF16749B),
            Color(0xFF06466F)
        )
    )

    fun playSong(song: Song) {
        selectedSong = song
        player.setMediaItem(MediaItem.fromUri(song.uri))
        player.prepare()
        player.play()
    }

    val filteredSongs = songs.filter {
        it.title.contains(search, ignoreCase = true) ||
        it.artist.contains(search, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "AeroWave",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    "YOUR MUSIC, YOUR ATMOSPHERE",
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    letterSpacing = 2.sp
                )
            }
            Text("◉", fontSize = 32.sp, color = Color.White)
        }

        Spacer(Modifier.height(18.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = glass,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "NOW PLAYING",
                    fontSize = 10.sp,
                    letterSpacing = 3.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(1f)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFFE3FFFF),
                                    Color(0xFF75D9E8),
                                    Color(0xFF238CB7)
                                )
                            ),
                            RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "♫",
                        fontSize = 100.sp,
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    selectedSong?.title ?: "El sonido del océano",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )

                Text(
                    selectedSong?.artist ?: "Selecciona una canción",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1
                )

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        val index = songs.indexOf(selectedSong)
                        val previous = songs.getOrNull(index - 1)
                        previous?.let { playSong(it) }
                    }) {
                        Text("|◀", fontSize = 25.sp, color = Color.White)
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 8.dp
                    ) {
                        TextButton(
                            onClick = {
                                if (player.isPlaying) {
                                    player.pause()
                                } else if (selectedSong != null) {
                                    player.play()
                                }
                            }
                        ) {
                            Text(
                                if (isPlaying) "Ⅱ" else "▶",
                                fontSize = 27.sp,
                                color = darkBlue
                            )
                        }
                    }

                    TextButton(onClick = {
                        val index = songs.indexOf(selectedSong)
                        val next = songs.getOrNull(index + 1)
                            ?: songs.firstOrNull()
                        next?.let { playSong(it) }
                    }) {
                        Text("▶|", fontSize = 25.sp, color = Color.White)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "MY LIBRARY",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 2.sp
            )
            Text(
                "${songs.size} TRACKS",
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Buscar canciones...") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                focusedPlaceholderColor = Color.White.copy(alpha = 0.7f),
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.7f),
                cursorColor = Color.White
            )
        )

        Spacer(Modifier.height(8.dp))

        if (songs.isEmpty()) {
            Button(
                onClick = {
                    val permission =
                        if (android.os.Build.VERSION.SDK_INT >= 33)
                            android.Manifest.permission.READ_MEDIA_AUDIO
                        else
                            android.Manifest.permission.READ_EXTERNAL_STORAGE

                    if (context.checkSelfPermission(permission) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        loadSongs()
                    } else {
                        permissionLauncher.launch(permission)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Buscar mi música")
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    Color.White.copy(alpha = 0.15f),
                    RoundedCornerShape(22.dp)
                )
                .padding(8.dp)
        ) {
            items(filteredSongs) { song ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedSong == song)
                        Color.White.copy(alpha = 0.35f)
                    else
                        Color.White.copy(alpha = 0.12f),
                    onClick = { playSong(song) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("♫", fontSize = 25.sp, color = Color.White)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                song.title,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                song.artist,
                                color = aqua,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                        if (selectedSong == song) {
                            Text("♪", color = Color.White, fontSize = 20.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            "AEROWAVE  •  OCEAN EDITION",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            fontSize = 9.sp,
            color = Color.White.copy(alpha = 0.75f),
            letterSpacing = 2.sp
        )
    }
}
