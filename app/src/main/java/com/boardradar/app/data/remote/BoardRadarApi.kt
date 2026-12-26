package com.boardradar.app.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Url

interface BoardRadarApi {
    @GET
    suspend fun fetchOpportunities(
        @Url url: String,
        @Header("If-None-Match") ifNoneMatch: String? = null
    ): Response<OpportunityFeedEnvelope>

    @GET
    suspend fun fetchAnnouncements(
        @Url url: String
    ): Response<AnnouncementsFeedEnvelope>
}
