# SongRoute 🎧

App Android separata (non Harmony Hub), ispirata al reel “What if we mix
Apple Maps and Apple Music?”, ma con **Spotify** al posto di Apple Music.

Invece di “casa è a 12 minuti”, dice **“casa è a quattro canzoni”**:
ogni canzone è un tratto colorato della strada sulla mappa.

## Cosa fa (v1.1.1)

- Cerca una destinazione (OpenStreetMap/Nominatim) e calcola il percorso
  in auto (OSRM), diviso in tratti colorati uno per canzone, in base alla
  durata vera dei brani.
- Titolo “<destinazione> è a N canzoni”, con km e minuti stimati.
- Prossima svolta “a tempo di musica”: es. “Gira a destra, circa al
  ritornello di …” (il ritornello è una stima sulla posizione nel brano:
  Spotify non fornisce il punto esatto).
- **Salta canzone**: la strada cambia colore.
- **Strada lunga +1 canzone**: sceglie un percorso alternativo più lungo
  o cerca una deviazione.
- **Simula il viaggio** (20×): per provarla dal divano.
- **Casa**: salva la destinazione casa e parti con un tocco.
- **Arrivo**: “Resta in macchina finché finisce la canzone”, con i
  secondi che mancano.
- **Le mie strade**: ogni strada ricorda la canzone che suonava lì
  (punti salvati solo sul telefono, max 2000).
- **Modalità prova** senza Spotify: canzoni di esempio, tutto il resto
  funziona già.


- Stile Apple Maps/Apple Music del reel: ricerca a pillola, tendina
  bianca che si tira su (trascina il titolo), banner svolta in alto.
- Barra musica in una riga: copertina quadrata con bordi stondati,
  titolo e artista sotto, indietro / play-pausa / avanti centrati,
  barra di avanzamento.
- Impostazioni: tema **Chiaro / Scuro / Canzone** (personalizzato dal
  colore dominante della copertina Spotify) e mappa **Chiaro / Scuro /
  3D chiaro / 3D scuro** con palazzi 3D veri (MapLibre + OpenFreeMap,
  inclinazione e rotazione con le dita).
- **Voce guida** attivabile/disattivabile: abbassa la musica (ducking
  Android) e dice svolte e canzoni; microfono nella ricerca per
  dettare la destinazione.


- v0.3.0 SongRoute: niente emoji, icone SVG ovunque; stile Google Maps
  (ricerca con preferiti salvabili con nome/icona/luogo breve e recenti,
  pannello indicazioni con mezzi Auto / Treno-Pullman / A piedi / Bici e
  data-ora di partenza e arrivo); indicazioni con linea continua e
  punti di svolta in auto, fermate treno/pullman con tre puntini se
  sono piu' di 20, tratti a piedi tratteggiati dello stesso colore
  (dati Transitous, calcolati anche i collegamenti a piedi); scheda
  info del luogo (Wikipedia se esiste); Now Playing stile Harmony Hub
  toccando copertina/nome, con testi sincronizzati LRCLIB; impostazioni
  in tasto separato (tema, mappa, voce, collegamento Spotify,
  preferiti); tendina che si tira su tutta e poi scorre; tasto
  orientamento (segue la direzione / Nord / Est / Sud / Ovest in alto)
  al posto del vecchio tasto vicino alla ricerca; diagnosi audio
  Spotify con dispositivi e "Fai suonare su questo telefono".
  Il redirect Spotify resta aquattrocanzoni://callback, gia' registrato.


- v0.4.0 correzioni bug segnalati da Gabriele: via il tasto Simula,
  Avvia la navigazione lungo tutto; all'avvio pannelli/search/tendina
  spariscono e resta mappa con indicazioni, banner svolta, scheda
  arrivo e tasto Esci; zoom meno ingrandito. Spotify App Remote
  diretto sul telefono (SDK ufficiale + Gson nel dex): play/pausa/
  salta e stato preciso senza aprire Spotify; coda riempita fino a
  coprire il viaggio; stessa canzone = strada ferma, niente
  risincronizzazioni a caso; durata piena separata dal tempo rimasto.


- v0.5.0: correzioni dai video di Gabriele (tema Canzone appena tinto,
  accento sempre blu, pannello indicazioni compatto, tendina chiusa
  alla scelta destinazione, titolo canzoni sempre aggiornato, arrivato
  solo in navigazione vera) e notifiche live Android: notifica ongoing
  con indicazioni, progresso e controlli, sessione multimediale per
  Now Bar Samsung e controlli Android, promossa su Android 16;
  interruttore e permesso nelle impostazioni.


- v0.6.0: due Now Bar separate (musica con sessione multimediale e
  navigazione promossa); tocco sul banner/scheda navigazione apre la
  tendina con indicazioni complete (fermate, tratti a piedi, tempi);
  cambio canzone e aggiunte in coda da Spotify o dall'app aggiornano
  strada e conteggio in tempo reale; nelle impostazioni Spotify si
  sceglie la playlist del viaggio (la coda viene sempre prima).


