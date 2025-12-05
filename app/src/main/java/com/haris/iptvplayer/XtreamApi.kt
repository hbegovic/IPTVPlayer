package com.haris.iptvplayer

import okhttp3.ResponseBody
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query



// ----------------------------
// MODELI PODATAKA (JSON → Kotlin)
// ----------------------------

// odgovor za user info
data class UserInfoResponse(
    @SerializedName("user_info") val userInfo: UserInfo?
)

// user info
data class UserInfo(
    val status: String?,
    val username: String?,
    @SerializedName("exp_date") val expDate: String?
)

// JEDAN LIVE KANAL
data class LiveStream(
    @SerializedName("stream_id") val streamId: Int,
    @SerializedName("name") val name: String,
    @SerializedName("category_id") val categoryId: String?,
    @SerializedName("stream_icon") val streamIcon: String?
)

// ----------------------------
// RETROFIT API INTERFACE
// ----------------------------

interface XtreamApi {

    // login / provjera usera
    @GET("player_api.php")
    suspend fun getUserInfo(
        @Query("username") username: String,
        @Query("password") password: String
    ): UserInfoResponse

    // RAW login odgovor kao tekst (bez Gson parsiranja)
    @GET("player_api.php")
    suspend fun getUserInfoRaw(
        @Query("username") username: String,
        @Query("password") password: String
    ): ResponseBody

    // RAW lista live kanala kao tekst
    @GET("player_api.php")
    suspend fun getLiveStreamsRaw(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_live_streams"
    ): ResponseBody

    // LISTA LIVE KANALA
    @GET("player_api.php")
    suspend fun getLiveStreams(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_live_streams"
    ): List<LiveStream>
}

// ----------------------------
// RETROFIT CLIENT (server URL + logging)
// ----------------------------

object XtreamClient {

    fun create(baseUrl: String): XtreamApi {

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

        // Server url mora završiti sa "/"
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

        val retrofit = Retrofit.Builder()
            .baseUrl(normalized)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()

        return retrofit.create(XtreamApi::class.java)
    }
}
