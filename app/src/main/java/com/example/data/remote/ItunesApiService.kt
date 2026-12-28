package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class ItunesSearchResponse(
    @Json(name = "resultCount") val resultCount: Int = 0,
    @Json(name = "results") val results: List<ItunesPodcastDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ItunesPodcastDto(
    @Json(name = "collectionId") val collectionId: Long? = null,
    @Json(name = "collectionName") val collectionName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "feedUrl") val feedUrl: String? = null,
    @Json(name = "artworkUrl600") val artworkUrl600: String? = null,
    @Json(name = "artworkUrl100") val artworkUrl100: String? = null,
    @Json(name = "primaryGenreName") val primaryGenreName: String? = null,
    @Json(name = "trackCount") val trackCount: Int? = null,
) {
    val bestArtworkUrl: String
        get() = artworkUrl600 ?: artworkUrl100.orEmpty()
}

interface ItunesApiService {
    @GET("search")
    suspend fun searchPodcasts(
        @Query("term") term: String,
        @Query("media") media: String = "podcast",
        @Query("entity") entity: String = "podcast",
        @Query("limit") limit: Int = 25,
    ): ItunesSearchResponse

    companion object {
        const val BASE_URL = "https://itunes.apple.com/"
    }
}
