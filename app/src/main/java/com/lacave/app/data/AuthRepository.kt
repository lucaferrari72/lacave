
package com.lacave.app.data

import io.github.jan.supabase.auth.providers.builtin.Email

class AuthRepository {

    private val client = SupabaseManager.client

    suspend fun login(
        email: String,
        password: String
    ) {
        require(email.isNotBlank()) {
            "Inserisci l'indirizzo email"
        }

        require(password.isNotBlank()) {
            "Inserisci la password"
        }

        client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun logout() {
        client.auth.signOut()
    }

    fun isLoggedIn(): Boolean {
        return client.auth.currentSessionOrNull() != null
    }

    fun currentUserId(): String? {
        return client.auth.currentUserOrNull()?.id
    }
}
