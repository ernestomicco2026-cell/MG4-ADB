# MG4 ADB · servizio per il launcher (API)

Questo file è per la chat che sviluppa la voce **«Debug ADB»** nelle impostazioni del launcher MG4 (sezione Sistema).
Il launcher non tocca mai le proprietà dell'auto: chiede tutto a MG4 ADB tramite un servizio legato.

## Chi può usarlo

- Pacchetto: `com.mg4.adb` · azione: `com.mg4.adb.CONTROLLO`
- Permesso: `com.mg4.adb.permission.CONTROLLO`, **protectionLevel signature**. Lo ottengono solo le app firmate con
  la stessa chiave di piattaforma delle app MG4. Il launcher deve dichiararlo:
  ```xml
  <uses-permission android:name="com.mg4.adb.permission.CONTROLLO" />
  ```
- Il controllo si fa due volte: sul `bindService` (permesso del servizio) e a ogni chiamata
  (`checkPermission(permesso, pid, uid)` del chiamante; dalla 0.1.1 è ammessa anche l'app stessa). Un'app non firmata
  riceve `SecurityException` e nel log di MG4 ADB compare
  `servizio: chiamata rifiutata · uid … · <pacchetto> · serve com.mg4.adb.permission.CONTROLLO`.
- Il launcher 1.4.2 (`svc/AdbClient.java`) segue già questo protocollo e non deve cambiare: nei log della 0.1.0 le sue
  chiamate risultano riuscite («chi servizio com.mg4.launcher»).
- Se MG4 ADB non è installata, `bindService` restituisce `false`: la voce nel launcher mostra «Installa MG4 ADB dallo
  Store» e non fa altro.

## Interfaccia

File AIDL da copiare nel launcher (`aidl/com/mg4/adb/IControllo.aidl`), oppure le chiamate a mano con lo stesso
descrittore e gli stessi codici (`FIRST_CALL_TRANSACTION` + 0…3):

```aidl
package com.mg4.adb;

interface IControllo {
    Bundle stato();                          // 1
    Bundle usb(boolean acceso);              // 2
    Bundle wifi(boolean acceso, int porta);  // 3   dalla 0.1.3 la porta è sempre 5555 (quella passata si ignora)
    Bundle spegniTutto();                    // 4
}
```

Il launcher MG4 si compila senza Gradle e senza aidl: va bene anche la chiamata a mano (come `Rpc.java` delle app MG4):

```java
Parcel d = Parcel.obtain(), r = Parcel.obtain();
try {
    d.writeInterfaceToken("com.mg4.adb.IControllo");
    d.writeInt(1);          // wifi(acceso = true, …)
    d.writeInt(0);          // porta: si ignora, dalla 0.1.3 è sempre 5555
    binder.transact(IBinder.FIRST_CALL_TRANSACTION + 2, d, r, 0);
    r.readException();
    Bundle esito = r.readInt() != 0 ? Bundle.CREATOR.createFromParcel(r) : null;
} finally { d.recycle(); r.recycle(); }
```

**Le chiamate 2, 3 e 4 aspettano la rilettura dello stato (fino a circa 6-8 s): vanno fatte da un thread di lavoro,
mai dal thread principale del launcher.**

## Contenuto del Bundle

| Chiave | Tipo | Significato |
|---|---|---|
| `usb` | boolean | ADB via USB acceso **davvero** (sys.usb.state contiene adb e adbd è in esecuzione) |
| `wifi` | boolean | ADB via Wi-Fi acceso davvero (adbd in ascolto sulla porta) |
| `porta` | int | porta in uso (5555; se spento 5555) |
| `ip` | String | indirizzo IP dell'auto sulla rete Wi-Fi o del suo hotspot, `""` se manca. **Solo per lo schermo: mai nei log** |
| `hotspot` | boolean | l'IP è quello dell'hotspot dell'auto |
| `usbDisponibile` / `wifiDisponibile` | boolean | la voce esiste su questo software (se `false` nel launcher va nascosta) |
| `occupato` | boolean | MG4 ADB sta già eseguendo un comando |
| `versione` | String | versione di MG4 ADB |
| `esito` | String | solo per 2-4: `ok`, `non_cambiato`, `rifiutato`, `occupato`, `errore`, `non_disponibile` |
| `motivo` | String | solo per 2-4: motivo in italiano (per il log del launcher) |
| `messaggio` | String | solo per 2-4: testo già tradotto nella lingua scelta in MG4 ADB, da mostrare così |

`esito = ok` vuol dire **stato riletto e cambiato**. Con `non_cambiato` MG4 ADB ha già rimesso tutto com'era: il
launcher mostra `messaggio` e non riprova da solo (niente tentativi a raffica).

## Regole che valgono anche dal launcher

- **Wi-Fi**: si accende solo con la leva in P letta. Leva non letta o non in P → `rifiutato`. Poi resta acceso finché
  l'utente non lo spegne (anche dopo un riavvio).
- **Prima di accendere** il launcher mostra lo stesso avviso di MG4 ADB, con il pulsante «Accendi»:
  - Wi-Fi: testo `d_wifi_text` di MG4 ADB («Chi è sulla stessa rete Wi-Fi può entrare nell'infotainment: usalo solo su
    reti di fiducia. Resta acceso finché non lo spegni tu, anche dopo un riavvio.», 8 lingue in `MG4ADB/i18n.py`);
  - USB: testo `d_usb_text` (CarPlay e Android Auto via cavo possono non funzionare).
  Il servizio non può sapere se l'avviso è stato mostrato: è responsabilità del launcher. Spegnere non chiede niente.
- La scelta dell'utente è una sola: se la cambia il launcher, MG4 ADB la mostra uguale e la rimette dopo un
  aggiornamento o un riavvio.
- La conferma del computer (impronta RSA) la mostra sempre MG4 ADB, non il launcher.
- `spegniTutto()` spegne Wi-Fi e USB e rimette porta USB, porta OTG, AllGo e `adb_enabled` come in origine. Serve anche
  allo **Store** prima di disinstallare `com.mg4.adb`: una disinstallazione dall'esterno non lascia a MG4 ADB il tempo
  di spegnere niente.

## Voce consigliata nel launcher (Sistema → «Debug ADB»)

Righe: «ADB via USB» (interruttore), «ADB via Wi-Fi» (interruttore, sotto: `ip:porta` e «adb connect …»), «Apri MG4 ADB»
(computer autorizzati). Rilettura con `stato()` all'apertura della pagina e ogni 2-3 s mentre è aperta. Log del
launcher: `adb.launcher: <usb|wifi> <acceso|spento> · esito <esito> · <motivo>` (mai l'IP).
