
package com.lacave.app

import android.net.Uri

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.lacave.app.data.AuthRepository
import com.lacave.app.data.Wine
import com.lacave.app.data.WineRepository
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                LaCaveApp()
            }
        }
    }
}


private fun readLabelImage(
    context: android.content.Context,
    uri: Uri
): ByteArray {

    val bitmap = context.contentResolver
        .openInputStream(uri)
        ?.use { BitmapFactory.decodeStream(it) }
        ?: error("Impossibile aprire la fotografia")

    val maxDimension = 2000
    val scale = minOf(
        1f,
        maxDimension.toFloat() /
            maxOf(bitmap.width, bitmap.height)
    )

    val resized = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt(),
            (bitmap.height * scale).toInt(),
            true
        )
    } else {
        bitmap
    }

    var quality = 85
    var bytes: ByteArray

    do {
        val output = ByteArrayOutputStream()

        resized.compress(
            Bitmap.CompressFormat.JPEG,
            quality,
            output
        )

        bytes = output.toByteArray()
        quality -= 10

    } while (bytes.size > 5 * 1024 * 1024 && quality >= 45)

    if (resized !== bitmap) resized.recycle()
    bitmap.recycle()

    require(bytes.size <= 5 * 1024 * 1024) {
        "Impossibile ridurre la fotografia sotto 5 MB"
    }

    return bytes
}




@Composable
fun LaCaveApp() {

    val authRepository = remember { AuthRepository() }
    val wineRepository = remember { WineRepository() }
    val scope = rememberCoroutineScope()

    var isLoggedIn by remember {
        mutableStateOf(authRepository.isLoggedIn())
    }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var wines by remember {
        mutableStateOf<List<Wine>>(emptyList())
    }

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            loading = true
            errorMessage = null

            try {
                wines = wineRepository.getWines()
            } catch (e: Exception) {
                errorMessage = e.message ?: "Errore nel caricamento dei vini"
            } finally {
                loading = false
            }
        } else {
            wines = emptyList()
        }
    }

    if (!isLoggedIn) {
        LoginScreen(
            email = email,
            password = password,
            loading = loading,
            errorMessage = errorMessage,
            onEmailChange = { email = it },
            onPasswordChange = { password = it },
            onLogin = {
                scope.launch {
                    loading = true
                    errorMessage = null

                    try {
                        authRepository.login(email, password)
                        isLoggedIn = true
                    } catch (e: Exception) {
                        errorMessage = e.message ?: "Accesso non riuscito"
                    } finally {
                        loading = false
                    }
                }
            }
        )
    } else {
        var showAddWineDialog by remember {
            mutableStateOf(false)
        }
        
        Scaffold(
                floatingActionButton = {
                if (selectedTab == 0 || selectedTab == 1) {
                    FloatingActionButton(
                        onClick = {
                            showAddWineDialog = true
                        }
                    ) {
                        Text("+")
                    }
                }
            },
            bottomBar = {
                NavigationBar {
                    val tabs = listOf(
                        "Home",
                        "I miei vini",
                        "Degustazioni",
                        "Gruppo"
                    )

                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Text(
                                    listOf("⌂", "🍷", "★", "♧")[index]
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp)
            ) {

                Text(
                    "LA CAVE",
                    style = MaterialTheme.typography.headlineMedium
                )

                Text(
                    "Personal Wine Collection",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(Modifier.height(24.dp))

                when (selectedTab) {

                    0 -> {
                        Text(
                            "La nostra cantina",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Spacer(Modifier.height(12.dp))

                        Text("${wines.size} vini catalogati")

                        Spacer(Modifier.height(20.dp))

                        if (loading) {
                            CircularProgressIndicator()
                        } else {
                            wines.takeLast(3).forEach { wine ->
                                WineCard(wine)
                            }
                        }
                    }

                    1 -> {
                        Text(
                            "I nostri vini",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Spacer(Modifier.height(12.dp))

                        if (loading) {
                            CircularProgressIndicator()
                        } else if (wines.isEmpty()) {
                            Text("La cantina non contiene ancora vini.")
                        } else {
                            LazyColumn {
                                items(
                                    items = wines,
                                    key = { it.id }
                                ) { wine ->
                                    WineCard(wine)
                                }
                            }
                        }
                    }

                    2 -> {
                        Text(
                            "Degustazioni",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "Qui troverai le degustazioni " +
                                "e le valutazioni dei vini."
                        )
                    }

                    3 -> {
                        Text(
                            "La nostra cantina",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Spacer(Modifier.height(12.dp))

                        Text("Gestione dei membri")

                        Spacer(Modifier.height(20.dp))

                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        authRepository.logout()
                                        isLoggedIn = false
                                    } catch (e: Exception) {
                                        errorMessage =
                                            e.message ?: "Errore durante l'uscita"
                                    }
                                }
                            }
                        ) {
                            Text("Esci dall'account")
                        }
                    }
                }

                errorMessage?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    email: String,
    password: String,
    loading: Boolean,
    errorMessage: String?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            "LA CAVE",
            style = MaterialTheme.typography.displaySmall
        )

        Spacer(Modifier.height(8.dp))

        Text("La tua cantina, condivisa.")

        Spacer(Modifier.height(40.dp))

        Text(
            "Accedi alla tua cantina",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        errorMessage?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onLogin,
            enabled = !loading &&
                email.isNotBlank() &&
                password.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("ACCEDI")
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "Accesso riservato agli utenti invitati.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun WineCard(wine: Wine) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                wine.name,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                wine.producer ?: "Produttore non indicato",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                "Annata: ${wine.vintage ?: "N.D."}",
                style = MaterialTheme.typography.bodySmall
            )

            wine.region?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
