
package com.aerowave.music

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Song(
    val title: String,
    val artist: String,
    val uri: Uri,
    val artwork: Bitmap? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AeroWaveApp() }
    }
}

private fun readArtwork(context: Context, uri: Uri): Bitmap? {
    val retriever = MediaMetadataRetriever()

    return try {
        retriever.setDataSource(context, uri)
        val picture = retriever.embeddedPicture

        if (picture != null) {
            BitmapFactory.decodeByteArray(
                picture,
                0,
                picture.size
            )
        } else {
            null
        }
    } catch (_: Exception) {
        null
    } finally {
        retriever.release()
    }
}

private fun scanFolder(context: Context, treeUri: Uri): List<Song> {
    val songs = mutableListOf<Song>()
    val visited = mutableSetOf<String>()

    val audioExtensions = setOf(
        "mp3", "flac", "opus", "ogg", "m4a",
        "aac", "wav", "amr", "wma", "3gp"
    )

    fun scanDirectory(parentId: String) {
        if (!visited.add(parentId)) return

        val childrenUri =
            DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri,
                parentId
            )

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )

        try {
            context.contentResolver.query(
                childrenUri,
                projection,
                null,
                null,
                null
            )?.use { cursor ->

                val idColumn = cursor.getColumnIndex(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID
                )
                val nameColumn = cursor.getColumnIndex(
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                )
                val mimeColumn = cursor.getColumnIndex(
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                )
                val sizeColumn = cursor.getColumnIndex(
                    DocumentsContract.Document.COLUMN_SIZE
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getString(idColumn)
                    val name = cursor.getString(nameColumn) ?: continue
                    val mime = cursor.getString(mimeColumn) ?: ""

                    val size = if (
                        sizeColumn >= 0 && !cursor.isNull(sizeColumn)
                    ) {
                        cursor.getLong(sizeColumn)
                    } else {
                        -1L
                    }

                    if (
                        mime == DocumentsContract.Document.MIME_TYPE_DIR
                    ) {
                        scanDirectory(id)
                    } else {
                        val extension = name.substringAfterLast(
                            ".",
                            ""
                        ).lowercase()

                        val isAudio =
                            mime.startsWith("audio/") ||
                            extension in audioExtensions

                        if (isAudio && size != 0L) {
                            val fileUri =
                                DocumentsContract.buildDocumentUriUsingTree(
                                    treeUri,
                                    id
                                )

                            val artwork = readArtwork(context, fileUri)

                            songs.add(
                                Song(
                                    title = name.substringBeforeLast(
                                        ".",
                                        name
                                    ),
                                    artist = "Archivo local",
                                    uri = fileUri,
                                    artwork = artwork
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Ignorar carpetas sin acceso.
        }
    }

    try {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        scanDirectory(rootId)
    } catch (_: Exception) {
        // Carpeta no disponible.
    }

    return songs.sortedBy { it.title.lowercase() }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%d:%02d".format(minutes, seconds)
}

@Composable
private fun AeroWaveSeekBar(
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

@Composable
fun AeroWaveApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    val scope = rememberCoroutineScope()

    val preferences = remember {
        context.getSharedPreferences(
            "aerowave_settings",
            Context.MODE_PRIVATE
        )
    }

    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var selectedSong by remember { mutableStateOf<Song?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var folderUri by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    var currentPosition by remember {
        mutableLongStateOf(0L)
    }

    var duration by remember {
        mutableLongStateOf(0L)
    }

    // LISTENER DE REPRODUCCIÓN Y CAMBIO DE CANCIÓN

    DisposableEffect(player) {
        val listener = object : Player.Listener {

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int
            ) {
                selectedSong = songs.firstOrNull {
                    it.uri.toString() == mediaItem?.mediaId
                }

                currentPosition = 0L
                duration = 0L
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // ACTUALIZACIÓN DE LA BARRA

    LaunchedEffect(player, isPlaying, selectedSong) {
        while (true) {
            currentPosition =
                player.currentPosition.coerceAtLeast(0L)

            duration = player.duration
                .takeIf { it > 0L }
                ?: 0L

            delay(300)
        }
    }

    fun loadSongs(uri: Uri) {
        loading = true

        scope.launch {
            val found = withContext(Dispatchers.IO) {
                scanFolder(context, uri)
            }

            songs = found
            loading = false

            if (
                selectedSong != null &&
                found.none { it.uri == selectedSong?.uri }
            ) {
                selectedSong = null
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )

                preferences.edit()
                    .putString("music_folder", uri.toString())
                    .apply()

                folderUri = uri.toString()
                selectedSong = null
                currentPosition = 0L
                duration = 0L
                loadSongs(uri)
            } catch (_: Exception) {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val savedFolder = preferences.getString(
            "music_folder",
            null
        )

        if (savedFolder != null) {
            folderUri = savedFolder
            loadSongs(Uri.parse(savedFolder))
        }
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

    // CARGAR TODA LA BIBLIOTECA COMO COLA

    fun playSong(song: Song) {
        val index = songs.indexOfFirst {
            it.uri == song.uri
        }

        if (index < 0) return

        val playlist = songs.map { track ->
            MediaItem.Builder()
                .setUri(track.uri)
                .setMediaId(track.uri.toString())
                .build()
        }

        player.setMediaItems(
            playlist,
            index,
            0L
        )

        // REPETIR TODA LA LISTA

        player.repeatMode = Player.REPEAT_MODE_ALL

        selectedSong = song
        currentPosition = 0L
        duration = 0L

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

            Text(
                "◉",
                fontSize = 32.sp,
                color = Color.White
            )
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
                    if (selectedSong?.artwork != null) {
                        Image(
                            bitmap = selectedSong!!.artwork!!.asImageBitmap(),
                            contentDescription = "Carátula del álbum",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            "♫",
                            fontSize = 100.sp,
                            color = Color.White
                        )
                    }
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

                // BARRA DE DURACIÓN

                Spacer(Modifier.height(12.dp))

                AeroWaveSeekBar(
                    currentPosition = currentPosition,
                    duration = duration,
                    onSeek = { position ->
                        player.seekTo(position)
                        currentPosition = position
                    }
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    TextButton(
                        onClick = {
                            if (player.hasPreviousMediaItem()) {
                                player.seekToPreviousMediaItem()
                            } else {
                                player.seekToPreviousMediaItem()
                            }
                        }
                    ) {
                        Text(
                            "|◀",
                            fontSize = 25.sp,
                            color = Color.White
                        )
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

                    TextButton(
                        onClick = {
                            player.seekToNextMediaItem()
                        }
                    ) {
                        Text(
                            "▶|",
                            fontSize = 25.sp,
                            color = Color.White
                        )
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

        Button(
            onClick = { folderPicker.launch(null) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White.copy(alpha = 0.25f),
                contentColor = Color.White
            )
        ) {
            Text(
                if (folderUri == null)
                    "＋ Elegir carpeta de música"
                else
                    "↻ Cambiar carpeta de música"
            )
        }

        if (loading) {
            Text(
                "Cargando tu música...",
                color = Color.White,
                modifier = Modifier.padding(8.dp)
            )
        }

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

        if (folderUri != null && songs.isEmpty() && !loading) {
            Text(
                "No se encontraron archivos de audio en esta carpeta.",
                color = Color.White,
                modifier = Modifier.padding(8.dp)
            )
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
                        if (song.artwork != null) {
                            Image(
                                bitmap = song.artwork.asImageBitmap(),
                                contentDescription = "Carátula",
                                modifier = Modifier.size(52.dp),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                "♫",
                                fontSize = 25.sp,
                                color = Color.White
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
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
                            Text(
                                "♪",
                                color = Color.White,
                                fontSize = 20.sp
                            )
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
