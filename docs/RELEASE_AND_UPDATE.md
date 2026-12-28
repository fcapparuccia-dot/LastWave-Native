# Pubblicare una release e aggiornare il telefono dalla notifica

`AppUpdateManager` legge `https://api.github.com/repos/fcapparuccia-dot/LastWave-Native/releases/latest`
(`UPDATE_REPO`), confronta `tag_name` con la `versionName` installata e apre il
dialog «Update arrived» all'avvio quando la release è più recente (oltre al
banner e alla voce in Impostazioni › About).

## Chi riceve quale APK

| Build installata | Pacchetto | Firma | Asset scelto |
|---|---|---|---|
| Debug CI (`build-debug-apk.yml`) | `com.lastwave.app.debug` | debug key (`DEBUG_KEYSTORE_BASE64`) | `LastWave-v<TAG>-debug.apk` |
| Release (`release.yml`, `build.yml`) | `com.lastwave.app` | release key (`SIGNING_KEY`) | `LastWave-v<TAG>-universal.apk` |
| vivo (`-PvivoOrigin=true`) | `com.tencent.qqmusic` | release key | `LastWave-v<TAG>-vivo-origin.apk` |

La scelta è per nome dell'asset (`classifyAsset` / `selectBestAsset` in
`AppUpdateManager.kt`): una build debug non prende mai l'APK di release e
viceversa, perché pacchetto e chiave sono diversi — l'installer risponderebbe
con un secondo pacchetto oppure con `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.

## 1. Transizione (una volta sola)

La build sul telefono è precedente a questo meccanismo: continua a interrogare
la repo upstream e quindi a proporre la 5.5.0. Installare **una** build nuova
con il flusso di [`DEBUG_APK_CI_INSTALL.md`](DEBUG_APK_CI_INSTALL.md)
(dispatch di `build-debug-apk.yml` → `adb install -r`, dati conservati). Da quel
momento il telefono legge solo le release del fork.

## 2. Pubblicare una release

1. Bump in `app/build.gradle.kts`: `versionName = "5.3.0"` **e** `versionCode = 36`
   (il workflow fallisce se il tag non coincide con `versionName`).
2. Commit e push su `main`.
3. Tag e push del tag:

   ```powershell
   git tag 5.3.0
   git push origin 5.3.0
   ```

4. Dispatch di `.github/workflows/release.yml` con `tag_name = 5.3.0`,
   `release_name`, `release_notes` (UI GitHub, oppure API come in
   `DEBUG_APK_CI_INSTALL.md` cambiando workflow e input).

La run compila e pubblica 5 APK (`universal`, `universal-uncompressed`,
`android7`, `vivo-origin`, `debug`) più `SHA256SUMS.txt`, e la release diventa
subito `releases/latest` (`draft: false`, `prerelease: false`).

Controlli che possono far fallire la run, per scelta:

- tag ≠ `versionName` (step *Check the tag matches the app version*);
- `DEBUG_KEYSTORE_BASE64` vuoto (l'APK debug non si può firmare con la chiave
  del telefono);
- certificato di firma diverso da quello atteso: `4d268a76…` per gli APK di
  release (chiave attuale del fork; sovrascrivibile con il secret
  `EXPECTED_CERT_SHA256`) e digest della debug keystore per `*-debug.apk`.

## 3. Aggiornare dal telefono

All'avvio successivo alla pubblicazione: dialog «Update arrived» → **Update
now** apre nel browser il download di `LastWave-v<TAG>-debug.apk` (o
`-universal.apk` per una build di release); il file scaricato si installa con
l'installer di sistema. Stesso pacchetto e stessa chiave: aggiornamento in
loco, dati conservati. In Impostazioni › About restano il banner e il pulsante
per riaprire il dialog; «Remind me later» salva `dismissed_version` e tace fino
alla release successiva.

## APK debug: perché è un asset della release

`release.yml` ricostruisce l'APK debug con `-PapplicationId=com.lastwave.app.debug`
e lo ri-firma con `DEBUG_KEYSTORE_BASE64`, esattamente come
`build-debug-apk.yml` (AGP 9 firma la variante debug con una chiave propria,
quindi la ri-firma è obbligatoria). Senza questo asset il telefono non avrebbe
nulla da installare: gli altri APK della release sono un'altra app.
