# LiveCatcher

App Android che monitora una lista di creator e, quando rileva (tramite le notifiche di sistema di TikTok/Instagram) che uno di loro è andato in diretta, apre automaticamente l'app e avvia la registrazione dello schermo in HD, abbassando volume e luminosità per non disturbare.

## Come funziona (in breve)

1. **`LiveNotificationListenerService`** legge le notifiche di sistema in arrivo da TikTok e Instagram e cerca un match tra il testo della notifica e la tua lista creator.
2. Se trova un match, apre **`RecordTriggerActivity`** (invisibile), che:
   - riapre l'app giusta sulla diretta (tramite il `PendingIntent` della notifica stessa),
   - chiede il permesso di sistema per la registrazione schermo (dialog nativo Android, richiesto a ogni sessione).
3. **`ScreenRecordService`** (foreground service) avvia `MediaProjection` + `MediaRecorder`, salva il file `.mp4` in locale, abbassa volume/luminosità, e li ripristina a fine registrazione.
4. La sezione **Libreria** dell'app legge la cartella delle registrazioni e permette di riprodurle con un player integrato (Media3/ExoPlayer).

Nessuna parte del codice intercetta il flusso video o le API private delle piattaforme: tutto passa da API pubbliche Android (notifiche di sistema, screen capture con consenso utente).

## Permessi da attivare manualmente (una tantum)

Sono protezioni di sistema Android che nessuna app può abilitare da sola — vanno concessi dall'utente nella schermata **Impostazioni** dell'app stessa:

- **Accesso alle notifiche** (`Impostazioni > App > Accesso speciale > Accesso alle notifiche`)
- **Modifica impostazioni di sistema** (per la luminosità)
- **Registrazione schermo**: richiesta a ogni sessione tramite dialog di sistema, non disattivabile

## Come compilare l'APK

### Opzione A — Android Studio (consigliata)
1. Clona il repository.
2. Apri la cartella con Android Studio (Giraffe o più recente).
3. Lascia sincronizzare Gradle.
4. `Build > Build Bundle(s)/APK(s) > Build APK(s)`.
5. L'APK si trova in `app/build/outputs/apk/debug/`.

### Opzione B — GitHub Actions (automatico)
Il repository include `.github/workflows/build.yml`: ogni push sul branch `main` compila automaticamente l'APK di debug e lo carica come **artifact** scaricabile dalla tab "Actions" del repository, senza bisogno di Android Studio.

### Opzione C — linea di comando
```bash
./gradlew assembleDebug
# oppure, se il wrapper non è ancora inizializzato:
gradle assembleDebug
```

## Limiti tecnici da conoscere

- **`FLAG_SECURE`**: se in futuro TikTok/Instagram marcano la schermata della diretta come protetta, la registrazione risulterebbe nera. Al momento non lo fanno per le live standard.
- **Testo delle notifiche variabile**: le parole chiave di rilevamento (`LIVE_KEYWORDS` in `LiveNotificationListenerService.kt`) vanno aggiornate se le piattaforme cambiano la formulazione delle notifiche o la lingua del telefono cambia.
- **Ottimizzazione batteria**: su alcuni produttori (Xiaomi, Huawei, Samsung) il sistema può terminare il servizio in background per risparmio energetico. Va disattivata manualmente l'ottimizzazione batteria per l'app.
- **"Offline" non è mai reale**: il telefono deve essere connesso (wifi o dati) sia per ricevere la notifica di "è in diretta" sia per registrare, dato che la diretta stessa arriva via internet in tempo reale.
- **Notifica all'altro utente**: Android/le piattaforme possono segnalare al creator che qualcuno ha lo schermo in registrazione mentre guarda la sua diretta.

## Nota su termini di servizio e uso previsto

Questa app è pensata per **uso personale**: non perdere le dirette dei creator che segui, salvandole per rivederle offline in un secondo momento. Registrare le dirette altrui può comunque essere in contrasto con i Termini di Servizio di TikTok/Instagram e con il copyright dei contenuti del creator, indipendentemente dagli strumenti tecnici usati. Se hai intenzione di ridistribuire, pubblicare o condividere pubblicamente le registrazioni, valuta di chiedere prima il permesso al creator.

## Struttura del progetto

```
app/src/main/java/com/livecatcher/app/
├── LiveCatcherApp.kt              # Application class, canali notifiche
├── MainActivity.kt                # Navigazione principale (Compose)
├── data/
│   ├── Creator.kt                 # Modelli dati
│   └── AppRepository.kt           # Persistenza lista creator + libreria file
├── service/
│   ├── LiveNotificationListenerService.kt   # Rilevamento "è in diretta"
│   └── ScreenRecordService.kt               # Registrazione schermo
└── ui/
    ├── RecordTriggerActivity.kt   # Coordina apertura app + permesso registrazione
    ├── theme/                    # Colori, tipografia, tema Material 3
    └── screens/                  # Creators, Library, Player, Settings
```
