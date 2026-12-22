
package com.lacave.app.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.minutes
import java.util.UUID

@Serializable
private data class NewWine(
    val id: String,

    @SerialName("group_id")
    val groupId: String,

    val name: String,
    val producer: String?,
    val vintage: Int?,
    val denomination: String?,
    val region: String?,
    val country: String,

    @SerialName("grape_varieties")
    val grapeVarieties: List<String>?,

    val alcohol: Double?,
    val description: String?,

    @SerialName("created_by")
    val createdBy: String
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

    suspend fun insertWine(
        groupId: String,
        name: String,
        producer: String?,
        vintage: Int?,
        denomination: String?,
        region: String?,
        country: String = "Italia",
        grapeVarieties: List<String>? = null,
        alcohol: Double? = null,
        description: String? = null
    ): String {

        require(name.isNotBlank()) {
            "Il nome del vino è obbligatorio"
        }

        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Utente non autenticato")

        val wineId = UUID.randomUUID().toString()

        val wine = NewWine(
            id = wineId,
            groupId = groupId,
            name = name.trim(),
            producer = producer,
            vintage = vintage,
            denomination = denomination,
            region = region,
            country = country,
            grapeVarieties = grapeVarieties,
            alcohol = alcohol,
            description = description,
            createdBy = userId
        )

        client.from("wines").insert(wine)

        return wineId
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

        client.storage
            .from("wine-labels")
            .upload(path, imageBytes)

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

    suspend fun addWineWithPhoto(
        groupId: String,
        name: String,
        producer: String?,
        vintage: Int?,
        denomination: String?,
        region: String?,
        country: String,
        grapeVarieties: List<String>?,
        alcohol: Double?,
        description: String?,
        imageBytes: ByteArray
    ): String {

        require(imageBytes.isNotEmpty()) {
            "Devi selezionare la fotografia dell'etichetta"
        }

        val wineId = insertWine(
            groupId = groupId,
            name = name,
            producer = producer,
            vintage = vintage,
            denomination = denomination,
            region = region,
            country = country,
            grapeVarieties = grapeVarieties,
            alcohol = alcohol,
            description = description
        )

        uploadLabelPhoto(
            groupId = groupId,
            wineId = wineId,
            imageBytes = imageBytes
        )

        return wineId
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
