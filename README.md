# 🍷 La Cave

**La tua cantina personale, sempre a portata di mano.**

La Cave è un'applicazione Android pensata per gestire e organizzare la propria collezione di vini. Offre un'interfaccia semplice e intuitiva per catalogare le bottiglie, consultare la propria cantina e condividere la passione per il vino.

Il progetto è sviluppato con Kotlin e Jetpack Compose, utilizzando Material 3 per l'interfaccia grafica e Supabase come tecnologia prevista per i servizi backend.

## ✨ Funzionalità

### Dashboard
- Panoramica della propria cantina.
- Numero totale di vini catalogati.
- Visualizzazione degli ultimi vini inseriti.
- Accesso rapido alle principali sezioni.

### I miei vini
- Visualizzazione del catalogo personale.
- Inserimento di nuovi vini.
- Registrazione delle informazioni principali:
  - Nome del vino.
  - Produttore.
  - Annata.

### Degustazioni
Sezione dedicata alla raccolta delle esperienze di degustazione, con l'obiettivo di conservare valutazioni e commenti personali sui vini assaggiati.

### Gruppo
Sezione dedicata alla gestione dei membri della cantina condivisa.

È prevista l'integrazione con Supabase per consentire l'invito di altri utenti tramite email.

## 🛠️ Tecnologie

| Tecnologia | Utilizzo |
|---|---|
| Kotlin | Linguaggio di programmazione |
| Jetpack Compose | UI dichiarativa |
| Material 3 | Componenti grafici |
| AndroidX | Librerie Android |
| Supabase Auth | Autenticazione prevista |
| Supabase PostgREST | Accesso ai dati previsto |
| Ktor | Client HTTP |
| Gradle | Build system |

## 📋 Requisiti

- Android Studio.
- Android SDK 37.
- Kotlin 2.2.21.
- Android Gradle Plugin 9.5.3.
- Dispositivo Android o emulatore con Android 8.0 (API 26) o superiore.

## 🚀 Installazione

### 1. Clonare il repository

```bash
git clone https://github.com/lucaferrari72/lacave.git
```
### 2. Aprire il progetto
Aprire la cartella lacave con Android Studio e attendere il completamento della sincronizzazione Gradle.

### 3. Configurazione Supabase
Creare o modificare il file local.properties nella directory principale del progetto:


```properties
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_PUBLISHABLE_KEY=your-publishable-key
```
Sostituire i valori di esempio con quelli del proprio progetto Supabase.

Non inserire mai credenziali private o service role keys nel codice sorgente o nel repository.

### 4. Compilazione
Da terminale, nella directory principale:
```bash
./gradlew assembleDebug
```

Su Windows:


```bash
gradlew.bat assembleDebug
```

## 📁 Struttura del progetto

```text
lacave/
│
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/lacave/app/
│   │       │     └── MainActivity.kt
│   │       ├── res/
│   │       └── AndroidManifest.xml
│   │
│   └── build.gradle.kts
│
├── gradle/
│   └── libs.versions.toml
│
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

## 🔐 Backend
L'architettura del progetto include le dipendenze necessarie per integrare Supabase:

Supabase Auth: autenticazione e gestione degli utenti.

Supabase PostgREST: accesso ai dati attraverso API REST.

Ktor: comunicazione HTTP con i servizi backend.

L'integrazione effettiva dei servizi backend è ancora in fase di sviluppo.
