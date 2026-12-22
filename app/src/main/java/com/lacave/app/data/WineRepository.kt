
package com.lacave.app.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.eq
import io.github.jan.supabase.storage.storage
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import java.util.UUID

@Serializable
private data class WineLabelPhotoUpdate(
    @SerialName("label_photo")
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

        client.storage
            .from("wine-labels")
            .upload(
                path = path,
                data = imageBytes
            )

        try {
            client.from("wines").update(
                WineLabelPhotoUpdate(path)
            ) {
                filter {
                    eq("id", wineId)
                    eq("group_id", groupId)
                }
            }
        } catch (e: Exception) {
            throw Exception(
                "Immagine caricata, ma impossibile salvare il percorso del vino",
                e
            )
        }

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
