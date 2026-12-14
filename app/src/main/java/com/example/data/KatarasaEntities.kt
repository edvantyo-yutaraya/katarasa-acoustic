package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class RequestStatus(val raw: String) {
    QUEUED("queued"),
    PLAYING("playing"),
    PLAYED("played"),
    DECLINED("declined");

    companion object {
        fun fromRaw(raw: String?): RequestStatus =
            entries.firstOrNull { it.raw == raw } ?: QUEUED
    }
}

enum class RequestSource(val raw: String) {
    MUSICIAN("musician"),
    GUEST("guest");

    companion object {
        fun fromRaw(raw: String?): RequestSource =
            entries.firstOrNull { it.raw == raw } ?: GUEST
    }
}

@Entity(tableName = "stage_sessions")
data class StageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cafeName: String = "Katarasa",
    val title: String = "Katarasa Friday Night Acoustic",
    val performerName: String = "Katarasa Acoustic",
    val artistGenre: String = "Acoustic • Indie Pop",
    val artistBio: String = "Membawakan lagu-lagu akustik hangat dan aransemen santai untuk menemani malam kamu di Katarasa.",
    val performDate: String = "Jumat, 14 Desember 2026",
    val performTime: String = "20:00 - 23:00 WIB",
    val artistImagePath: String? = null,
    val sawerRecipient: String = "Katarasa Acoustic",
    val sawerMessage: String = "Scan barcode QRIS di bawah ini untuk memberikan saweran & dukungan kepada musisi malam ini.",
    val qrisImagePath: String? = null,
    val acceptingRequests: Boolean = true,
    val activeSession: Boolean = true,
    val nowPlayingTitle: String? = null,
    val nowPlayingArtist: String? = null,
    val nowPlayingRequester: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "song_requests")
data class SongRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val stageId: Long,
    val requesterName: String,
    val tableNumber: String? = null,
    val songTitle: String,
    val artistName: String,
    val dedication: String? = null,
    val vibeTag: String? = null,
    val status: String = RequestStatus.QUEUED.raw,
    val source: String = RequestSource.GUEST.raw,
    val upvoteCount: Int = 0,
    val guestUpvoted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val requestStatus: RequestStatus
        get() = RequestStatus.fromRaw(status)

    val requestSource: RequestSource
        get() = RequestSource.fromRaw(source)

    val isMusicianPlaylist: Boolean
        get() = requestSource == RequestSource.MUSICIAN
}

@Entity(tableName = "repertoire_songs")
data class RepertoireSongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val stageId: Long,
    val title: String,
    val artist: String,
    val genre: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
