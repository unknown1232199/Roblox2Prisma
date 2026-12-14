package com.unknown.roblox2prisma

import com.google.gson.annotations.SerializedName
import com.google.gson.JsonParser
import retrofit2.HttpException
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

fun readableApiError(error: Throwable): String {
    if (error is HttpException) {
        val detail = try {
            val body = error.response()?.errorBody()?.string()
            body?.let { JsonParser.parseString(it).asJsonObject.get("detail")?.asString }
        } catch (_: Exception) {
            null
        }
        if (!detail.isNullOrBlank()) return detail
        return when (error.code()) {
            404 -> "No se encontró ese usuario de Roblox."
            429 -> "Roblox está limitando las consultas. Esperá un momento y volvé a intentar."
            in 500..599 -> "El servicio de Roblox no está disponible temporalmente. Intentá más tarde."
            else -> "La API respondió con HTTP ${error.code()}."
        }
    }
    return error.localizedMessage ?: "No se pudo completar la consulta."
}
