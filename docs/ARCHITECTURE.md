# HaliMeo — architettura modulare

## Obiettivo

Organizzare l'app in blocchi piccoli, riconoscibili e indipendenti. Ogni feature possiede la propria UI e il proprio stato; i servizi condivisi vivono nei moduli core. Il refactoring deve preservare pixel, colori, gradienti, trasparenze, blur Haze/Prismal, ombre, raggi, animazioni, spaziature e comportamento.

## Struttura Gradle effettiva

```text
:app
├── composition root, MainActivity, HaliMeoRoot
├── HaliMeoMainShell
├── HaliMeoTopBar
└── HaliMeoNavigationControls

:core:model          # modelli condivisi
:core:network        # Retrofit, API e DTO di trasporto
:core:data           # repository, Room, DataStore e sincronizzazione
:core:platform       # integrazioni Android condivise, immagini, preferenze, credenziali
:core:designsystem   # token visuali, componenti e background Compose condivisi
:core:motion         # motion token e animazioni
:core:visualtokens   # palette e token visivi

:feature:auth        # accesso, registrazione, recupero, inviti e social login
:feature:diary       # feed, post, album, dettaglio, modifica e highlights
:feature:settings    # profilo, account, Theme Center e preferenze
:feature:trips       # viaggi e missioni
:feature:update      # update center, worker, download e installazione APK
```

La direzione delle dipendenze è intenzionale: le feature dipendono dai moduli core; `:app` compone le feature. I servizi Android riutilizzati da più feature non devono essere posseduti da una singola feature. Per questo il provider Google Credential Manager è collocato in `:core:platform`, evitando che Settings dipenda da Auth.

## Responsabilità

- **App:** punto di composizione, session gate e grafo di navigazione. Il grafo resta in `:app` perché compone tutte le feature e non deve introdurre dipendenze circolari.
- **Core model/network/data:** modelli, trasporto API, persistenza e sincronizzazione offline-first; nessuna dipendenza da UI.
- **Core platform:** API Android condivise, decoder immagini, preferenze e provider credenziali.
- **Core designsystem/motion/visualtokens:** componenti riutilizzabili e unica fonte per token visivi e animazioni.
- **Feature:** stato e casi d'uso della propria area; non devono importare implementazioni interne di altre feature.
- **Update:** logica di download/verifica separata dalla presentazione del centro aggiornamenti.

## Estrazioni UI completate

- **Shell:** `HaliMeoTopBar` e `HaliMeoNavigationControls` sono separati da `HaliMeoMainShell`. Il componente di navigazione riceve stato e callback tramite parametri.
- **Auth:** `AuthBrandHeader`, `AuthAmbientWaves`, `AuthFieldColors` e `SocialAuthButton` isolano presentazione e controlli dalla gestione dei flussi.
- **Diary:** `DiaryToolbarActions`, `SocialMemoryPost`, `DiarySocialDialogs`, `DiaryStoryOverlays` e `DiaryHighlights` separano controlli, post e overlay dal coordinamento del feed.
- **Settings:** `SettingsAccentPalettePicker` e `SettingsLauncherIconPicker` isolano i selettori del Theme Center; le sezioni profilo, inviti, date speciali, sync e sviluppatore sono file dedicati.
- **Update:** `UpdateDownloadSupport` contiene stato e supporto download/verifica APK; `UpdateCenter` mantiene la sola presentazione e il coordinamento UI.
- **Platform:** il decoder immagini, le date, le preferenze di background, l'icona launcher e le credenziali Google sono condivisi fuori dalle feature.

## Confini mantenuti intenzionalmente

I file `AuthScreen`, `DiaryScreen`, `SettingsAppearanceSection` e `SettingsProfileSection` restano composable di livello schermata: possiedono lo stato e coordinano i rispettivi flussi. Non vengono frammentati ulteriormente in micro-file quando l'estrazione richiederebbe passare decine di parametri o duplicare state holder. Le parti visuali e funzionali coese e riutilizzabili sono già state isolate.

Non esistono moduli separati `:feature:albums` o `:sync`: gli album fanno parte dell'esperienza Diary e il coordinamento di sincronizzazione è responsabilità di `:core:data`. La navigazione applicativa resta in `:app` per evitare un modulo che dipenda da tutte le feature e diventi un secondo composition root.

## Regole di manutenzione

1. Estrarre un blocco coeso alla volta; evitare grandi spostamenti automatici.
2. Rendere esplicite le dipendenze tramite parametri, state holder e callback.
3. Non duplicare token, raggi, padding, colori, gradienti o stili glass.
4. Spostare IO, decodifica/compressione immagini e rete fuori dal main thread.
5. Conservare chiavi SharedPreferences/DataStore, schema Room, API, deep link e nomi dei worker.
6. Eliminare codice legacy solo dopo aver verificato tutte le referenze e le migrazioni dati.
7. Compilare e testare dopo ogni estrazione; separare refactoring strutturale e cambiamenti funzionali.

## Criterio di completamento

La modularizzazione è completa quando le feature non richiedono modifiche a un file centrale monolitico, i servizi condivisi non sono posseduti da una feature specifica e ogni schermata delega le parti coese ai propri componenti. Le estrazioni rimanenti vanno valutate solo se riducono davvero accoppiamento o complessità, senza creare frammentazione artificiale.
