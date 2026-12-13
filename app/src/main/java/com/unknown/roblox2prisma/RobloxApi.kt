package com.unknown.roblox2prisma

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class RobloxUser(
    val id: Long,
    val name: String,
    @SerializedName("displayName") val displayName: String? = null
) {
    val label: String get() = displayName ?: name
}

data class AvatarMetadata(
    @SerializedName("playerAvatarType") val playerAvatarType: String? = null,
    val assets: List<Map<String, Any?>> = emptyList()
) {
    val rigType: String get() = playerAvatarType ?: "No informado"
}

interface RobloxApi {
    @GET("api/roblox/users/resolve")
    suspend fun resolveUser(@Query("username") username: String): RobloxUser

    @GET("api/roblox/users/{userId}/avatar")
    suspend fun getAvatar(@Path("userId") userId: Long): AvatarMetadata
}

object ApiProvider {
    fun create(): RobloxApi {
        val baseUrl = BuildConfig.API_BASE_URL.trim()
        require(baseUrl.startsWith("https://") && baseUrl.endsWith("/")) {
            "El backend todavía no está configurado. Falta publicar la API y definir ROBLOX2PRISMA_API_BASE_URL."
        }
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RobloxApi::class.java)
    }
}
