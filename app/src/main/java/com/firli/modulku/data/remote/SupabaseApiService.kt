package com.firli.modulku.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface SupabaseApiService {
    // Authentication (GoTrue)
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseAuthRequest
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseAuthRequest
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Header("apikey") apiKey: String,
        @Body body: SupabaseRecoverRequest
    ): Response<Unit>

    @POST("auth/v1/logout")
    suspend fun signOut(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String
    ): Response<Unit>

    // Profiles
    @GET("rest/v1/profiles")
    suspend fun getProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idEq: String
    ): Response<List<SupabaseProfileDto>>

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/profiles")
    suspend fun upsertProfile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body body: SupabaseProfileDto
    ): Response<Unit>

    // Courses
    @GET("rest/v1/courses")
    suspend fun getCourses(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdEq: String
    ): Response<List<SupabaseCourseDto>>

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/courses")
    suspend fun upsertCourses(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body body: List<SupabaseCourseDto>
    ): Response<Unit>

    // Modules
    @GET("rest/v1/modules")
    suspend fun getModules(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdEq: String
    ): Response<List<SupabaseModuleDto>>

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/modules")
    suspend fun upsertModules(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body body: List<SupabaseModuleDto>
    ): Response<Unit>

    @DELETE("rest/v1/modules")
    suspend fun deleteModule(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idEq: String
    ): Response<Unit>

    // Notes
    @GET("rest/v1/notes")
    suspend fun getNotes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdEq: String
    ): Response<List<SupabaseNoteDto>>

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/notes")
    suspend fun upsertNotes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body body: List<SupabaseNoteDto>
    ): Response<Unit>

    // Assignments
    @GET("rest/v1/assignments")
    suspend fun getAssignments(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("user_id") userIdEq: String
    ): Response<List<SupabaseAssignmentDto>>

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/assignments")
    suspend fun upsertAssignments(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body body: List<SupabaseAssignmentDto>
    ): Response<Unit>

    // Bookmarks & Study History
    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/bookmarks")
    suspend fun upsertBookmarks(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body body: List<SupabaseBookmarkDto>
    ): Response<Unit>

    @Headers("Prefer: resolution=merge-duplicates")
    @POST("rest/v1/study_history")
    suspend fun upsertHistory(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body body: List<SupabaseHistoryDto>
    ): Response<Unit>

    // Supabase Storage (Private Bucket Upload & Signed URL)
    @POST("storage/v1/object/modulku-docs/{path}")
    suspend fun uploadDocument(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("x-upsert") upsert: String = "true",
        @Path(value = "path", encoded = true) path: String,
        @Body fileBody: RequestBody
    ): Response<ResponseBody>

    @POST("storage/v1/object/sign/modulku-docs/{path}")
    suspend fun createSignedUrl(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Path(value = "path", encoded = true) path: String,
        @Body body: SupabaseSignUrlRequest = SupabaseSignUrlRequest()
    ): Response<SupabaseSignUrlResponse>

    @Streaming
    @GET
    suspend fun downloadFromUrl(@Url fullUrl: String): Response<ResponseBody>
}

object SupabaseClientProvider {
    val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            anonKey.isNotBlank() &&
            anonKey != "YOUR_SUPABASE_ANON_KEY"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    fun getService(): SupabaseApiService? {
        if (!isConfigured) return null
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApiService::class.java)
    }
}
