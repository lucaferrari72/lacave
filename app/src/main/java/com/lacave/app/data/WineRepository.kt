
package com.lacave.app.data

import io.github.jan.supabase.postgrest.from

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
            ).any { value ->
                value.contains(query, ignoreCase = true)
            }
        }
    }
}
