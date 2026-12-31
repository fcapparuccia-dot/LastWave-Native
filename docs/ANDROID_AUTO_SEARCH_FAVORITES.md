# Android Auto: ricerca, radio e preferiti

## Stato del lavoro

Modifiche implementate il 19 novembre 2026 e aggiornate il 31 dicembre 2026 nel
progetto LastWave (versione **5.4.4**): radice Android Auto con la sola **Home**,
coda delle stazioni FM preferite per i tasti skip, Home come griglia di tile del
telefono, riquadro **Radio FM** che apre le preferite con **Aggiungi stazioni**
come sul telefono e mix di genere. Test unitari e compilazione eseguiti; la prova
su un'auto reale **non** è stata fatta (l'emulatore con Desktop Head Unit copre le
schermate, vedi `## Prova senza auto: emulatore e Desktop Head Unit`).

## Comportamento aggiunto

- La ricerca Android Auto mostra prima le categorie disponibili: **Radio FM**
  (solo se il testo nomina almeno una stazione), **Albums**, **Playlists**,
  **Radio**; poi mostra i risultati dei singoli brani.
- Album e playlist aprono una pagina con i brani, l'azione
  **Riproduzione casuale** e l'azione **♡ Save to favorites**. Se già salvati,
  l'azione diventa **♥ Remove from favorites**.
- I preferiti sono persistiti localmente in DataStore, separati per tipo e ID
  della raccolta. Il nodo **Favorites** appare nella libreria Android Auto
  quando contiene almeno un elemento; ciascun preferito apre i relativi brani.
- **Radio** apre un'azione che avvia la radio dell'artista usando il flusso già
  esistente in `ArtistRepository`.
- La modifica/rimozione di un preferito notifica Android Auto per aggiornare le
  pagine interessate.

L'azione di salvataggio è una voce dentro l'album o la playlist, non un pulsante
cuore accanto a ogni riga: la UI standard di Android Auto non espone controlli
personalizzati per ciascun elemento sfogliabile.

Quella voce non è riproducibile ma **sfogliabile**: Android Auto trasforma il tap
su una riga riproducibile in una richiesta di riproduzione e porta alla schermata
di riproduzione, per questo il cuore sembrava cambiare pagina. La riga apre un
nodo `favorite-action:` che applica il salvataggio/rimozione e restituisce la
stessa pagina con il cuore già aggiornato (le righe vengono riusate dalla cache
`pageCache`), poi notifica il nodo **Preferiti** e la pagina di partenza.

