
package com.lacave.app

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
import androidx.compose.ui.unit.dp

data class Wine(
    val name: String,
    val producer: String,
    val vintage: String
)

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

@Composable
fun LaCaveApp() {

    var selectedTab by remember { mutableIntStateOf(0) }

    val wines = remember {
        mutableStateListOf(
            Wine("Barolo DOCG", "Produttore esempio", "2020"),
            Wine("Brunello di Montalcino", "Produttore esempio", "2019")
        )
    }

    var showDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var producer by remember { mutableStateOf("") }
    var vintage by remember { mutableStateOf("") }

    Scaffold(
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
        },
        floatingActionButton = {
            if (selectedTab == 1 || selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showDialog = true }
                ) {
                    Text("+")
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
                text = "LA CAVE",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Personal Wine Collection",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(24.dp))

            when (selectedTab) {

                0 -> {
                    Text(
                        "La nostra cantina",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("${wines.size} vini catalogati")

                    Spacer(modifier = Modifier.height(20.dp))

                    Text("Ultimi vini inseriti")

                    wines.takeLast(3).forEach { wine ->
                        WineCard(wine)
                    }
                }

                1 -> {
                    Text(
                        "I miei vini",
                        style = MaterialTheme.typography.titleLarge
                    )

                    LazyColumn {
                        items(wines) { wine ->
                            WineCard(wine)
                        }
                    }
                }

                2 -> {
                    Text(
                        "Le mie degustazioni",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        "Qui troverai le tue valutazioni " +
                                "e i tuoi commenti personali."
                    )
                }

                3 -> {
                    Text(
                        "La nostra cantina",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Gestione dei membri")

                    Text(
                        "Gli inviti tramite email saranno " +
                                "attivati con Supabase."
                    )
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
            },
            title = {
                Text("Aggiungi un vino")
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome del vino") }
                    )

                    OutlinedTextField(
                        value = producer,
                        onValueChange = { producer = it },
                        label = { Text("Produttore") }
                    )

                    OutlinedTextField(
                        value = vintage,
                        onValueChange = { vintage = it },
                        label = { Text("Annata") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            wines.add(
                                Wine(
                                    name,
                                    producer,
                                    vintage
                                )
                            )

                            name = ""
                            producer = ""
                            vintage = ""
                            showDialog = false
                        }
                    }
                ) {
                    Text("Salva")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                    }
                ) {
                    Text("Annulla")
                }
            }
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
                wine.producer,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                "Annata: ${wine.vintage}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
