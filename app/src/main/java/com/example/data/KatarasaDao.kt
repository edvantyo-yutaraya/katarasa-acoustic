package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KatarasaDao {

    @Query("SELECT * FROM stage_sessions WHERE activeSession = 1 ORDER BY id DESC LIMIT 1")
    fun observeActiveStage(): Flow<StageEntity?>

    @Query("SELECT * FROM stage_sessions WHERE activeSession = 1 ORDER BY id DESC LIMIT 1")
    suspend fun getActiveStageOnce(): StageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStage(stage: StageEntity): Long

    @Update
    suspend fun updateStage(stage: StageEntity)

    @Query("UPDATE stage_sessions SET acceptingRequests = :accepting, updatedAtMillis = :now WHERE id = :stageId")
    suspend fun updateAcceptingRequests(stageId: Long, accepting: Boolean, now: Long)

    @Query("UPDATE stage_sessions SET cafeName = :cafeName, title = :title, performerName = :performerName, updatedAtMillis = :now WHERE id = :stageId")
    suspend fun updateStageDetails(stageId: Long, cafeName: String, title: String, performerName: String, now: Long)

    @Query(
        "UPDATE stage_sessions SET performerName = :performerName, artistGenre = :artistGenre, " +
            "artistBio = :artistBio, performDate = :performDate, performTime = :performTime, updatedAtMillis = :now " +
            "WHERE id = :stageId"
    )
    suspend fun updateArtistProfile(
        stageId: Long,
        performerName: String,
        artistGenre: String,
        artistBio: String,
        performDate: String,
        performTime: String,
        now: Long
    )

    @Query("UPDATE stage_sessions SET artistImagePath = :imagePath, updatedAtMillis = :now WHERE id = :stageId")
    suspend fun updateArtistImage(stageId: Long, imagePath: String?, now: Long)

    @Query("UPDATE stage_sessions SET sawerRecipient = :recipient, sawerMessage = :message, updatedAtMillis = :now WHERE id = :stageId")
    suspend fun updateSawerInfo(stageId: Long, recipient: String, message: String, now: Long)

    @Query("UPDATE stage_sessions SET qrisImagePath = :imagePath, updatedAtMillis = :now WHERE id = :stageId")
    suspend fun updateQrisImage(stageId: Long, imagePath: String?, now: Long)

    @Query("UPDATE stage_sessions SET nowPlayingTitle = :title, nowPlayingArtist = :artist, nowPlayingRequester = :requester, updatedAtMillis = :now WHERE id = :stageId")
    suspend fun updateNowPlaying(stageId: Long, title: String?, artist: String?, requester: String?, now: Long)

    @Query("SELECT * FROM song_requests WHERE stageId = :stageId")
    fun observeRequestsForStage(stageId: Long): Flow<List<SongRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: SongRequestEntity): Long

    @Query("SELECT * FROM song_requests WHERE id = :requestId LIMIT 1")
    suspend fun getRequestById(requestId: Long): SongRequestEntity?

    @Query(
        "UPDATE song_requests SET songTitle = :songTitle, artistName = :artistName, requesterName = :requesterName, " +
            "tableNumber = :tableNumber, dedication = :dedication, vibeTag = :vibeTag, updatedAtMillis = :now " +
            "WHERE id = :requestId AND status = 'queued'"
    )
    suspend fun updateQueuedRequest(
        requestId: Long,
        songTitle: String,
        artistName: String,
        requesterName: String,
        tableNumber: String?,
        dedication: String?,
        vibeTag: String?,
        now: Long
    )

    @Query("UPDATE song_requests SET upvoteCount = :upvoteCount, guestUpvoted = :guestUpvoted, updatedAtMillis = :now WHERE id = :requestId")
    suspend fun updateUpvote(requestId: Long, upvoteCount: Int, guestUpvoted: Boolean, now: Long)

    @Query("UPDATE song_requests SET status = :status, updatedAtMillis = :now WHERE id = :requestId")
    suspend fun updateRequestStatus(requestId: Long, status: String, now: Long)

    @Query("UPDATE song_requests SET source = :source, status = 'queued', updatedAtMillis = :now WHERE id = :requestId")
    suspend fun updateRequestSource(requestId: Long, source: String, now: Long)

    @Query("UPDATE song_requests SET status = 'played', updatedAtMillis = :now WHERE stageId = :stageId AND status = 'playing'")
    suspend fun finishCurrentlyPlayingRequests(stageId: Long, now: Long)

    @Query("DELETE FROM song_requests WHERE id = :requestId")
    suspend fun deleteRequestById(requestId: Long)

    @Query("DELETE FROM song_requests WHERE stageId = :stageId")
    suspend fun clearRequestsForStage(stageId: Long)

    @Transaction
    suspend fun setRequestAsNowPlaying(
        stageId: Long,
        request: SongRequestEntity,
        now: Long
    ) {
        finishCurrentlyPlayingRequests(stageId, now)
        updateRequestStatus(request.id, RequestStatus.PLAYING.raw, now)
        val requesterLabel = if (request.isMusicianPlaylist && request.requesterName == "Playlist Musisi") {
            null
        } else {
            buildString {
                append(request.requesterName)
                if (!request.tableNumber.isNullOrBlank()) {
                    append(" • ")
                    append(request.tableNumber)
                }
            }
        }
        updateNowPlaying(
            stageId = stageId,
            title = request.songTitle,
            artist = request.artistName,
            requester = requesterLabel,
            now = now
        )
    }

    @Transaction
    suspend fun updateStatusAndSyncNowPlaying(
        stageId: Long,
        requestId: Long,
        newStatus: RequestStatus,
        clearNowPlaying: Boolean,
        now: Long
    ) {
        updateRequestStatus(requestId, newStatus.raw, now)
        if (clearNowPlaying) {
            updateNowPlaying(stageId, null, null, null, now)
        }
    }

    @Query("SELECT * FROM repertoire_songs WHERE stageId = :stageId ORDER BY LOWER(title) ASC")
    fun observeRepertoireForStage(stageId: Long): Flow<List<RepertoireSongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepertoireSong(song: RepertoireSongEntity): Long

    @Query("DELETE FROM repertoire_songs WHERE id = :songId")
    suspend fun deleteRepertoireSongById(songId: Long)
}
