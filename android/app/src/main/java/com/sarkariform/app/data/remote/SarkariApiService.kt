package com.sarkariform.app.data.remote

import com.sarkariform.app.BuildConfig
import com.sarkariform.app.data.model.NoticeDto
import com.sarkariform.app.data.model.NoticeListResponseDto
import com.sarkariform.app.data.model.PhotoPreset
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

interface SarkariApiService {
    @GET("api/v1/notices")
    suspend fun getNotices(
        @Query("state") state: String? = null,
        @Query("qualification") qualification: String? = null,
        @Query("category") category: String? = null,
        @Query("q") query: String? = null,
        @Query("limit") limit: Int = 50
    ): NoticeListResponseDto

    @GET("api/v1/notices/{id}")
    suspend fun getNoticeDetail(@Path("id") id: String): NoticeDto

    @GET("api/v1/tools/photo-presets")
    suspend fun getPhotoPresets(): List<PhotoPreset>

    @POST("api/v1/sync/trigger")
    suspend fun triggerLiveSync(): Map<String, String>
}

object RetrofitClient {
    @Volatile
    private var stickyBaseUrl: String? = null

    fun candidateBaseUrls(configuredUrl: String = BuildConfig.API_BASE_URL): List<String> {
        if (configuredUrl.startsWith("https://", ignoreCase = true)) {
            return listOf(configuredUrl)
        }
        return listOf(
            configuredUrl,
            "http://127.0.0.1:8000/",
            "http://10.0.2.2:8000/"
        ).distinct()
    }

    private val fallbackInterceptor = Interceptor { chain ->
        val original = chain.request()
        val orderedCandidates = buildList {
            stickyBaseUrl?.let { add(it) }
            addAll(candidateBaseUrls())
        }.distinct()

        var lastException: IOException? = null
        for (base in orderedCandidates) {
            val baseParsed = base.toHttpUrlOrNull() ?: continue
            val newUrl = original.url.newBuilder()
                .scheme(baseParsed.scheme)
                .host(baseParsed.host)
                .port(baseParsed.port)
                .build()
            val req = original.newBuilder().url(newUrl).build()
            try {
                val response = chain.proceed(req)
                stickyBaseUrl = base
                return@Interceptor response
            } catch (ioe: IOException) {
                lastException = ioe
            }
        }
        throw lastException ?: IOException("Unable to reach SarkariForm backend")
    }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(fallbackInterceptor)
        .build()

    val api: SarkariApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SarkariApiService::class.java)
    }
}
