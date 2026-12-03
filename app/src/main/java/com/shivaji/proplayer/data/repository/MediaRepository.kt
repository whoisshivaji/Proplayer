package com.shivaji.proplayer.data.repository

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.shivaji.proplayer.data.local.ProPlayerDao
import com.shivaji.proplayer.data.local.VideoHistoryEntity
import com.shivaji.proplayer.data.model.AudioItem
import com.shivaji.proplayer.data.model.FolderItem
import com.shivaji.proplayer.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaRepository(
    private val context: Context,
    val dao: ProPlayerDao
) {
    suspend fun scanAllVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<VideoItem>()
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE
        )

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
            val displayCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val path = cursor.getString(dataCol) ?: continue
                val file = File(path)
                if (!file.exists()) continue

                val displayName = cursor.getString(displayCol) ?: file.name
                val title = cursor.getString(titleCol) ?: displayName
                val duration = cursor.getLong(durCol)
                val size = cursor.getLong(sizeCol)
                val dateAdded = cursor.getLong(dateCol)
                val width = cursor.getInt(widthCol)
                val height = cursor.getInt(heightCol)
                val mime = cursor.getString(mimeCol) ?: "video/*"
                val resolution = if (width > 0 && height > 0) "${width}x${height}" else ""

                val parentFile = file.parentFile
                val folderPath = parentFile?.absolutePath ?: "/"
                val folderName = parentFile?.name ?: "Internal Storage"
                val contentUri = ContentUris.withAppendedId(collection, id)

                list.add(
                    VideoItem(
                        id = id,
                        title = title,
                        displayName = displayName,
                        path = path,
                        uri = contentUri,
                        durationMs = duration,
                        sizeBytes = size,
                        dateAddedSec = dateAdded,
                        folderName = folderName,
                        folderPath = folderPath,
                        resolution = resolution,
                        mimeType = mime
                    )
                )
            }
        }
        list
    }

    suspend fun scanAllAudio(): List<AudioItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<AudioItem>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED
        )

        context.contentResolver.query(
            collection,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} > 5000",
            null,
            "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val path = cursor.getString(dataCol) ?: continue
                if (!File(path).exists()) continue

                list.add(
                    AudioItem(
                        id = id,
                        title = cursor.getString(titleCol) ?: File(path).nameWithoutExtension,
                        artist = cursor.getString(artistCol) ?: "Unknown Artist",
                        album = cursor.getString(albumCol) ?: "Unknown Album",
                        path = path,
                        uri = ContentUris.withAppendedId(collection, id),
                        durationMs = cursor.getLong(durCol),
                        sizeBytes = cursor.getLong(sizeCol),
                        dateAddedSec = cursor.getLong(dateCol)
                    )
                )
            }
        }
        list
    }

    fun groupByFolders(videos: List<VideoItem>): List<FolderItem> {
        return videos
            .groupBy { it.folderPath }
            .map { (path, items) ->
                FolderItem(
                    name = items.firstOrNull()?.folderName ?: File(path).name,
                    path = path,
                    videoCount = items.size,
                    totalSizeBytes = items.sumOf { it.sizeBytes }
                )
            }
            .sortedByDescending { it.videoCount }
    }

    suspend fun savePlaybackProgress(
        path: String,
        uriString: String,
        title: String,
        durationMs: Long,
        positionMs: Long,
        speed: Float = 1.0f,
        audioIndex: Int = -1,
        subtitleIndex: Int = -1,
        externalSubUri: String? = null,
        audioDelay: Long = 0L,
        subtitleDelay: Long = 0L
    ) {
        val existing = dao.getHistoryByPath(path)
        val completed = durationMs > 0L && positionMs >= (durationMs * 0.95).toLong()
        val entity = VideoHistoryEntity(
            mediaPath = path,
            mediaUri = uriString,
            title = title,
            durationMs = durationMs,
            lastPositionMs = positionMs,
            lastPlayedAt = System.currentTimeMillis(),
            isCompleted = completed,
            isFavorite = existing?.isFavorite ?: false,
            isHidden = existing?.isHidden ?: false,
            savedSpeed = speed,
            audioTrackIndex = audioIndex,
            subtitleTrackIndex = subtitleIndex,
            externalSubtitleUri = externalSubUri ?: existing?.externalSubtitleUri,
            audioDelayMs = audioDelay,
            subtitleDelayMs = subtitleDelay
        )
        dao.upsertHistory(entity)
    }
}
