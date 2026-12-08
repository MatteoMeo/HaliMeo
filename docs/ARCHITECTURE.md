# HaliMeo — architettura modulare

## Obiettivo

Organizzare l'app in blocchi piccoli, riconoscibili e indipendenti. Modificare una scheda, uno sfondo o una schermata deve richiedere interventi circoscritti, senza dover navigare dentro un unico file enorme.

**Vincolo non negoziabile:** le estrazioni devono mantenere invariati pixel, colori, gradienti, trasparenze, blur Haze/Prismal, ombre, raggi, animazioni, spaziature e comportamento. Le modifiche strutturali non sono un redesign.

## Struttura target

```text
it.halimeo.app/
├── core/
│   ├── theme/          # palette, typography, visual tokens
│   ├── motion/         # animazioni e motion tokens
│   ├── graphics/       # decoder, cache e utility immagini
│   └── platform/       # integrazioni Android condivise
├── ui/
│   ├── components/
│   │   ├── cards/      # contenitori e varianti delle schede
│   │   ├── buttons/    # pulsanti e controlli condivisi
│   │   ├── icons/      # tile e icone riutilizzabili
│   │   ├── dialogs/    # dialog e sheet
│   │   └── navigation/# navbar e componenti di navigazione
│   └── backgrounds/   # sfondi, atmosfere, foto e livelli ambientali
├── feature/
│   ├── auth/           # login, inviti e accesso social
│   ├── diary/          # feed, post, dettaglio e modifica ricordi
│   ├── settings/       # impostazioni, profilo, Theme Center, sync
│   ├── albums/         # album condivisi
│   └── trips/          # viaggi e missioni
├── navigation/         # destinazioni e grafo di navigazione
├── data/
│   ├── local/          # Room, DAO e persistenza
│   ├── model/          # modelli e mapping
│   └── repository/     # repository e coordinamento offline-first
├── network/            # Retrofit, API, DTO ed errori HTTP
└── sync/               # WorkManager, code e retry
```

## Regole di responsabilità

- **Cards:** solo struttura e presentazione; non devono conoscere API, database o sessione.
- **Backgrounds:** rendering di gradienti, immagini e atmosfere; le preferenze vengono passate come stato/parametri, non lette da repository o API.
- **Feature:** compongono i componenti condivisi e gestiscono lo stato della schermata.
- **Core/theme e core/motion:** unica fonte per token visivi e animazioni.
- **Data/repository:** regole applicative e persistenza locale; nessuna dipendenza da Compose.
- **Network:** trasporto e contratti API, senza logica UI.
- **Sync:** coordinamento asincrono, retry e vincoli di rete.

## Regole di migrazione

1. Estrarre un blocco coeso alla volta; evitare grandi spostamenti automatici.
2. Rendere esplicite le dipendenze tramite parametri e state holder.
3. Non duplicare token, raggi, padding, colori, gradienti o stili glass.
4. Spostare sempre IO, decodifica/compressione immagini e rete fuori dal main thread.
5. Conservare chiavi SharedPreferences/DataStore, schema Room, API, deep link e nomi dei worker.
6. Eliminare codice legacy solo dopo aver verificato tutte le referenze e le migrazioni dati.
7. Compilare e testare dopo ogni estrazione; separare refactoring strutturale e cambiamenti funzionali.

## Stato della migrazione

- Già separati: `HaliMeoMotion.kt`, `HaliMeoTypography.kt`, `HaliMeoVisualTokens.kt`, `ScaledImageDecoder.kt`.
- Prima estrazione UI: tile icona delle categorie Impostazioni in `ui/components/SettingsCategoryIcon.kt`.
- `MainActivity.kt` è ancora il contenitore legacy di schermate e orchestrazione: va ridotto per blocchi, non riscritto in un unico passaggio.
- Prossimi blocchi: primitive per schede; sfondo ambientale; feature Settings/Theme Center; feature Diary; navigazione e orchestrazione.

## Criterio di completamento

Una modifica a una scheda deve interessare il modulo cards; una modifica allo sfondo il modulo backgrounds; una modifica al Theme Center la sua feature e, solo se necessario, i token condivisi. Le feature non devono più richiedere modifiche a un file centrale monolitico.
