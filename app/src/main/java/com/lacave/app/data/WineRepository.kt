
package com.lacave.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.minutes
import java.util.UUID

@Serializable
data class WineEmbeddingMatch(
    @SerialName("wine_id")
    val wineId: String,
    val similarity: Double
)

data class SimilarWine(
    val wine: Wine,
    val similarity: Double
)

class WineRepository {

    private val client = SupabaseManager.client

    suspend fun getWines(): List<Wine> {
        return client
            .from("wines")
            .select()
            .decodeList<Wine>()
    }

    suspend fun searchSimilarWines(
        embedding: FloatArray,
        limit: Int = 10,
        minSimilarity: Double = 0.0
    ): List<SimilarWine> {
    
        require(embedding.size == 512) {
            "Embedding non valido: attesi 512 valori"
        }
    
        require(embedding.all { it.isFinite() }) {
            "Embedding contiene valori non validi"
        }
    
        val vector = embedding.joinToString(
            prefix = "[",
            postfix = "]"
        )
    
        // Ricerca vettoriale globale su Supabase
        val matches = client.postgrest.rpc(
            function = "search_similar_wines",
            parameters = buildJsonObject {
                put("p_embedding", vector)
                put("p_match_count", limit)
                put("p_min_similarity", minSimilarity)
            }
        ).decodeList<WineEmbeddingMatch>()
    
        if (matches.isEmpty()) return emptyList()
    
        // Recupera i vini corrispondenti
        val wines = client
            .from("wines")
            .select()
            .decodeList<Wine>()
            .associateBy { it.id }
    
        // Mantiene l'ordine di similarità
        return matches.mapNotNull { match ->
            wines[match.wineId]?.let { wine ->
                SimilarWine(
                    wine = wine,
                    similarity = match.similarity
                )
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
        description: String?
    ): String {

        val userId = client.auth.currentUserOrNull()?.id
            ?: error("Utente non autenticato. Effettua nuovamente l'accesso.")

        val wineId = UUID.randomUUID().toString()

        val wine = buildJsonObject {
            put("id", wineId)
            put("group_id", groupId)
            put("created_by", userId)
            put("name", name)

            if (producer != null) put("producer", producer)
            if (vintage != null) put("vintage", vintage)
            if (denomination != null) put("denomination", denomination)
            if (region != null) put("region", region)
            if (description != null) put("description", description)
        }

        client
            .from("wines")
            .insert(wine)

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

    suspend fun getLabelPhotoUrl(path: String): String {
        return client.storage
            .from("wine-labels")
            .createSignedUrl(
                path = path,
                expiresIn = 60.minutes
            )
    }

    
suspend fun saveWineEmbedding(
        wineId: String,
        embedding: FloatArray
    ) {
        require(embedding.size == 512) {
            "Embedding non valido: attesi 512 valori, ricevuti ${embedding.size}"
        }
    
        require(embedding.all { it.isFinite() }) {
            "Embedding contiene valori non validi"
        }
    
        val vector = embedding.joinToString(
            prefix = "[",
            postfix = "]"
        )
    
        val data = buildJsonObject {
            put("wine_id", wineId)
            put("embedding", vector)
        }
    
        client
            .from("wine_label_embeddings")
            .insert(data)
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
}