Sopra i brani, accanto al cuore, ogni pagina di playlist o album espone
**Riproduzione casuale**: avvia l'intera raccolta con `playQueue(startShuffled =
true)` — per le playlist salvate con il loro id, per le raccolte già in cache con
il token dei brani.

## Ricerca delle stazioni FM

Android Auto non offre una casella di testo dentro una lista sfogliabile: la
lente dell'host è l'unica ricerca, e riporta i risultati di
`MediaBrowserServiceCompat.onSearch`, richiamato mentre si digita. La lista
**Radio FM** quindi non ha — e non può avere — un campo di ricerca proprio: le
stazioni si cercano dalla stessa lente che cerca brani, album e playlist.

`AndroidAutoMediaLibrary.search()` filtra la directory con
`RadioStation.matchesSearch()` (nome, tag e posizione: lo stesso filtro della
schermata `ui/radio/RadioFmScreen.kt`) e, se trova qualcosa, antepone ai
risultati una cartella **Radio FM** con il numero di stazioni trovate. La
cartella ha id `search:stations:<query in base64>`, quindi si riapre anche dopo
un riavvio del servizio, e le sue righe sono le stesse della lista FM
(`radioStationItem`, cuore compreso) con l'id `radio-station:<url in base64>`
che `playMediaId` avvia già con `sourceLabel = "Radio FM"`.

La ricerca copre **tutta** la directory (`RadioRepository`, cache di 10 minuti),
non solo le `MAX_BROWSE_RADIO` (100) stazioni che la lista FM mostra per non
bloccare l'IPC dell'auto: è il modo per raggiungere una stazione che nella lista
non compare. La cartella ne elenca al massimo `MAX_SEARCH_RADIO_STATIONS` (50).
Se la directory non è ancora in cache la richiesta parte in parallelo alle altre
tre della ricerca e resta dentro `SEARCH_NETWORK_BUDGET_MS` (6 s): se scade, la
lente mostra comunque album, playlist e brani.

## Radice: una sola voce, la Home

La radice di Android Auto espone **un solo nodo**, **Home**: con una voce sola
l'host non disegna la barra a schede in cima allo schermo e l'auto apre
direttamente la griglia di tile. **Recenti**, **Sfoglia** e **Libreria** non
sono più schede: `rootItems()` restituisce solo `HOME_ID`, e gli altri tre nodi
restano raggiungibili dai tile dell'Home, che puntano agli stessi id.

| Nodo | Contenuto (`loadChildren`) | Come ci si arriva in auto |
|---|---|---|
| **Home** (radice) | la griglia di tile del telefono: **Libreria**, **Radio FM**, **Podcast**, **Creato per te**, **Di tendenza**, **Nuove uscite**, **Ascoltati di recente**, **Infinity**, **Generi Musicali**, **Generi Mood** (vedi `## Home: la griglia di tile del telefono`) | apertura dell'app |
| **Recenti** | playlist avviate davvero (dalla più recente), poi i brani ascoltati di recente | tile **Ascoltati di recente** |
| **Sfoglia** | **Radio FM** (le stazioni col cuore, con **Aggiungi stazioni**), poi gruppi di generi/mood di YouTube Music → generi → playlist del genere → brani | tile **Generi Mood** |
| **Libreria** | Playlist (la cartella delle playlist salvate), Liked Songs (subito sotto, in cima all'elenco come sul telefono), Album salvati, Artisti (dalla cronologia di ascolto), Podcast e show, **Radio preferite** (le stazioni col cuore), **Download**, **Su questo dispositivo**, **Preferiti**, **In riproduzione** (la coda in corso) | tile **Libreria** |

Un cuore, un import o una modifica alle playlist riscrive le righe della
**Libreria** e di ogni pagina playlist: `refreshCarPlaylists()` annuncia quei
nodi (`playlistNodeIds()` elenca gli id `playlist:<id>`), altrimenti l'auto
continua a mostrare l'elenco letto alla connessione e una canzone messa col cuore
dal telefono non compare in Liked Songs in auto. I tile dell'**Home** sono invece
un elenco fisso, che non dipende dai dati: non hanno righe da riscrivere.

**Nuove uscite** è un nodo con tre sottomenu, non una lista piatta di brani:

| Voce | Contenuto |
|---|---|
| **Singoli** | uscite singole della griglia `FEmusic_new_releases_albums` |
| **Album** | album completi della stessa griglia |
| **Playlist** | playlist promozionali della pagina nuove uscite |

YouTube Music non ha una pagina dedicata ai singoli: la griglia nuove uscite
mescola album e singoli e li marca tutti con lo stesso
`MUSIC_PAGE_TYPE_ALBUM`, quindi la divisione usa l'etichetta localizzata del
sottotitolo ("Album", "Singolo", "Single", "アルバム"…) e, quando nessuna riga la
espone, l'etichetta maggioritaria della griglia (gli album aprono la lista e sono
i più numerosi). `InnerTubeMusicApi.fetchNewReleasesCollections(24)` scarica in
parallelo la griglia album e la pagina playlist; il risultato resta in cache per
la sessione auto (30 minuti) e ogni voce apre i suoi brani con
`fetchAlbumPage`. Se la rete non risponde entro 10 secondi il nodo resta vuoto
invece di bloccare l'apertura. Il comando vocale "riproduci Nuove uscite" accoda
fino a 4 uscite della griglia, singoli prima degli album.

