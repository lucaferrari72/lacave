package com.lacave.app

import android.graphics.BitmapFactory

import android.net.Uri
import androidx.core.content.FileProvider
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.text.Normalizer

import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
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


import android.content.Context
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

    val authRepository = remember { AuthRepository() }
    val wineRepository = remember { WineRepository() }
    val scope = rememberCoroutineScope()

    val groupId = "dd62a277-8e16-46dc-b797-90d99ced72df"

    var isLoggedIn by remember {
        mutableStateOf(authRepository.isLoggedIn())
    }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var wines by remember {
        mutableStateOf<List<Wine>>(emptyList())
    }

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var showAddWineDialog by remember {
        mutableStateOf(false)
    }

    var selectedWine by remember {
        mutableStateOf<Wine?>(null)
    }
    
    var wineImageUrls by remember {
        mutableStateOf<Map<String, String>>(emptyMap())
    }

    var labelPhotoUri by remember {
        mutableStateOf<Uri?>(null)
    }
    
    var labelSearchResults by remember {
        mutableStateOf<List<com.lacave.app.data.SimilarWine>?>(null)
    }
    
    var labelSearchText by remember {
        mutableStateOf("")
    }
    
    var scanningLabel by remember {
        mutableStateOf(false)
    }

    val context = LocalContext.current
    
    
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
    
        val photoUri = labelPhotoUri
    
        if (success && photoUri != null) {
    
            scanningLabel = true
            errorMessage = null
    
            scope.launch {
                try {
                    // Legge la fotografia
                    val bitmap = withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openInputStream(photoUri)
                            ?.use {
                                BitmapFactory.decodeStream(it)
                            }
                            ?: error("Impossibile leggere la fotografia")
                    } ?: error("Impossibile decodificare la fotografia")
    
                    try {
                        // Genera embedding MobileCLIP2
                        val embedding =
                            com.lacave.app.data.MobileClipModel
                                .generateEmbedding(context, bitmap)
    
                        // Ricerca visiva su Supabase
                        val results = wineRepository.searchSimilarWines(
                            embedding = embedding,
                            limit = 10,
                            minSimilarity = 0.0
                        )
    
                        // Aggiorna i vini visualizzati
                        // labelSearchResults = results.map { it.wine }
                        labelSearchResults = results
    
                        labelSearchText = ""
    
                        if (results.isEmpty()) {
                            errorMessage = "Nessun vino simile trovato."
                        }
    
                    } finally {
                        bitmap.recycle()
                    }
    
                } catch (e: Exception) {
    
                    errorMessage =
                        e.message ?: "Errore durante la ricerca visiva"
    
                    android.util.Log.e(
                        "MOBILECLIP_SEARCH",
                        "Errore ricerca",
                        e
                    )
    
                } finally {
                    scanningLabel = false
                }
            }
    
        } else {
            scanningLabel = false
        }
    }

    

    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            loading = true
            errorMessage = null

            try {
                wines = wineRepository.getWines()

                wineImageUrls = wines.mapNotNull { wine ->
                        wine.labelPhoto?.let { path ->
                        try {
                            wine.id to wineRepository.getLabelPhotoUrl(path)
                        } catch (e: Exception) {
                            null
                        }
                    }
                }.toMap()
                
            } catch (e: Exception) {
                errorMessage =
                    e.message ?: "Errore nel caricamento dei vini"
            } finally {
                loading = false
            }
        } else {
            wines = emptyList()
            wineImageUrls = emptyMap()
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
                        errorMessage =
                            e.message ?: "Accesso non riuscito"
                    } finally {
                        loading = false
                    }
                }
            }
        )

    } else {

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
                            onClick = {
                                selectedTab = index
                            },
                            icon = {
                                Text(
                                    listOf("⌂", "🍷", "★", "♧")[index]
                                )
                            },
                            label = {
                                Text(label)
                            }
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

                Text("Personal Wine Collection")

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
                                WineCard(
                                    wine = wine,
                                    imageUrl = wineImageUrls[wine.id],
                                    onImageClick = {
                                        selectedWine = wine
                                    }
                                )
                            }
                        }
                    }
                   
                    1 -> {
                    
                        Text(
                            "I nostri vini",
                            style = MaterialTheme.typography.titleLarge
                        )
                    
                        Spacer(Modifier.height(12.dp))
                    
                        Button(
                            onClick = {
                                try {
                                    val photoFile = File.createTempFile(
                                        "wine_label_",
                                        ".jpg",
                                        context.cacheDir
                                    )
                    
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        photoFile
                                    )
                    
                                    labelPhotoUri = uri
                                    cameraLauncher.launch(uri)
                    
                                } catch (e: Exception) {
                                    errorMessage =
                                        e.message ?: "Impossibile aprire la fotocamera"
                                }
                            },
                            enabled = !scanningLabel,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            
                            Text("📷", style = MaterialTheme.typography.titleLarge)
                            
                            Spacer(Modifier.width(8.dp))
                    
                            Text("CERCA CON ETICHETTA")
                        }
                    
                        if (scanningLabel) {
                            Spacer(Modifier.height(12.dp))
                            CircularProgressIndicator()
                            Text("Riconoscimento etichetta in corso...")
                        }
                    
                        if (labelSearchResults != null) {
                            Spacer(Modifier.height(8.dp))
                    
                            Text("Testo riconosciuto: $labelSearchText")
                    
                            TextButton(
                                onClick = {
                                    labelSearchResults = null
                                    labelSearchText = ""
                                    errorMessage = null
                                }
                            ) {
                                Text("Mostra tutti i vini")
                            }
                        }
                    
                        Spacer(Modifier.height(12.dp))
                    
                        
                        if (loading) {
                            CircularProgressIndicator()
                        } else if (labelSearchResults != null) {
                        
                            val results = labelSearchResults!!
                        
                            if (results.isEmpty()) {
                                Text("Nessun vino simile trovato.")
                            } else {
                                LazyColumn {
                                    items(
                                        items = results,
                                        key = { it.wine.id }
                                    ) { result ->
                        
                                        Column {
                                            Text(
                                                text = "Similarità: ${
                                                    "%.1f".format(
                                                        java.util.Locale.ITALY,
                                                        result.similarity * 100
                                                    )
                                                }%",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(
                                                    start = 8.dp,
                                                    top = 8.dp
                                                )
                                            )
                        
                                            WineCard(
                                                wine = result.wine,
                                                imageUrl = wineImageUrls[result.wine.id],
                                                onImageClick = {
                                                    selectedWine = result.wine
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        
                        } else if (wines.isEmpty()) {
                            Text("Nessun vino trovato.")
                        } else {
                            LazyColumn {
                                items(
                                    items = wines,
                                    key = { it.id }
                                ) { wine ->
                                    WineCard(
                                        wine = wine,
                                        imageUrl = wineImageUrls[wine.id],
                                        onImageClick = {
                                            selectedWine = wine
                                        }
                                    )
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


        if (showAddWineDialog) {
            AddWineDialog(
                onDismiss = {
                    showAddWineDialog = false
                },
                
                onSave = { name, producer, vintage,
                           denomination, region, description, imageBytes ->
                
                    try {
                        loading = true
                        errorMessage = null
                
                        // 1. Inserimento del vino nel database
                        val wineId = wineRepository.insertWine(
                            groupId = groupId,
                            name = name,
                            producer = producer,
                            vintage = vintage,
                            denomination = denomination,
                            region = region,
                            description = description
                        )
                
                        // 2. Se esiste una fotografia, la carichiamo
                        //    e generiamo il relativo embedding.
                        if (imageBytes.isNotEmpty()) {
                
                            // Upload fotografia su Supabase Storage
                            wineRepository.uploadLabelPhoto(
                                groupId = groupId,
                                wineId = wineId,
                                imageBytes = imageBytes
                            )
                
                            // Conversione fotografia in Bitmap
                            val bitmap = withContext(Dispatchers.IO) {
                                BitmapFactory.decodeByteArray(
                                    imageBytes,
                                    0,
                                    imageBytes.size
                                ) ?: error("Impossibile decodificare la fotografia")
                            }
                
                            try {
                                // Generazione embedding MobileCLIP2
                                val embedding =
                                    com.lacave.app.data.MobileClipModel
                                        .generateEmbedding(context, bitmap)
                
                                android.util.Log.d(
                                    "MOBILECLIP",
                                    "Embedding generato: ${embedding.size} valori"
                                )
                
                                // Salvataggio embedding su Supabase
                                wineRepository.saveWineEmbedding(
                                    wineId = wineId,
                                    embedding = embedding
                                )
                
                                android.util.Log.d(
                                    "MOBILECLIP",
                                    "Embedding salvato per vino $wineId"
                                )
                
                            } finally {
                                bitmap.recycle()
                            }
                        }
                
                        // 3. Aggiornamento elenco vini
                        wines = wineRepository.getWines()
                
                        // 4. Aggiornamento URL fotografie
                        wineImageUrls = wines.mapNotNull { wine ->
                            wine.labelPhoto?.let { path ->
                                try {
                                    wine.id to wineRepository.getLabelPhotoUrl(path)
                                } catch (e: Exception) {
                                    null
                                }
                            }
                        }.toMap()
                
                        showAddWineDialog = false
                
                    } catch (e: Exception) {
                
                        errorMessage =
                            e.message ?: "Errore durante il salvataggio"
                
                        android.util.Log.e(
                            "LACAVE_SAVE",
                            "Errore salvataggio vino",
                            e
                        )
                
                        throw e
                
                    } finally {
                        loading = false
                    }
                }

            )
        }

        selectedWine?.let { wine ->
            WineDetailDialog(
                wine = wine,
                imageUrl = wineImageUrls[wine.id],
                onDismiss = {
                    selectedWine = null
                }
            )
        }
    }
}


@Composable
fun WineDetailDialog(
    wine: Wine,
    imageUrl: String?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text(wine.name)
        },

        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Etichetta ${wine.name}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🍷", style = MaterialTheme.typography.displayLarge)
                    }
                }

                Text(
                    wine.producer ?: "Produttore non indicato",
                    style = MaterialTheme.typography.titleMedium
                )

                Text("Annata: ${wine.vintage ?: "N.D."}")
                Text("Denominazione: ${wine.denomination ?: "N.D."}")
                Text("Regione: ${wine.region ?: "N.D."}")
                Text("Paese: ${wine.country ?: "N.D."}")

                Text(
                    "Vitigni: ${wine.grapeVarieties?.joinToString(", ") ?: "N.D."}"
                )

                Text("Alcol: ${wine.alcohol?.let { "$it%" } ?: "N.D."}")

                Divider()

                Text(
                    "Descrizione",
                    style = MaterialTheme.typography.titleSmall
                )

                Text(wine.description ?: "Nessuna descrizione disponibile")
            }
        },

        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("CHIUDI")
            }
        }
    )
}


