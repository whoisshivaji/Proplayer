package com.shivaji.proplayer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProPlayerDao {

    @Query("SELECT * FROM video_history")
    fun observeAllHistory(): Flow<List<VideoHistoryEntity>>

    @Query("SELECT * FROM video_history WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC")
    fun observeRecentHistory(): Flow<List<VideoHistoryEntity>>

    @Query("SELECT * FROM video_history WHERE lastPositionMs > 0 AND isCompleted = 0 ORDER BY lastPlayedAt DESC")
    fun observeContinueWatching(): Flow<List<VideoHistoryEntity>>

    @Query("SELECT * FROM video_history WHERE isFavorite = 1 ORDER BY lastPlayedAt DESC")
    fun observeFavorites(): Flow<List<VideoHistoryEntity>>

    @Query("SELECT * FROM video_history WHERE mediaPath = :path LIMIT 1")
    suspend fun getHistoryByPath(path: String): VideoHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entity: VideoHistoryEntity)

    @Query("UPDATE video_history SET lastPositionMs = 0, lastPlayedAt = 0, isCompleted = 0 WHERE mediaPath = :path")
    suspend fun clearSingleHistory(path: String)

    @Query("UPDATE video_history SET lastPositionMs = 0, lastPlayedAt = 0, isCompleted = 0")
    suspend fun clearAllHistory()

    @Query("UPDATE video_history SET isFavorite = :favorite WHERE mediaPath = :path")
    suspend fun setFavorite(path: String, favorite: Boolean)

    @Query("UPDATE video_history SET isHidden = :hidden WHERE mediaPath = :path")
    suspend fun setHidden(path: String, hidden: Boolean)

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :newName WHERE playlistId = :id")
    suspend fun renamePlaylist(id: Long, newName: String)

    @Query("DELETE FROM playlists WHERE playlistId = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_items WHERE playlistId = :id")
    suspend fun deletePlaylistItems(id: Long)

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY sortOrder ASC")
    fun observePlaylistItems(playlistId: Long): Flow<List<PlaylistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addItemToPlaylist(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaPath = :mediaPath")
    suspend fun removeItemFromPlaylist(playlistId: Long, mediaPath: String)
}