La cronologia delle playlist non è deducibile da `SongPlayStatsRepository`, che
conosce solo i brani: `RecentPlaylistStore` la registra nel momento in cui una
coda di playlist parte (`MusicPlayer.playQueue(..., playlistId = ...)`), la
deduplica e la limita a 12 voci. Sfoglia e le pagine dei generi sono tenute in
cache (una ora per l'elenco dei gruppi, LRU per generi e playlist) perché ogni
accensione dell'auto riapre gli stessi nodi.

## Home: la griglia di tile del telefono

La scheda **Home** dell'auto non è più un elenco di brani ma la griglia di
scorciatoie del telefono (`ui/home/HomeShortcuts.kt`): stessi tile, stesso
ordine, stessi colori. `homeTiles` in `AndroidAutoMediaLibrary.kt` tiene le due
liste allineate; ogni tile è una riga sfogliabile (`homeItems()`), quindi il tap
apre il contenuto e il comando vocale raggiunge lo stesso nodo da `playMediaId`.

| # | Tile | Nodo | Cosa c'è dentro |
|---|---|---|---|
| 1 | Libreria | `category:library` | playlist, Liked Songs, album salvati, artisti, podcast, radio preferite, download, musica locale, preferiti |
| 2 | Radio FM | `category:radio_fm` | le stazioni col cuore, come la pagina del telefono: in cima **Aggiungi stazioni** (`category:radio_directory`) che apre la directory FM completa |
| 3 | Podcast | `category:library:podcasts` | gli show e i loro episodi |
| 4 | Creato per te | `category:my_mix` | il My Mix del feed (`FeedQuickTile` `my_mix`): la playlist salvata indicata dal tile, poi la playlist dell'account (`fetchPlaylist`), poi il pool `ytRecentSongs + ytLikedSongs + quickPicks`, infine i gusti di `fetchTasteSignals` |
| 5 | Di tendenza | `category:charts` | il selettore paese e la Top 100 del paese scelto |
| 6 | Nuove uscite | `category:new_releases` | **Singoli**, **Album** e **Playlist** della pagina nuove uscite |
| 7 | Ascoltati di recente | `category:recent` | playlist avviate e brani ascoltati di recente |
| 8 | Infinity | `category:infinity` | coda che non finisce: `quickPicks + ytLikedSongs + freshFinds` del feed, con i gusti di `fetchTasteSignals` come ripiego |
| 9 | Generi Musicali | `category:music_genres` | i dodici generi di `data/music/MusicGenres.kt`, ognuno con il proprio mix (`genre-mix:<tag>`) |
| 10 | Generi Mood | `category:browse` | i gruppi genere/mood di YouTube Music, gli stessi della scheda **Sfoglia** |

Le pagine dei tile non sono elenchi piatti: un mix (4, 8, 9) apre
**Riproduzione casuale** più i brani, con l'id `section-track:<etichetta>:<token>:<indice>`
perché il brano conservi la coda da cui viene. I pool dei tre mix sono costruiti
una volta e riusati per 30 minuti (`SECTION_POOL_CACHE_MS`), al massimo 50 brani
(`SECTION_POOL_LIMIT`), con un budget di rete di 8 secondi per pezzo: se la rete
non risponde il mix resta vuoto invece di tenere ferma l'auto. I mix di genere
sono in cache LRU (3, `MAX_CACHED_GENRE_MIXES`). Il mix di un genere unisce i
brani di `GenresRepository.discoverMore(tag)` e una ricerca
`searchSongs("<genere> songs", limit = 30, prefetchStreams = false)`, chiesti in
parallelo.

L'icona della riga è il tile del telefono: `homeTileIcon(tile)` disegna un
quadrato arrotondato di 96 px nel colore di sfondo del tile con il glifo
(`res/drawable/ic_car_tile_*.xml`) sopra, lo tiene in cache e lo passa a
`MediaDescriptionCompat.setIconBitmap`; se il disegno non riesce la riga ripiega
sull'icona dell'app. Le altre voci che stavano in **Home** (coda **In
riproduzione**, Liked Songs, Download, musica locale, **Preferiti**) sono ora
solo in **Libreria**: l'Home mostra esclusivamente i dieci tile.

## Radio FM: le preferite e il pulsante «Aggiungi stazioni»

Il riquadro **Radio FM** dell'Home non apre più la directory completa: apre la
pagina del telefono (`ui/radio/RadioFmScreen.kt`), cioè le **stazioni col
cuore**, con in cima il pulsante **Aggiungi stazioni**. La directory resta a un
tap, dietro quel pulsante (`ui/radio/RadioStationsScreen.kt` sul telefono).

| Nodo | Id | Contenuto |
|---|---|---|
| **Radio FM** (riquadro Home, riga in Sfoglia) | `category:radio_fm` | prima riga **Aggiungi stazioni**, poi le stazioni preferite (`radioFavoriteItems()`, id `radio-station:<url in base64>`) |
| **Aggiungi stazioni** | `category:radio_directory` | la directory italiana completa, le prime `MAX_BROWSE_RADIO` (100) stazioni: le stesse righe di prima (`radioItems()`), con il cuore `♥` in sottotitolo su quelle già salvate |
| **Radio preferite** (Libreria) | `category:radio_favorites` | le sole preferite, senza pulsante: la Libreria è un elenco di raccolte |

Android Auto non ha bottoni dentro una lista sfogliabile: **Aggiungi stazioni** è
una riga sfogliabile (`actionItem(..., browsable = true)`, icona `ic_car_tile_radio`),
quindi il tap apre il nodo della directory e la freccia dell'host riporta alle
preferite. Con nessuna preferita la pagina non è mai vuota: c'è comunque il
pulsante. Il cuore di una stazione salvata o tolta (lista radio, player o
telefono) riscrive tre nodi, `radioFavoriteChanges` in `MusicPlaybackService`:
`category:radio_fm`, `category:radio_directory` (i `♥` nelle righe) e
`category:radio_favorites`.

Nella lista della directory il tap su una stazione la **suona** (e la coda sono
le preferite, vedi `## Skip fra le stazioni FM`): per metterle il cuore si usa il
cuore della schermata di riproduzione (custom action `ACTION_LIKE`), che per le
stazioni FM scrive in `RadioFavoritesRepository` — è lo stesso cuore del player
del telefono.

## Classifica del paese (tile «Di tendenza»)

`FEmusic_charts` **non contiene brani**: la pagina classifiche risponde con il
menu dei paesi (71 voci), il carousel `musicCarouselShelfRenderer` «Video charts»
con le card `musicTwoRowItemRenderer`, e la classifica artisti. `parseSongRenderers`
cercava righe di brani dentro quella risposta e tornava sempre vuoto, quindi il
nodo ripiegava su `GenerateRepository.fetchChartTracks` (Last.fm
`chart.gettoptracks`, pagina casuale e `shuffle`, senza parametro paese) oppure su
`fetchHomeSongs`: in auto il tile (allora «Popolari ora», oggi **Di tendenza**)
mostrava una classifica globale casuale,
identica per ogni paese e diversa a ogni apertura.

Ora `fetchCharts(countryCode)` prende i brani dalla **card del paese**:

| Passo | Codice |
|---|---|
| pagina classifiche del paese (`formData.selectedValues = [codice]`) | `browseRoot(YT_CHARTS_BROWSE_ID, chartCountry = …)` |
| card playlist della pagina | `parseChartPlaylistCards` (`InnerTubeMusicApiParsers.kt`) |
| scelta della card | `bestChartCard()`: la prima con `100` nel titolo; «Live Performances» solo se non resta altro |
| brani | `fetchPlaylist(card.id, maxTracks = CHART_TRACK_LIMIT)` |

Le card sono playlist ufficiali per paese che YouTube aggiorna da sé, quindi la
classifica resta quella del momento senza ID scritti nel codice. I titoli sono
localizzati ("I 100 video musicali più visti in Italia", "Top 100 Music Videos
United Kingdom", "Top 100 der Musikvideos in Deutschland", "Top 100 des clips
musicaux France"): per questo la scelta guarda il numero e non le parole.
Verificato sulle risposte reali di IT, GB, US, DE, FR e Global (`ZZ`), anche con
`hl=it`: la card scelta è sempre la Top 100 del paese. La playlist arriva intera in
una pagina; il nodo mostra `CHART_LIMIT` (40) brani con la cache di 30 minuti, e se
la chiamata fallisce resta l'ultima lista buona invece di un'altra classifica.

## Pagina artista

**Libreria → Artisti** non avvia più subito la radio: ogni artista apre una
pagina con quattro sezioni e la radio come ultima riga.

| Voce | Contenuto |
|---|---|
| **Brani più popolari** | i brani che YouTube Music ordina per popolarità, fino a 50, con l'etichetta dell'artista come sorgente della coda |
| **Album** | le uscite della shelf Album → brani con `fetchAlbumPage` |
| **Singoli e EP** | le uscite della shelf Singles & EPs, senza ripetere gli album già elencati |
| **Compilation e playlist** | playlist restituite da `searchPlaylists` e filtrate sul nome dell'artista (titolo o autore) → brani con `fetchPlaylist` |
| **Radio dell'artista** | azione che avvia la coda "‹artista› Radio" |

La pagina è risolta una volta per sessione (LRU di 6 artisti) e l'overview
dell'artista parte in parallelo alla ricerca delle playlist, con 15 secondi di
budget complessivo: l'apertura costa un solo giro di rete e i nodi figli sono
immediati. L'overview usa `getArtistDetails(includeFullDiscography = false)`,
così non segue le pagine "more" dell'intera discografia. Se la rete non
risponde la pagina mostra solo la radio, invece di restare vuota.

## Preferiti su ogni raccolta

Il cuore non è più solo nelle pagine aperte dalla ricerca o dalle playlist
salvate: ogni pagina che nomina un intero album o un'intera playlist parte con
la stessa riga **♡ Save to favorites** / **♥ Remove from favorites** sopra
**Riproduzione casuale** e i brani. Sono coperte le uscite dell'artista
(**Album**, **Singoli e EP** → `artist-album:` / `artist-single:`), le
**Compilation e playlist** dell'artista (`artist-playlist:`), le playlist di un
genere in **Sfoglia** (`browse:playlist:`) e le uscite di **Nuove uscite**
(`new-release-album:` / `new-release-playlist:`).

Il tap salva la raccolta con lo stesso tipo della ricerca — `album` per album e
singoli, `playlist` per playlist e compilation — quindi le voci compaiono in
**Album salvati** e nel nodo **Preferiti** (dentro **Libreria**), e si aprono
con i loro brani. La voce da salvare è ricostruita dal nodo di partenza
(`favoriteFor` → `artistReleaseFavorite` / `artistPlaylistFavorite` /
`browsePlaylistFavorite` / `newReleaseFavorite`) dalle stesse cache che hanno
costruito la pagina: il salvataggio non costa una chiamata di rete e non può
salvare un'altra raccolta. Dopo il tap il servizio notifica **Preferiti**,
**Album salvati**, **Libreria** e la pagina di partenza, così il cuore
è già rosso e le liste si aggiornano.

## Skip fra le stazioni FM

Avanti e indietro (volante, schermo, cuffie) non facevano nulla mentre suonava
una stazione FM: la stazione partiva come coda di **un solo elemento**
(`playQueue(listOf(track))`), e `MusicPlayer.next()`/`previous()` chiedono
l'indice a `nextQueueIndex()`/`previousQueueIndex()`, che su una coda di uno
restituiscono `C.INDEX_UNSET`. In più `previous()` riavvolge a 0 quando la
posizione supera i 5 secondi, e su un flusso live avrebbe inghiottito lo skip.

Ora la coda sono le **stazioni preferite**:

| Punto | Cosa fa |
|---|---|
| `playback/RadioStationQueue.kt` | `build(current, favorites)` restituisce `Selection(tracks, startIndex)`: le preferite col cuore in ordine di salvataggio, con la stazione scelta al suo posto. Se la stazione non è col cuore, la coda è lei seguita dalle preferite |
| `AndroidAutoMediaLibrary.playRadioStation()` | usa quella coda (prima `playQueue(listOf(track))`) |
| `RadioFmViewModel.playStation()` / `playFavorite()` | idem, stesso `RadioStationQueue.build` |
| `MusicPlayer.next()` / `previous()` | ramo radio (`PlayableTrack.isRadioStation()`): salta stazione in ordine di lista, senza shuffle, con ripartenza dall'inizio, **prima** del controllo `pos > 5_000` |
| `MusicPlayerQueue.nextQueueIndex(sequential = true)` / `previousQueueIndex(wrap = true)` | i due parametri nuovi che permettono il salto sequenziale e il giro completo; i default restano quelli dei brani |

Con una sola preferita la coda resta di un elemento (avanti non ha dove andare,
indietro riavvia lo stream). L'identità FM sopravvive anche al viaggio
`MediaItem` → `PlayableTrack`: `toMediaItem()` scrive `radioStationUuid` negli
extras e `toPlayableTrack()` lo rilegge — senza, `refresh()` (che ricostruisce
`current` e `queue` dalla timeline del player) cancellava la stazione dopo il
primo evento e il secondo skip tornava muto.

## Navigazione tra le pagine

La barra a schede dell'host compare solo alla radice, dove ora c'è la sola
**Home**. Dentro un sottomenu si torna indietro esclusivamente con la freccia
dell'host, un livello per tap: l'app non antepone più una riga Home a ogni
pagina, quindi ogni pagina contiene solo le proprie voci.

## Azione "Artist radio" in riproduzione

`MusicPlaybackServiceSession` pubblica una custom action
`ACTION_ARTIST_RADIO` ("Artist radio", icona `ic_car_artist_radio`) subito dopo
il cuore, così i due pulsanti esterni di Android 13+ sono "mi piace" e "radio
dell'artista". Il servizio la gestisce in `MusicPlaybackServiceCar.kt`
(`playCarArtistRadio`), che riusa `AndroidAutoMediaLibrary.playArtistRadio`
(lo stesso percorso della voce **Artisti** della Libreria) e mostra un errore
di riproduzione se la radio non produce brani. L'azione resta sempre
selezionabile: riavvia la radio dell'artista del brano corrente.

Il pulsante si accende quando la radio è attiva: `ic_car_artist_radio` è la
radio *outlined* bianca (spenta), `ic_car_artist_radio_filled` la radio piena
nel colore `car_action_active` (accento). Lo stato "acceso" si deduce
dall'etichetta della coda — `artistRadioLabel(artista)` in
`playback/ArtistRadioQueue.kt` costruisce l'unica forma usata da tutti i
percorsi ("‹artista› Radio") e `MusicPlayerState.isArtistRadioQueue` la
riconosce — non dall'artista del brano corrente, che nella radio cambia
canzone dopo canzone. L'etichetta entra anche nella firma di
`publishSystemState`, così il MediaSession viene ripubblicato (e l'icona
ridisegnata dall'host) appena la coda diventa una radio o smette di esserlo.



- `app/src/main/java/com/lastwave/app/playback/AndroidAutoMediaLibrary.kt` —
  radice con la sola **Home**, Home come griglia di tile del telefono
  (`homeTiles`, `homeTileIcon`), ricerca per categorie, pagine di
  album/playlist/radio, Sfoglia per generi, Libreria (playlist, album salvati,
  artisti, podcast), riproduzione e navigazione dei preferiti.
- `app/src/main/java/com/lastwave/app/playback/RadioStationQueue.kt` — coda
  delle stazioni FM preferite per i tasti skip (`build` → `Selection`), e
  `PlayableTrack.isRadioStation()` come unico riconoscimento di una stazione.
- `app/src/main/java/com/lastwave/app/data/music/MusicGenres.kt` — i dodici
  generi del tile **Generi Musicali** (etichetta, tag Last.fm, icona), condivisi
  con la schermata `ui/genres/MusicGenresScreen.kt`.
- `app/src/main/res/drawable/ic_car_tile_*.xml` — i dieci glifi dei tile
  dell'Home in auto, uno per scorciatoia.
- `app/src/main/java/com/lastwave/app/data/playlist/RecentPlaylistStore.kt` —
  persistenza DataStore delle playlist avviate, deduplicate e limitate a 12.
- `app/src/main/java/com/lastwave/app/playback/MusicPlayer.kt` —
  `playQueue(..., playlistId = ...)` registra la playlist nella cronologia.
- `app/src/main/java/com/lastwave/app/playback/MusicPlaybackService.kt` —
  gestione della nuova azione `ACTION_ARTIST_RADIO`.
- `app/src/main/java/com/lastwave/app/playback/MusicPlaybackServiceCar.kt` —
  notifiche di aggiornamento dopo le azioni sui preferiti e avvio della radio
  dell'artista dal volante.
- `app/src/main/java/com/lastwave/app/playback/MusicPlaybackServiceSession.kt` —
  custom action "Artist radio" accanto al cuore.
- `app/src/main/res/drawable/ic_car_artist_radio.xml` — icona dell'azione.
- `app/src/main/java/com/lastwave/app/data/playlist/CarMediaFavorites.kt` —
  modello e persistenza DataStore.
- `app/src/test/java/com/lastwave/app/playback/AndroidAutoMediaLibrarySearchTest.kt` —
  test di ordine dei risultati, salvataggio di un album, avvio radio e coda delle
  stazioni preferite.
- `app/src/test/java/com/lastwave/app/playback/RadioStationQueueTest.kt` — coda
  dalle preferite: deduplicazione, stazione scelta al suo posto, stazione non
  preferita in testa, nessuna preferita.
- `app/src/test/java/com/lastwave/app/playback/RadioStationSkipTest.kt` — skip
  radio: `nextQueueIndex`/`previousQueueIndex` con shuffle ignorato e giro
  completo, e ramo radio di `MusicPlayer.next()`/`previous()`.
- `app/src/test/java/com/lastwave/app/data/playlist/RecentPlaylistStoreTest.kt` —
  test di deduplicazione, copertina di ripiego e limite di 12 voci.
- `app/src/test/java/com/lastwave/app/data/playlist/CarMediaFavoritesTest.kt` —
  test di persistenza, deduplicazione e rimozione.

## Prova senza auto: emulatore e Desktop Head Unit

Le schermate dell'auto si provano su un emulatore Android (immagine con Google
Play) senza telefono e senza auto:

1. installare Android Auto a mano — l'APK non è scaricabile dall'emulatore, si
   usa l'**XAPK 18.2** (APK + split) e si copiano gli split in
   `/data/app/...` oppure si installa con `adb install-multiple`;
2. abilitare le **modalità sviluppatore** dell'app Android Auto (dieci tap su
   *Versione*);
3. accendere *Avvia server head unit* nelle impostazioni sviluppatore;
4. `adb forward tcp:5277 tcp:5277` prima di aprire la **Desktop Head Unit**
   (DHU) sull'host: senza il forward la DHU resta su *Waiting for phone*.

È l'unico modo per vedere barra a schede, griglia di tile e pagina **In
riproduzione** senza auto. Nell'ultimo giro (31/12/2026) le schermate **Libreria
→ In riproduzione** e la barra di riproduzione **non** sono state ricontrollate:
la verifica è rimasta ai test unitari e alla compilazione.

## Verifiche ancora necessarie

1. Eseguire i test e compilare su un PC con JDK 17 e Android SDK configurati.
2. Installare il nuovo APK sul telefono e verificare ricerca di album, playlist
   e artisti in Android Auto.
3. Verificare su auto/host che le voci **Save to favorites** /
   **Remove from favorites** e **Start radio** siano mostrate e attivino
   l'azione prevista **senza lasciare la pagina** della playlist o dell'album.
   Se l'host mostra ancora la vecchia riga riproducibile (albero in cache),
   riconnettere Android Auto. L'interfaccia può variare in base all'host.
4. Verificare che il nodo **Favorites** si aggiorni dopo salvataggio e
   rimozione, e che album e playlist salvati riaprano i brani corretti.
5. Verificare che la riga **Riproduzione casuale** compaia sopra i brani di
   playlist e album e avvii l'intera raccolta in ordine casuale (icona shuffle
   attiva nella sessione).