@Composable
fun AddWineDialog(
    onDismiss: () -> Unit,
    onSave: suspend (
        String,
        String?,
        Int?,
        String?,
        String?,
        String?,
        ByteArray
    ) -> Unit
) {

    var name by remember { mutableStateOf("") }
    var producer by remember { mutableStateOf("") }
    var vintage by remember { mutableStateOf("") }
    var denomination by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    var photoUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var loading by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        photoUri = uri
    }

    AlertDialog(

        onDismissRequest = {
            if (!loading) onDismiss()
        },

        title = {
            Text("Aggiungi un vino")
        },

        text = {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
            ) {

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    item {
                        Button(
                            onClick = {
                                photoPicker.launch("image/*")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !loading
                        ) {
                            Text(
                                if (photoUri == null)
                                    "Seleziona foto etichetta"
                                else
                                    "Fotografia selezionata ✓"
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nome del vino *") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !loading
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = producer,
                            onValueChange = { producer = it },
                            label = { Text("Produttore") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !loading
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = vintage,
                            onValueChange = { vintage = it },
                            label = { Text("Annata") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !loading
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = denomination,
                            onValueChange = { denomination = it },
                            label = { Text("Denominazione") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !loading
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = region,
                            onValueChange = { region = it },
                            label = { Text("Regione") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !loading
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Descrizione") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !loading
                        )
                    }

                    item {
                        errorMessage?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        
confirmButton = {
    Button(
        enabled = !loading,
        onClick = {
            android.util.Log.d(
                "LACAVE_DEBUG",
                "1 - CLICK RICEVUTO"
            )

            android.widget.Toast.makeText(
                context,
                "Click ricevuto!",
                android.widget.Toast.LENGTH_SHORT
            ).show()

            scope.launch {
                try {
                    loading = true

                    android.util.Log.d(
                        "LACAVE_DEBUG",
                        "2 - INIZIO SALVATAGGIO"
                    )
                    /*
                    // per rendere la foto obbligatoria
                    val imageBytes = withContext(Dispatchers.IO) {
                        context.contentResolver
                            .openInputStream(photoUri!!)
                            ?.use { it.readBytes() }
                            ?: error("Impossibile leggere la foto")
                    }
                    */
                    val imageBytes = if (photoUri != null) {
                        withContext(Dispatchers.IO) {
                            context.contentResolver
                                .openInputStream(photoUri!!)
                                ?.use { it.readBytes() }
                                ?: ByteArray(0)
                        }
                    } else {
                        ByteArray(0)
                    }

                    android.util.Log.d(
                        "LACAVE_DEBUG",
                        "3 - FOTO LETTA: ${imageBytes.size} bytes"
                    )

                    onSave(
                        name.trim(),
                        producer.trim().ifBlank { null },
                        vintage.toIntOrNull(),
                        denomination.trim().ifBlank { null },
                        region.trim().ifBlank { null },
                        description.trim().ifBlank { null },
                        imageBytes
                    )

                    android.util.Log.d(
                        "LACAVE_DEBUG",
                        "4 - SALVATAGGIO COMPLETATO"
                    )

                    onDismiss()

                } catch (e: Exception) {
                    android.util.Log.e(
                        "LACAVE_DEBUG",
                        "ERRORE SALVATAGGIO",
                        e
                    )

                    errorMessage = e.message ?: "Errore sconosciuto"

                    android.widget.Toast.makeText(
                        context,
                        "Errore: ${e.message}",
                        android.widget.Toast.LENGTH_LONG
                    ).show()

                } finally {
                    loading = false
                }
            }
        }
    ) {
        Text(if (loading) "SALVATAGGIO..." else "SALVA")
    }
},

        
/*        
        confirmButton = {
            TextButton(
                enabled = !loading,
                onClick = {
                    if (name.isBlank()) {
                        errorMessage = "Inserisci il nome del vino"
                        return@TextButton
                    }
        
                    if (photoUri == null) {
                        errorMessage = "Seleziona la foto dell'etichetta"
                        return@TextButton
                    }
        
                    val year = if (vintage.isBlank()) {
                        null
                    } else {
                        vintage.toIntOrNull()
                    }
        
                    if (vintage.isNotBlank() && year == null) {
                        errorMessage = "Annata non valida"
                        return@TextButton
                    }
        
                    scope.launch {
                        loading = true
                        errorMessage = null
        
                        try {
                            // Legge la fotografia
                            val imageBytes = withContext(Dispatchers.IO) {
                                context.contentResolver
                                    .openInputStream(photoUri!!)
                                    ?.use { it.readBytes() }
                                    ?: error("Impossibile leggere la fotografia")
                            }
        
                            // Salva il vino e carica la fotografia
                            onSave(
                                name.trim(),
                                producer.trim().ifBlank { null },
                                year,
                                denomination.trim().ifBlank { null },
                                region.trim().ifBlank { null },
                                description.trim().ifBlank { null },
                                imageBytes
                            )
        
                            // Chiude il dialogo dopo il salvataggio
                            onDismiss()
        
                        } catch (e: Exception) {
                            errorMessage =
                                e.message ?: "Errore durante il salvataggio"
                        } finally {
                            loading = false
                        }
                    }
                }
            ) {
                Text("SALVA")
            }
        },*/
        dismissButton = {

            TextButton(
                onClick = onDismiss,
                enabled = !loading
            ) {
                Text("ANNULLA")
            }
        }
    )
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
fun WineCard(
    wine: Wine,
    imageUrl: String?,
    onImageClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(110.dp)
                    .height(145.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onImageClick() },
                contentAlignment = Alignment.Center
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "Etichetta ${wine.name}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("🍷", style = MaterialTheme.typography.displayMedium)
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    wine.name,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(wine.producer ?: "Produttore non indicato")
                Text("Annata: ${wine.vintage ?: "N.D."}")

                wine.region?.let { Text(it) }

                Spacer(Modifier.height(8.dp))

                Text(
                    wine.description ?: "Nessuna descrizione disponibile",
                    maxLines = 4,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}


fun searchWinesByLabel(
    wines: List<Wine>,
    recognizedText: String
): List<Wine> {

    val normalizedText = Normalizer.normalize(
        recognizedText.uppercase(),
        Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")

    val ignoredWords = setOf(
        "DOC", "DOCG", "IGT", "VINO",
        "ROSSO", "BIANCO", "ITALIA",
        "CL", "VOL"
    )

    val tokens = Regex("[A-Z0-9]{3,}")
        .findAll(normalizedText)
        .map { it.value }
        .filter { it !in ignoredWords }
        .distinct()
        .toList()

    if (tokens.isEmpty()) return emptyList()

    return wines.mapNotNull { wine ->

        fun normalize(value: String?): String {
            if (value == null) return ""

            return Normalizer.normalize(
                value.uppercase(),
                Normalizer.Form.NFD
            ).replace(Regex("\\p{Mn}+"), "")
        }

        val fields = listOf(
            normalize(wine.name) to 3,
            normalize(wine.producer) to 3,
            normalize(wine.denomination) to 3,
            normalize(wine.vintage?.toString()) to 2,
            normalize(wine.region) to 1,
            normalize(wine.country) to 1,
            normalize(wine.grapeVarieties?.joinToString(" ")) to 1
        )

        val score = tokens.sumOf { token ->
            fields
                .filter { (value, _) -> value.contains(token) }
                .maxOfOrNull { (_, weight) -> weight }
                ?: 0
        }

        if (score > 0) wine to score else null

    }.sortedByDescending { it.second }
        .map { it.first }
}




