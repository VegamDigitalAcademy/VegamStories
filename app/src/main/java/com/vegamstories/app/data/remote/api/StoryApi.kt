package com.vegamstories.app.data.remote.api

import com.vegamstories.app.data.remote.dto.DeleteProfileRequest
import com.vegamstories.app.data.remote.dto.LanguageDto
import com.vegamstories.app.data.remote.dto.ProfileDto
import com.vegamstories.app.data.remote.dto.SaveProfileRequest
import com.vegamstories.app.data.remote.dto.SyncProfileLibraryRequest
import com.vegamstories.app.data.remote.dto.UsernameAvailableRequest
import com.vegamstories.app.data.remote.dto.SetStoryLikeRequest
import com.vegamstories.app.data.remote.dto.StoryLikeCountRow
import com.vegamstories.app.data.remote.dto.SupabaseCategoryRow
import com.vegamstories.app.data.remote.dto.SupabaseStoryRow
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Supabase REST API (PostgREST), base URL = https://<project>.supabase.co/rest/v1/
 * Stories normally come from the catalogue in R2 ([CatalogueApi]); the story calls here are its
 * fallback. Like counts and likes always go through here.
 * Auth headers are added by the OkHttp interceptor in NetworkModule.
 * Row Level Security on the server decides what is visible (published stories only).
 */
interface StoryApi {

    /** Categories with their names in every language, in display order. */
    @GET("categories")
    suspend fun getCategories(
        @Query("select") select: String = "id,sort_order,category_translations(language,name)",
        @Query("order") order: String = "sort_order.asc",
    ): List<SupabaseCategoryRow>

    /** GET /languages: the languages story texts can be in, in display order (added in the admin site). */
    @GET("languages")
    suspend fun getLanguages(
        @Query("select") select: String = "code,name,native_name,sort_order",
        @Query("order") order: String = "sort_order.asc",
    ): List<LanguageDto>

    /** Published stories with every language version and its pages embedded, newest first. */
    @GET("stories")
    suspend fun getStories(
        @Query("select") select: String =
            "id,category_id,episode,published_at,like_count," +
                "story_translations(language,title,summary,cover_url,body,video_url,video_title,video_description,video_thumbnail_url)," +
                "story_pages(language,page_index,image_url)",
        @Query("is_published") isPublished: String = "eq.true",
        @Query("order") order: String = "published_at.desc",
        @Query("story_pages.order") pagesOrder: String = "page_index.asc",
    ): List<SupabaseStoryRow>

    /** Every published story's like count: a few bytes a story, read with each refresh. */
    @GET("stories")
    suspend fun getLikeCounts(
        @Query("select") select: String = "id,like_count",
        @Query("is_published") isPublished: String = "eq.true",
    ): List<StoryLikeCountRow>

    /** Likes or unlikes a story for this device. Returns the story's new like count, e.g. `42`. */
    @POST("rpc/set_story_like")
    suspend fun setStoryLike(@Body body: SetStoryLikeRequest): Int

    // ----- Profiles (supabase/migrations/008_profiles.sql) -----

    /** Whether a username is free and allowed, e.g. `true`. */
    @POST("rpc/username_available")
    suspend fun usernameAvailable(@Body body: UsernameAvailableRequest): Boolean

    /** Creates or changes this device's profile. HTTP 409 "username_taken" when someone has the name. */
    @POST("rpc/save_profile")
    suspend fun saveProfile(@Body body: SaveProfileRequest): ProfileDto

    /** Deletes this device's profile with its favorites and reads. */
    @POST("rpc/delete_profile")
    suspend fun deleteProfile(@Body body: DeleteProfileRequest)

    /** Replaces the server's copy of this device's favorites and reads. */
    @POST("rpc/sync_profile_library")
    suspend fun syncProfileLibrary(@Body body: SyncProfileLibraryRequest)
}