6. Verificare che alla radice **non** compaia la barra a schede e che l'auto
   apra direttamente la griglia di tile; che **Recenti** si popoli solo dopo
   aver avviato una playlist e si raggiunga dal tile **Ascoltati di recente**,
   **Sfoglia** dal tile **Generi Mood** e **Libreria** dal tile **Libreria**.
7. Verificare che la scheda **Home** mostri i dieci tile del telefono nello
   stesso ordine (Libreria, Radio FM, Podcast, Creato per te, Di tendenza, Nuove
   uscite, Ascoltati di recente, Infinity, Generi Musicali, Generi Mood), ognuno
   con il quadrato colorato del tile invece dell'icona dell'app, e che ognuno
   apra il proprio nodo. Verificare che **Creato per te**, **Infinity** e i mix di
   **Generi Musicali** mostrino **Riproduzione casuale** più i brani e avviino la
   coda infinita, e che con il telefono in modalità aereo un mix vuoto non blocchi
   l'apertura della pagina.
8. Verificare che la custom action **Artist radio** compaia in riproduzione e
   avvii una coda "‹artista› Radio" senza toccare il cuore.
9. Verificare che in **Libreria → Artisti** ogni artista apra la pagina con
   **Brani più popolari**, **Album**, **Singoli e EP**, **Compilation e
   playlist** e **Radio dell'artista**, e che le righe dei brani avviino la
   coda con l'etichetta dell'artista, dell'album o della playlist.
