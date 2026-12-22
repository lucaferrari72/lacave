
package com.lacave.app

import io.github.jan.supabase.postgrest.from

object SupabaseTest {

    suspend fun testConnection(): String {
        return try {
            SupabaseClient.client
                .from("groups")
                .select()

            "Connessione a La Cave riuscita!"
        } catch (e: Exception) {
            "Errore di connessione: ${e.message}"
        }
    }
}