- v0.7.0: rimesso lo stile Apple del video su richiesta di Gabriele
  (Apple Maps/Apple Music: ricerca e pannelli vetro sfocato, tendina
  bianca stondati, titoli grandi, segmented iOS, barra musica
  traslucida col play colore canzone), mantenendo tutte le funzioni
  Google Maps e le notifiche.


- v0.8.0: icona vecchia rimessa (percorso colorato su fondo scuro),
  barra musica con angoli stondati solo in alto; tendina indicazioni
  in navigazione si chiude trascinandola giu' e fa riapparire la
  pillola con Esci; all'avvio navigazione la canzone parte sul serio
  con le successive messe in coda vera su Spotify, e lo skip forza la
  successiva se Spotify non la mette.


- v0.9.0: il + dei preferiti apre la pagina di aggiunta: cerca il
  luogo, scegli nome, icona e colore e salva; colore mostrato nei
  chip e nella lista preferiti.


- v0.10.0: due notifiche live con canali separati ad alta priorita'
  (indicazioni e musica), aggiornamento ogni 5 secondi, permesso
  negato apre le impostazioni notifiche; musica sempre su questo
  telefono (cuffie), trasferimento forzato se suona altrove; permessi
  Spotify playlist aggiunti (prima non leggibili) con tasto ricollega,
  playlist scelta come sorgente principale delle canzoni del viaggio.