10. Aprire un album e una compilation da **Libreria → Artisti** e verificare che
    la prima riga sia **♡ Save to favorites**, che il tap la trasformi in
    **♥ Remove from favorites** senza lasciare la pagina, e che la raccolta
    compaia in **Album salvati** / **Preferiti** e si riapra con i suoi brani.
11. Verificare che ogni pagina dei sottomenu (Libreria, Artisti, album,
    compilation, Sfoglia, Nuove uscite, coda **In riproduzione**) parta con
    l'icona blu di LastWave e che il tap riporti alla scheda Home, e che nelle
    liste della scheda musicale OriginOS quell'icona non compaia.
12. Aprire **Di tendenza** e poi **Country: Italy**: la pagina deve elencare la
    stessa Top 100 di `music.youtube.com/playlist?list=PL4fGSI1pDJn5BPviUFX4a3IMnAgyknC68`
    (in Italia il 23/11/2026: 1. *PER NOI (feat. Achille Lauro)*, 2. *Dai Dai*).
    Ripetere con **United Kingdom** (`PL4fGSI1pDJn688ebB8czINn0_nov50e3A`) e
    **Worldwide** (`PL4fGSI1pDJn5kI81J1fYWK5eZRl1zJ5kM`), che negli USA/GB parte
    con la card «Live Performances» e deve comunque scegliere la Top 100. Con la
    rete in modalità aereo il nodo deve restare vuoto (nessuna classifica
    inventata) e non mostrare una lista diversa da quella ufficiale.
