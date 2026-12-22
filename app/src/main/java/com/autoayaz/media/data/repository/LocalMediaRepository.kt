package com.autoayaz.media.data.repository

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.autoayaz.media.data.model.MediaEntry
import com.autoayaz.media.data.model.MediaSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalMediaRepository(private val context: Context) {

    suspend fun scanAudio(): List<MediaEntry> = withContext(Dispatchers.IO) {
        val entries = mutableListOf<MediaEntry>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Audio.Media.ALBUM_ID
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val bucketCol = cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Ses Dosyası"
                    val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Bilinmeyen Sanatçı"
                    val album = cursor.getString(albumCol).orEmpty()
                    val duration = cursor.getLong(durationCol)
                    val folder = if (bucketCol >= 0) cursor.getString(bucketCol) ?: "Müzik" else "Müzik"
                    val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else -1L
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                    )
                    val artUri = if (albumId > 0L) {
                        "content://media/external/audio/albumart/$albumId"
                    } else {
                        null
                    }
                    entries.add(
                        MediaEntry(
                            id = "local_audio_$id",
                            title = title,
                            subtitle = if (album.isNotBlank()) "$artist • $album" else artist,
                            streamUrl = contentUri.toString(),
                            sourceType = MediaSourceType.LOCAL_AUDIO,
                            artworkUrl = artUri,
                            group = folder,
                            durationMs = duration,
                            isLive = false,
                            isVideo = false
                        )
                    )
                }
            }
        }
        entries
    }

    suspend fun scanVideos(): List<MediaEntry> = withContext(Dispatchers.IO) {
        val entries = mutableListOf<MediaEntry>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Video"
                    val duration = cursor.getLong(durationCol)
                    val folder = if (bucketCol >= 0) cursor.getString(bucketCol) ?: "Videolar" else "Videolar"
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id
                    )
                    entries.add(
                        MediaEntry(
                            id = "local_video_$id",
                            title = title,
                            subtitle = folder,
                            streamUrl = contentUri.toString(),
                            sourceType = MediaSourceType.LOCAL_VIDEO,
                            group = folder,
                            durationMs = duration,
                            isLive = false,
                            isVideo = true
                        )
                    )
                }
            }
        }
        entries
    }
}
