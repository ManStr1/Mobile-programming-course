package com.example.gametracker.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface GameApi {
    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("api/auth/me")
    suspend fun me(): MeResponse

    @GET("api/games")
    suspend fun searchGames(
        @Query("q") query: String,
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
    ): GameListDto

    @GET("api/games/{id}")
    suspend fun gameDetail(@Path("id") id: Long): GameDetailDto

    @GET("api/games/{id}/reviews")
    suspend fun reviews(
        @Path("id") id: Long,
        @Query("sort") sort: String = "top",
    ): ReviewListDto

    @GET("api/me/entries")
    suspend fun myEntries(): EntryListDto

    @POST("api/me/entries")
    suspend fun createEntry(@Body body: EntryCreateRequest): EntryDto

    @PATCH("api/me/entries/{id}")
    suspend fun updateEntry(@Path("id") id: Long, @Body body: EntryUpdateRequest): EntryDto

    @DELETE("api/me/entries/{id}")
    suspend fun deleteEntry(@Path("id") id: Long): Response<Unit>

    @PUT("api/reviews/{entryId}/vote")
    suspend fun vote(@Path("entryId") entryId: Long, @Body body: VoteRequest): VoteResponse

    @POST("api/admin/catalog/import")
    suspend fun importCatalog(): ImportResultDto
}