- v0.11.0: Now Playing stile Harmony Hub con due tastini in basso
  (playlist a sinistra, coda a destra), coda modificabile da li'
  (metti subito, sposta su/giu', rimuovi), playlist Spotify visibili
  e selezionabili dalla Now Playing, testi sincronizzati sopra la
  barra dei controlli con lo stesso stile.


- v0.12.0: percorsi veri per ogni mezzo con Valhalla (auto, moto,
  scooter, a piedi, bici): prima il server OSRM demo calcolava sempre
  la strada in macchina anche a piedi. Aggiunti Moto e Scooter.


- v0.13.0/v0.14.0: viaggi lunghi con traccia semplificata (max 600
  punti) e indicatore di calcolo; animazioni iOS a molla; icona
  adattiva con monocromatico per le icone a tema Android; barra sotto
  Now Playing in vetro stile Harmony Hub; tutte le canzoni messe in
  coda con verifica e riprova; ricollegamento Spotify forzato per i
  permessi playlist con errore visibile.


- v0.15.0: fino a 200 canzoni (playlist paginata, coda grande messa
  in blocco sul telefono); fuori percorso oltre 90 m il percorso si
  ricalcola da solo durante la navigazione.


- v0.16.0: bug grafici temi corretti (pannelli e testo sempre
  leggibili in chiaro/scuro/canzone), mappa tinta dal colore della
  canzone in riproduzione.


- v0.17.0: una sola Now Bar su richiesta di Gabriele (niente notifica
  canzone separata/fissa): indicazioni stradali con copertina della
  canzone come sfondo e tasti pausa/avanti/esci.


- v0.18.0: voce all'avvio dice solo destinazione e numero canzoni;
  indicazioni e ricalcolo parlati solo se voce attiva, se muta il
  ricalcolo e' una notifichina silenziosa; toast sostituiti da un
  bottone in piu' a destra che si allarga con animazione continua,
  mostra il messaggio 3 secondi, si richiude e al tocco lo riapre.


- v0.19.0: impostazioni voce con femminile/maschile, velocita'
  60-160% e stili (normale, calda, energica, narratore, giovane,
  profonda, robot, radio DJ), prova immediata a ogni cambio.


- v0.20.0: bottone notifiche non sposta gli altri tasti laterali e
  testo leggibile su piu' righe (dal video di Gabriele).


- v0.20.0/v0.21.0: bottone notifiche stabile; conteggio canzoni
  playlist corretto; coda Now Playing ridisegnata e trascinabile per
  riordinare senza freccine; pannello aperto rimpicciolisce copertina
  e titolo, chiusura li ripristina.


- v0.22.0/v0.23.0: strada percorsa grigia durante la navigazione;
  fine canzone precisa con velocita' vera GPS e attese pullman dagli
  orari; notifica live resta una notifica vera separata dalla Now
  Playing, silenziosa e promossa nella Now Bar.


- v0.24.0: tocco sulla mappa come Google Maps: segnaposto, nome del
  posto/negozio, scheda con orari di apertura, telefono e sito;
  mappa in navigazione non salta piu'.


- v0.25.0: notifica indicazioni come Live Update Android 16
  (ProgressStyle + permesso notifiche promosse) per la Now Bar
  Samsung, non notifica separata.


- v0.26.0: funziona anche con Spotify gratis: rilevamento piano,
  SongRoute segue canzone/strada/coda in tempo reale, play e skip da
  Spotify con apertura guidata; Premium mantiene comandi completi.


- v0.27.0: errore Spotify 403 spiegato in app (account da aggiungere
  in User Management nella dashboard Spotify, app in development mode).


- v0.28.0: Client ID Spotify da .env.local in build, mai su GitHub
  e mai mostrato in app; utenti gestiti da User Management.


- v0.29.0: Client ID da env vince su quello salvato sul telefono;
  ricollegare Spotify riparte pulito (niente invalido da vecchi dati).


- v0.30.0: elimina preferiti tenendo premuto dalla schermata
  principale; sezioni con priorita': aprirne una chiude le altre; tastiera
  aperta non sposta l'app (adjustNothing).


- v0.31.0: Now Bar solo indicazioni stradali (musica da Spotify),
  widget Android funzionante, changelog completo in impostazioni e
  CHANGELOG.md, Release GitHub.


- v0.32.0: riapertura senza ripartire da zero (stato WebView e
  destinazione ripristinati).


- v0.33.0: protezioni anti-crash su avvio, notifica e widget.


- v0.34.0: anti-blocco (ANR) tastiera/ricerca, controlli alleggeriti.


- v0.35.0: blocco clic punto/ricerca corretto (durata canzone mai
  zero, tetto loop tratti, un solo calcolo percorso alla volta).


- v0.36.0: rimossi widget Android e changelog in app, sospetti del
  blocco iniziato con la 0.31.0.


- v0.31.5: errore introdotto in 0.31.0 corretto (aggiornamento
  widget a ogni destinazione rimosso).


- v0.31.6: widget statico preferiti/indicazioni, senza mappa e
  senza chiamate a ogni destinazione.


- v0.31.7: bottone Changelog con schermata versioni scaricabili,
  widget solo preferiti-bottoni che mettono la strada.


- v0.31.8: stile Google Maps + YouTube Music (scuro, rosso, Material).


- v0.31.9: due opzioni grafiche strada corta / strada lunga +1.


- v0.31.10: contrasti stile Google Maps + YouTube Music corretti.


- v0.31.11: strada lunga fino a +10 canzoni, numero sul bottone e
  ricordato.


- v0.31.12: strada lunga scelta con criterio sensato, piu' vicina
  all'obiettivo canzoni senza esagerare.


- v0.31.13: tema coerente box bianche, picker +1..+10 cinque per
  riga, tasti laterali fermi dietro, account Spotify con piano.


- v0.31.14: avatar fuori dalla ricerca arrotondata, piano Spotify
  letto vero, picker canzoni si chiude con la strada corta.


- v0.31.15: temi chiaro/scuro/canzone coerenti, avatar Spotify
  fuori ricerca senza bordo, X account, ingranaggio impostazioni,
  permesso user-read-private per piano vero.


- v0.31.16: avatar Spotify caricato all'avvio, foto account tonda,
  esporta dati nelle impostazioni senza token.


- v0.31.17: impostazioni senza collega/scollega Spotify, restano
  playlist viaggio, fai suonare qui, come si collega, esporta dati.


- v1.0.0 stabile: Duetto (2) e Coro (3-6) in account, changelog
  con sfondo colorato diverso.


- v1.1.0: Modalita Auto / CarPlay, schede grandi split screen,
  tocchi grandi stile Android Auto.


- v1.1.1: pannello ricerca a tutta larghezza sotto la barra.

## Collegare Spotify (una volta sola)

L’app usa il login Spotify PKCE: nessun segreto dentro l’APK.

1. Su `developer.spotify.com/dashboard` apri la tua app Spotify
   (quella che usi già per Harmony Hub).
2. In **Settings → Redirect URIs** aggiungi: `aquattrocanzoni://callback`
   e salva.
3. Copia il **Client ID**, incollalo nell’app (sezione Spotify) e tocca
   **Collega Spotify**. Autorizza nel browser: torni da solo nell’app.
4. Da lì le canzoni del viaggio sono quelle in riproduzione + la coda
   Spotify; se non suona niente, usa le tue più ascoltate come previsione.
   Play/pausa/salta richiedono Spotify Premium e un dispositivo attivo.

Il Client ID non è una password e resta salvato solo sul telefono.

## Installare l’APK

`dist/SongRoute-1.1.1.apk` — Android 8.0+ (minSdk 26).
Al primo avvio Android chiederà di consentire l’installazione da questa
fonte e il permesso di posizione (serve per partire da dove sei).

## Ricompilare

```bash
~/workspace/AQuattroCanzoni/build-apk.sh
```

Niente Gradle: JDK 17 + Android build-tools 34 in
`~/workspace/tools/android-build` (scaricati una volta), poi
aapt2 → javac → d8 → zipalign → apksigner (firma debug locale).
L’APK finale va in `dist/`.

## Struttura

- `android/assets/index.html` — tutta l’interfaccia e la logica
  (mappa Leaflet/OpenStreetMap, percorso OSRM, Spotify Web API).
- `android/src/it/gabriele/aquattrocanzoni/MainActivity.java` — guscio
  Android: WebView, permesso posizione, deep link
  `aquattrocanzoni://callback` per il ritorno dal login Spotify,
  SHA-256 per PKCE.
- `android/AndroidManifest.xml`, `android/res/` — manifesto, tema, icona.

## Limiti onesti

- Le indicazioni non sostituiscono un navigatore vero; non usare il
  telefono mentre guidi.
- Tempi e percorso sono stime OSRM senza traffico in tempo reale.
- “Al ritornello” è stimato dalla posizione nel brano.