13. Mettere il cuore su due o tre stazioni FM, avviarne una e verificare che
    **avanti** e **indietro** (volante o schermo) passino alla preferita
    successiva e precedente, che dall'ultima si ricominci dalla prima e che
    l'indietro non riavvolga mai lo stream; su una stazione **senza** cuore la
    coda è la stazione seguita dalle preferite. Dopo il salto il cuore in
    riproduzione deve restare pieno (la stazione non deve diventare un brano
    senza id).
14. Toccare il riquadro **Radio FM**: la pagina deve mostrare in cima **Aggiungi
    stazioni** e sotto le sole stazioni col cuore (senza preferite, solo il
    pulsante). Il tap su **Aggiungi stazioni** apre la directory completa — la
    stessa di prima, con `♥` sulle stazioni già salvate — e la freccia
    dell'host riporta alle preferite. Il cuore della schermata di riproduzione
    su una stazione della directory deve farla comparire fra le preferite, in
    auto e sul telefono.

Ultimo giro di test (31/12/2026, `--rerun`):

```powershell
.\gradlew.bat :app:testDebugUnitTest --rerun --tests "com.lastwave.app.playback.RadioStationQueueTest" --tests "com.lastwave.app.playback.RadioStationSkipTest" --tests "com.lastwave.app.playback.AndroidAutoMediaLibrarySearchTest"
```

