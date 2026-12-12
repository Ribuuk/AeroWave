
package com.aerowave.music

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile

data class Song(
    val title: String,
    val artist: String,
    val uri: Uri,
    val artwork: Bitmap? = null
)

fun readArtwork(context: Context, uri: Uri): Bitmap? {
    return try {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(context, uri)
        val artwork = retriever.embeddedPicture
        retriever.release()

        if (artwork != null) {
            android.graphics.BitmapFactory.decodeByteArray(
                artwork, 0, artwork.size
            )
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }
}

fun scanFolder(context: Context, treeUri: Uri): List<Song> {
    val songs = mutableListOf<Song>()

    fun scan(directory: DocumentFile) {
        directory.listFiles().forEach { file ->
            if (file.isDirectory) {
                scan(file)
            } else {
                val name = file.name ?: return@forEach
                val extension = name.substringAfterLast(
                    ".", ""
                ).lowercase()

                if (extension in listOf(
                        "mp3", "flac", "opus", "ogg",
                        "m4a", "aac", "wav", "amr",
                        "wma", "3gp"
                    )
                ) {
                    val title = name.substringBeforeLast(".")
                    songs.add(
                        Song(
                            title = title,
                            artist = "Archivo local",
                            uri = file.uri,
                            artwork = readArtwork(context, file.uri)
                        )
                    )
                }
            }
        }
    }

    try {
        val root = DocumentFile.fromTreeUri(context, treeUri)
        if (root != null) scan(root)
    } catch (e: Exception) {
        e.printStackTrace()
    }

    return songs.sortedBy { it.title.lowercase() }
}
