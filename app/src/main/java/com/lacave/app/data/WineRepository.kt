
package com.lacave.app.data
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlin.time.Duration.Companion.minutes
import java.util.UUID

@Serializable
private data class UpdateWineLabelParams(
    @SerialName("p_group_id")
    val groupId: String,

    @SerialName("p_wine_id")
    val wineId: String,

    @SerialName("p_label_photo")
    val labelPhoto: String
)

class WineRepository {

    private val client = SupabaseManager.client

    suspend fun getWines(): List<Wine> {
        return client
            .from("wines")
            .select()
            .decodeList<Wine>()
    }

    suspend fun searchWines(query: String): List<Wine> {
        val wines = getWines()

        if (query.isBlank()) return wines

        return wines.filter { wine ->
            listOfNotNull(
                wine.name,
                wine.producer,
                wine.denomination,
                wine.region,
                wine.country,
                wine.vintage?.toString()
            ).any {
                it.contains(query, ignoreCase = true)
            }
        }
    }

    suspend fun uploadLabelPhoto(
        groupId: String,
        wineId: String,
        imageBytes: ByteArray
    ): String {

        require(imageBytes.isNotEmpty()) {
            "Immagine vuota"
        }

        require(imageBytes.size <= 5 * 1024 * 1024) {
            "Immagine troppo grande: massimo 5 MB"
        }

        val path = "$groupId/$wineId/${UUID.randomUUID()}.jpg"

        // Caricamento fotografia
        client.storage
            .from("wine-labels")
            .upload(path, imageBytes)

        // Aggiornamento database tramite RPC
        
        client.postgrest.rpc(
            function = "update_wine_label_photo",
            parameters = buildJsonObject {
                put("p_group_id", groupId)
                put("p_wine_id", wineId)
                put("p_label_photo", path)
            }
        )

        return path
    }

    suspend fun getLabelPhotoUrl(path: String): String {
        return client.storage
            .from("wine-labels")
            .createSignedUrl(
                path = path,
                expiresIn = 60.minutes
            )
    }
}
