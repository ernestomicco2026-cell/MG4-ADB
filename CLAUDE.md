# MG4 ADB — regole del progetto

## Che cos'è
- Un'**unica app** (`com.mg4.adb`) per SWI68, SWI69, SWI132, SWI133 e DBI68 (famiglia SWI68, `Model.java` come MG4
  Energia) che accende e spegne l'ADB dell'auto via USB e via Wi-Fi. Gira come **utente di sistema**
  (`android:sharedUserId="android.uid.system"`, firma di piattaforma `keys/platform.p12`, esclusa da git: si prende da `ProgettiMG4/Launcher/SWI68/Occorrente/segreti/`): senza, non può scrivere le
  proprietà USB né riavviare adbd.
- Idea da ADBUtil di lkernan (MIT): codice scritto da zero, crediti nel README.
- Repository **pubblico** `ernestomicco2026-cell/MG4-ADB`. Nello Store con l'etichetta **ALPHA**.

## File principali (MG4ADB/app/java/com/mg4/adb)
| File | Cosa fa |
|---|---|
| `Adb.java` | comandi USB/Wi-Fi (Wi-Fi sempre sulla porta 5555 dalla 0.1.3), un solo comando alla volta, rilettura dopo 1,5 + 1,5 s, ripristino dei valori originali |
| `Prop.java` | proprietà di sistema, Settings.Global, controllo SELinux «si può scrivere?» senza scrivere, porte in ascolto |
| `Marcia.java` | leva (SAIC IVehicleConditionService 5 su SWI68/133, prima accensione 4 e READY 8; caradapter ICarStateService 5 dopo isReady 3 su SWI69/132; 1 = P, codici 1–4); auto spenta o servizio non pronto = «non disponibile» |
| `Chiavi.java` | conferma del computer: legge «Received public key» di UsbDebuggingManager, finestra propria, IUsbManager.allowUsbDebugging |
| `AdbService.java` | servizio per il launcher (permesso di firma `com.mg4.adb.permission.CONTROLLO`), ripristino all'avvio, ascolto chiavi |
| `BootReceiver.java`, `Lavoro.java` | avvio e aggiornamento: rimette lo stato scelto; lavoro ogni 6 ore (aggiornamenti, verifica); allarme di fine officina |
| `Officina.java` | officina comune (0.1.4): Settings.Global `mg4_officina_fino`/`mg4_officina_da`, osservatore, allarme a fine; all'accensione spegne USB e Wi-Fi e toglie la scelta salvata, alla fine NON riaccende |
| `Verifiche.java` | controllo funzioni (solo letture): verifica.proprieta/usb/wifi/servizio/chiavi/rete/tasti/licenza/icone |
| `LicenzaTesto.java` | testo completo della licenza (assets LICENSE e licenses/), scorrevole, X piccola |
| `AdbView.java`, `AdbActivity.java` | schermata 1920×720 e impostazioni sul modello del launcher |
| `Updater.java`, `Rete.java`, `ReteJob.java` | aggiornamenti (repo privato → catalogo pubblico dello Store, voce `adb`), Wi-Fi da soli, dati con l'ok |
| `LogSend.java`, `Store.java` | log nel ponte (`ADB-<modello>/<id>/<data>/`), preferenze e registro |
| `Tema.java`, `L.java`, `Ui.java`, `Model.java`, `Rpc.java`, `ServiceLink.java` | copiati da MG4 Energia; dalla 0.1.4 `Tema` segue Settings.Global `mg4_tema` di MG4 Launcher (preferenze in memoria DE) |

## Regole
- Rispondere in italiano, semplice. Se manca qualcosa ci si ferma e si chiede a Ernesto.
- Niente su GitHub senza l'ok di Ernesto (anche la creazione del repository). Commit `Aggiornamento`, autore
  `ernestomicco2026-cell <ernesto.micco@gmail.com>`. Release dall'azione quando si pubblica `releases/latest.json`.
- Chiavi e jar solo in `tools/`, mai stampati né committati. Testi in 8 lingue in `MG4ADB/i18n.py`
  (`python3 i18n.py && python3 controlla-testi.py`). Palette MG4 fissa.
- **Nessuna strada per accendere l'ADB senza l'utente**: la schermata accende solo dopo il tocco e l'avviso; il
  servizio è protetto dal permesso di firma; il ricevitore dell'avvio non è esportato e rimette solo la scelta salvata.
- Durante l'officina comune: niente aggiornamenti; a fine officina il debug resta spento (lo riaccende l'utente).
- Wi-Fi solo con la leva letta e in P (anche dal servizio). Mai «fatto» senza stato riletto; se non cambia si rimette
  com'era. Niente tentativi a raffica.
- Nei log mai l'IP completo (solo «presente») né il nome della rete; mai l'impronta del computer.
- Disinstalla: prima tutto spento e confermato, poi computer dimenticati, poi la disinstallazione.

## Come si compila
`cd MG4ADB && ./build.sh` → `build/MG4ADB-<versione>.apk` (aapt2 → javac → D8 → firma v1+v2). Servono in `tools/`
`log-token.txt` e `log-relay.txt` (da `ProgettiMG4/Launcher/SWI68/Occorrente/segreti/`); android.jar, d8.jar e apksig.jar
li scarica build.sh; build.sh copia anche `LICENSE` e `licenses/` negli assets dell'APK. Prove senza Android (leva,
porta fissa, Chiavi, officina, tema, aggiornamenti saltati, righe SPDX): `./prove/prove.sh` dopo `./build.sh`. Anteprime: banco Robolectric descritto in `ProgettiMG4/ADB/Occorrente/HANDOFF.md`.

## A ogni nuova versione
`version.properties`, `releases/latest.json` (version, apk, size, sha256, notes), changelog IT + EN del README
(solo il numero di versione, niente date). Dalla 0.1.2 niente copioni di MG4 Collaudo.

## README
- Il README resta corto: in "Versioni" e "Changelog" c'è solo l'ultima versione. A ogni nuova versione la sezione precedente
  si sposta in cima a `CHANGELOG.md` (italiano e inglese), poi si scrive quella nuova.

## Licenza
- Licenza: GNU GPL-3.0 o successive (file `LICENSE`, paragrafo nel README, voce Licenza in Sistema, riga SPDX in cima
  ai file di codice): non toglierli. Il codice sorgente resta pubblico.
