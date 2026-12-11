
package com.aerowave.music

import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import android.net.Uri

data class Song(
    val title: String,
    val artist: String,
    val uri: Uri
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AeroWaveApp()
        }
    }
}

@Composable
fun AeroWaveApp() {
    val context = androidx.compose.ui.platform.LocalContext.current

    val player = remember {
        ExoPlayer.Builder(context).build()
    }

    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var selectedSong by remember { mutableStateOf<Song?>(null) }
    var isPlaying by remember { mutableStateOf(false) }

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
        val foundSongs = mutableListOf<Song>()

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
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)

            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val title = it.getString(titleColumn) ?: "Sin título"
                val artist = it.getString(artistColumn) ?: "Artista desconocido"
                val uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                foundSongs.add(Song(title, artist, uri))
            }
        }

        songs = foundSongs
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) loadSongs()
    }

    val background = Brush.verticalGradient(
        listOf(
            Color(0xFFB8F3F5),
            Color(0xFF5CBFD5),
            Color(0xFF176A91)
        )
    )

    fun playSong(song: Song) {
        selectedSong = song
        player.setMediaItem(MediaItem.fromUri(song.uri))
        player.prepare()
        player.play()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "AeroWave",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Text(
            "YOUR MUSIC, YOUR ATMOSPHERE",
            fontSize = 10.sp,
            color = Color.White
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                val permission = if (android.os.Build.VERSION.SDK_INT >= 33) {
                    android.Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    android.Manifest.permission.READ_EXTERNAL_STORAGE
                }

                if (context.checkSelfPermission(permission) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    loadSongs()
                } else {
                    permissionLauncher.launch(permission)
                }
            }
        ) {
            Text("Buscar mi música")
        }

        Spacer(Modifier.height(12.dp))

        Text(
            selectedSong?.title ?: "Ninguna canción seleccionada",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            selectedSong?.artist ?: "Tu biblioteca musical",
            color = Color.White
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(onClick = {
                val index = songs.indexOf(selectedSong)
                val next = songs.getOrNull(index + 1) ?: songs.firstOrNull()
                next?.let { playSong(it) }
            }) {
                Text("Siguiente")
            }

            Button(onClick = {
                if (player.isPlaying) player.pause()
                else if (selectedSong != null) player.play()
            }) {
                Text(if (isPlaying) "Pausar" else "Reproducir")
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "MI BIBLIOTECA (${songs.size})",
            color = Color.White,
            fontWeight = FontWeight.Bold
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    Color.White.copy(alpha = 0.18f),
                    RoundedCornerShape(18.dp)
                )
                .padding(8.dp)
        ) {
            items(songs) { song ->
                Button(
                    onClick = { playSong(song) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.25f),
                        contentColor = Color.White
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(song.title, fontWeight = FontWeight.Bold)
                        Text(song.artist, fontSize = 12.sp)
                    }
                }
            }
        }

        Text(
            "AEROWAVE • VERSION 1.0",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 10.sp
        )
    }
}
