
package com.lacave.app.data

import io.github.jan.supabase.postgrest.from
import kotlin.time.Duration.Companion.minutes

class WineRepository {

    private val client = SupabaseManager.client

    suspend fun getWines(): List<WineWithImage> {

        val wines = client
            .from("wines")
            .select()
            .decodeList<Wine>()

        return wines.map { wine ->

            val imageUrl = wine.labelPhoto?.let { path ->

                if (path.startsWith("http")) {
                    path
                } else {
                    client.storage
                        .from("wine-labels")
                        .createSignedUrl(
                            path = path,
                            expiresIn = 60.minutes
                        )
                }
            }

            WineWithImage(
                wine = wine,
                imageUrl = imageUrl
            )
        }
    }

    suspend fun searchWines(query: String): List<WineWithImage> {

        val allWines = getWines()

        if (query.isBlank()) return allWines

        return allWines.filter { item ->

            val wine = item.wine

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
