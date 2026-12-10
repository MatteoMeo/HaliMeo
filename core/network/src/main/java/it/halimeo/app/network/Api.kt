package it.halimeo.app.network

import it.halimeo.core.model.DiaryEntryDto
import retrofit2.http.*
import okhttp3.MultipartBody
import okhttp3.ResponseBody

interface HaliMeoApi {
    @POST("v1/auth/login") suspend fun login(@Body request: LoginRequest): TokenResponse
    @POST("v1/auth/register") suspend fun register(@Body request: RegisterRequest): TokenResponse
    @POST("v1/auth/social/{provider}") suspend fun socialLogin(@Path("provider") provider: String, @Body request: SocialLoginRequest): TokenResponse
    @POST("v1/auth/social/{provider}/link") suspend fun linkSocialIdentity(@Header("Authorization") auth: String, @Path("provider") provider: String, @Body request: SocialLoginRequest): Map<String, Any>
    @GET("v1/auth/social/identities") suspend fun socialIdentities(@Header("Authorization") auth: String): SocialIdentitiesResponse
    @POST("v1/auth/password-reset/request") suspend fun requestPasswordReset(@Body request: PasswordResetRequest): PasswordResetResponse
    @POST("v1/auth/password-reset/confirm") suspend fun confirmPasswordReset(@Body request: PasswordResetConfirmRequest): PasswordResetResponse
    @POST("v1/auth/redeem-invite") suspend fun redeem(@Header("Authorization") auth: String, @Body request: RedeemInviteRequest): TokenResponse
    @GET("v1/auth/me") suspend fun me(@Header("Authorization") auth: String): AccountInfo
    @GET("v1/profile") suspend fun profile(@Header("Authorization") auth: String): ProfileResponse
    @PUT("v1/profile") suspend fun updateProfile(@Header("Authorization") auth: String, @Body request: ProfileUpdateRequest): ProfileResponse
    @Multipart @POST("v1/profile/photo") suspend fun uploadProfilePhoto(@Header("Authorization") auth: String, @Part photo: MultipartBody.Part): Map<String, Any>
    @Streaming @GET("v1/users/{userId}/profile-photo") suspend fun downloadProfilePhoto(@Header("Authorization") auth: String, @Path("userId") userId: String): ResponseBody
    @POST("v1/admin/invites") suspend fun createInvite(@Header("Authorization") auth: String, @Body request: InviteRequest): InviteResponse
    @POST("v1/sync") suspend fun sync(@Header("Authorization") auth: String, @Body request: SyncRequest): SyncResponse
    @GET("v1/social/feed") suspend fun socialFeed(@Header("Authorization") auth: String): SocialFeedResponse
    @POST("v1/entries/{entryId}/like") suspend fun likeEntry(@Header("Authorization") auth: String, @Path("entryId") entryId: String): Map<String, Any>
    @DELETE("v1/entries/{entryId}/like") suspend fun unlikeEntry(@Header("Authorization") auth: String, @Path("entryId") entryId: String): Map<String, Any>
    @GET("v1/entries/{entryId}/comments") suspend fun comments(@Header("Authorization") auth: String, @Path("entryId") entryId: String): Map<String, List<SocialComment>>
    @POST("v1/entries/{entryId}/comments") suspend fun addComment(@Header("Authorization") auth: String, @Path("entryId") entryId: String, @Body request: SocialCommentRequest): SocialCommentResponse
    @DELETE("v1/comments/{commentId}") suspend fun deleteComment(@Header("Authorization") auth: String, @Path("commentId") commentId: String): Map<String, Boolean>
    @GET("v1/albums") suspend fun albums(@Header("Authorization") auth: String): SocialAlbumsResponse
    @POST("v1/albums") suspend fun createAlbum(@Header("Authorization") auth: String, @Body request: AlbumRequest): SocialAlbum
    @GET("v1/albums/{albumId}") suspend fun album(@Header("Authorization") auth: String, @Path("albumId") albumId: String): SocialAlbumDetail
    @POST("v1/albums/{albumId}/entries") suspend fun addAlbumEntry(@Header("Authorization") auth: String, @Path("albumId") albumId: String, @Body request: AlbumEntryRequest): Map<String, Boolean>
    @DELETE("v1/albums/{albumId}/entries/{entryId}") suspend fun removeAlbumEntry(@Header("Authorization") auth: String, @Path("albumId") albumId: String, @Path("entryId") entryId: String): Map<String, Boolean>
    @Multipart @POST("v1/entries/{entryId}/photo") suspend fun uploadPhoto(@Header("Authorization") auth: String, @Path("entryId") entryId: String, @Query("photoUpdatedAt") photoUpdatedAt: Long, @Part photo: MultipartBody.Part): Map<String, Any>
    @Streaming @GET("v1/entries/{entryId}/photo") suspend fun downloadPhoto(@Header("Authorization") auth: String, @Path("entryId") entryId: String, @Query("maxDimension") maxDimension: Int = 1280): ResponseBody
    @DELETE("v1/entries/{entryId}/photo") suspend fun deletePhoto(@Header("Authorization") auth: String, @Path("entryId") entryId: String, @Query("photoUpdatedAt") photoUpdatedAt: Long): Map<String, Any>
    @GET("v1/health") suspend fun health(): Map<String, Any>
}