`BUILD SUCCESSFUL`: `AndroidAutoMediaLibrarySearchTest` 10 test,
`RadioStationQueueTest` 5 test, `RadioStationSkipTest` 4 test, nessun
fallimento. Prima di questo giro la suite `*AndroidAutoMediaLibrary*` +
`*MusicGenres*` passava per intero; la suite completa non è stata rilanciata.
`local.properties` indica `C:/Users/fcapp/Android/Sdk`: configurare il percorso
SDK corretto sul PC di build, senza riutilizzare alla cieca il file locale.

Nota sulla compilazione: una prima esecuzione è morta dentro
`compileDebugUnitTestKotlin` con il solo messaggio *Compilation error. See log
for more details* e nessun errore nel log, con due daemon Gradle da ~5,5 GB e
2,2 GB di RAM liberi: rifatta dopo `gradlew --stop` è passata. Con 16 GB di RAM
conviene fermare i daemon prima di ricompilare i test.

L'APK già presente in `app/build/outputs/apk/debug/app-debug.apk` è datato
18 novembre 2026, quindi precede queste modifiche e **non va usato per provarle**.

## Build e installazione su un PC Windows configurato

Aprire PowerShell nella cartella radice del progetto ed eseguire:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.lastwave.app.data.playlist.CarMediaFavoritesTest" --tests "com.lastwave.app.playback.AndroidAutoMediaLibrarySearchTest"
.\gradlew.bat :app:assembleDebug
```

Il nuovo APK debug viene generato in:

```text
app\build\outputs\apk\debug\app-debug.apk
```

Con il telefono collegato e il debug USB autorizzato:

```powershell
adb devices -l
adb install -r ".\app\build\outputs\apk\debug\app-debug.apk"
```

`adb install -r` aggiorna l'app mantenendo i dati solo se package name e
certificato di firma sono compatibili con la versione installata. Se Android
rifiuta l'aggiornamento per una firma diversa, non disinstallare l'app prima di
aver deciso come preservarne i dati.
