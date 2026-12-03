package com.shivaji.proplayer.data.model

import android.net.Uri

data class VideoItem(
    val id: Long,
    val title: String,
    val displayName: String,
    val path: String,
    val uri: Uri,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val folderName: String,
    val folderPath: String,
    val resolution: String = "",
    val mimeType: String = "video/*",
    val lastPositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false
) {
    val progressFraction: Float
        get() = if (durationMs > 0L && lastPositionMs > 0L) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val isCompleted: Boolean
        get() = durationMs > 0L && lastPositionMs >= (durationMs * 0.95).toLong()
}

data class AudioItem(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val path: String,
    val uri: Uri,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long
)

data class FolderItem(
    val name: String,
    val path: String,
    val videoCount: Int,
    val totalSizeBytes: Long
)

enum class SortOption(val label: String) {
    DATE_DESC("Newest First"),
    DATE_ASC("Oldest First"),
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    SIZE_DESC("Largest First"),
    DURATION_DESC("Longest First")
}
