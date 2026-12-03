package com.shivaji.proplayer.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "video_history")
data class VideoHistoryEntity(
    @PrimaryKey val mediaPath: String,
    val mediaUri: String,
    val title: String,
    val durationMs: Long,
    val lastPositionMs: Long,
    val lastPlayedAt: Long,
    val isCompleted: Boolean = false,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val savedSpeed: Float = 1.0f,
    val audioTrackIndex: Int = -1,
    val subtitleTrackIndex: Int = -1,
    val externalSubtitleUri: String? = null,
    val audioDelayMs: Long = 0L,
    val subtitleDelayMs: Long = 0L
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val playlistId: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaPath"]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val mediaPath: String,
    val mediaUri: String,
    val title: String,
    val durationMs: Long,
    val sortOrder: Int = 0
)
