# MG4 ADB

<p align="center"><img src="docs/hero.png" alt="MG4 ADB per l'infotainment MG4, tema notte e giorno (simulazione) · MG4 ADB for the MG4 infotainment, night and day theme (mock-up)" width="100%"></p>

<p align="center">
<b>Accendi e spegni l'ADB dell'infotainment MG4, via USB e via Wi-Fi: SWI68, SWI69, SWI132, SWI133 e DBI68</b><br>
<i>Turn the MG4 infotainment ADB on and off, over USB and Wi-Fi: SWI68, SWI69, SWI132, SWI133 and DBI68</i>
</p>

<p align="center">
<a href="releases/MG4ADB-0.1.4.apk"><img alt="Scarica / Download 0.1.4" src="https://img.shields.io/badge/Scarica%20%2F%20Download-0.1.4-2ea44f?style=for-the-badge&logo=android&logoColor=white"></a>
<a href="https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT"><img alt="Sostieni il progetto con PayPal · Support the project with PayPal" src="https://img.shields.io/badge/Sostieni%20%2F%20Support-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white"></a>
</p>

<p align="center">
🇮🇹 <a href="#italiano">Italiano</a> · 🇬🇧 <a href="#english">English</a> ·
<a href="#versioni">Novità</a> / <a href="#changelog">What's new</a>
</p>

> ⚠️ **Compatibilità / Compatibility:** **un unico APK** per **SWI68 SAIC 1.0+**, **SWI69 Color Radio**, **SWI132**,
> **SWI133** e **DBI68** (mercato turco, famiglia SWI68): il software si riconosce da solo · **one APK** for all of them,
> the car software is detected by itself.
> Versione **0.1.4 ALPHA**: studiata sui firmware originali, da provare in auto · version **0.1.4 ALPHA**: built from
> the original firmware, to be tested in the car.

> [!CAUTION]
> **Progetto amatoriale, sperimentale e non ufficiale**: non è affiliato né approvato da MG Motor o SAIC Motor. L'ADB
> dà un accesso completo all'infotainment: usalo **a tuo rischio**, solo se sai cosa stai facendo, e spegnilo quando hai
> finito. Può far decadere la garanzia dell'infotainment; nessuna responsabilità dell'autore per danni o problemi.
>
> **Hobby project, experimental and not official**: not affiliated with or endorsed by MG Motor or SAIC Motor. ADB gives
> full access to the infotainment: use it **at your own risk**, only if you know what you are doing, and turn it off
> when you are done. It may void the infotainment warranty; no liability of the author for damage or problems.

---

## Schermate / Screenshots

<table>
<tr>
<td width="50%" valign="top"><img src="docs/adb-0.1.3-acceso-notte.png" alt="USB e Wi-Fi accesi · USB and Wi-Fi on" width="100%"><br>
<sub><b>Una pagina sola</b>: stato vero di USB e Wi-Fi e l'indirizzo da scrivere sul computer · <i><b>One page</b>: real USB and Wi-Fi status and the address for the computer</i></sub></td>
<td width="50%" valign="top"><img src="docs/adb-0.1.3-avviso-wifi-giorno.png" alt="Avviso prima del Wi-Fi · Warning before Wi-Fi" width="100%"><br>
<sub><b>Avviso</b> prima di accendere il Wi-Fi · <i><b>Warning</b> before turning Wi-Fi on</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/adb-0.1.3-conferma-computer-notte.png" alt="Conferma del computer · Computer confirmation" width="100%"><br>
<sub><b>Conferma del computer</b> con l'impronta della sua chiave · <i><b>Computer confirmation</b> with its key fingerprint</i></sub></td>
<td width="50%" valign="top"><img src="docs/adb-0.1.3-leva-non-in-p-giorno.png" alt="Leva non in P · Lever not in P" width="100%"><br>
<sub><b>Wi-Fi solo in P</b>: con la leva in un'altra posizione non si accende · <i><b>Wi-Fi only in P</b>: with the lever elsewhere it does not turn on</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/adb-0.1.4-officina-spenta-notte.png" alt="Impostazioni, Sistema · Settings, System" width="100%"><br>
<sub><b>Sistema</b>: controlli, modalità officina di tutte le app MG4, Licenza e Disinstalla in rosso · <i><b>System</b>: checks, workshop mode for all MG4 apps, Licence and red Uninstall</i></sub></td>
<td width="50%" valign="top"><img src="docs/adb-0.1.3-licenza-giorno.png" alt="Licenza · Licence" width="100%"><br>
<sub><b>Licenza</b> GNU GPL-3.0 o successive, leggibile anche senza internet · <i><b>Licence</b> GNU GPL-3.0 or later, readable without internet</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/adb-0.1.4-tema-launcher-giorno.png" alt="Aspetto e lingua · Look and language" width="100%"><br>
<sub><b>Aspetto e lingua</b>: il tema segue MG4 Launcher (senza launcher: automatico, chiaro o scuro) e 8 lingue · <i><b>Look and language</b>: the theme follows MG4 Launcher (without it: automatic, light or dark) and 8 languages</i></sub></td>
<td width="50%" valign="top"><img src="docs/adb-0.1.3-icone.png" alt="Icona chiara e scura · Light and dark icon" width="100%"><br>
<sub><b>Icona</b> chiara per il tema giorno e scura per la notte · <i><b>Icon</b>: light for the day theme, dark for the night</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/adb-0.1.4-officina-conferma-giorno.png" alt="Conferma della modalità officina · Workshop mode confirmation" width="100%"><br>
<sub><b>Modalità officina</b>: 1, 3 o 7 giorni, con l'elenco di cosa succede · <i><b>Workshop mode</b>: 1, 3 or 7 days, with the list of what happens</i></sub></td>
<td width="50%" valign="top"><img src="docs/adb-0.1.4-principale-dopo-officina-notte.png" alt="Debug spento per l'officina · Debug turned off for the workshop" width="100%"><br>
<sub><b>Dopo l'officina</b> il debug resta spento: lo riaccendi tu · <i><b>After the workshop</b> debug stays off: you turn it back on</i></sub></td>
</tr>
</table>

<sub>Simulazioni della grafica, valori di esempio · Design mock-ups, example values.</sub>

---

## Italiano

### Cosa fa

MG4 ADB accende e spegne l'**ADB** (Android Debug Bridge) dell'infotainment, lo strumento per collegare un computer
all'auto e installare app, leggere i log o fare prove. È un'unica app per tutti i software e si può comandare anche
dalle impostazioni del launcher MG4.

- **ADB via USB**: un interruttore. Il computer va collegato alla porta USB-C dell'auto con un cavo dati.
- **ADB via Wi-Fi**: un interruttore, porta **5555** (fissa). La schermata mostra l'indirizzo da scrivere sul
  computer, per esempio `adb connect 192.168.1.37:5555`. Si accende **solo con la leva in P**; poi resta acceso finché
  non lo spegni tu, anche dopo un riavvio.
- **Stato sempre vero**: dopo ogni comando MG4 ADB rilegge lo stato dell'auto. Dice «fatto» solo se è cambiato davvero;
  se no lo scrive, rimette tutto com'era e non riprova da sola.
- **Conferma del computer**: la prima volta che colleghi un computer, MG4 ADB mostra la sua impronta e chiede
  «Rifiuta», «Solo questa volta» o «Consenti sempre» (l'infotainment MG4 non ha questa finestra di suo). Compare solo
  con la leva in P.
- **Modalità officina** comune a tutte le app MG4 (Impostazioni → Sistema): quando è attiva MG4 ADB spegne l'ADB via
  USB e via Wi-Fi e alla fine **non lo riaccende da solo**, per sicurezza: lo riaccendi tu quando ti serve.
- **Tema**: con MG4 Launcher installato segue il suo giorno/notte; senza, giorno/notte automatico, chiaro o scuro. **8 lingue**: italiano, inglese, spagnolo, tedesco,
  portoghese, francese, turco e polacco.

### Rischi, spiegati semplici

- **Wi-Fi**: con l'ADB via Wi-Fi acceso, **chiunque sia sulla stessa rete Wi-Fi dell'auto** può provare a entrare
  nell'infotainment. Il computer deve comunque essere confermato sullo schermo la prima volta, ma usalo solo su reti
  di fiducia (casa, il tuo telefono) e spegnilo quando hai finito.
- **USB**: la porta USB-C serve anche a CarPlay e Android Auto con il cavo. Con l'ADB via USB acceso **possono non
  funzionare**; tornano come prima quando lo spegni.
- MG4 ADB **non dà comandi all'auto**: tocca solo l'ADB e la porta USB. Non si apre mai sopra la telecamera.

### Installazione

**Da MG4 Store**: cerca **MG4 ADB** (etichetta ALPHA) e tocca **Installa**.

**Da chiavetta USB**
1. Scarica l'APK con il pulsante in alto e copialo su una chiavetta **FAT32** o **exFAT**.
2. Nell'auto apri un file manager e tocca l'APK.
3. Se Android lo chiede, attiva **Consenti da questa fonte**, torna indietro e tocca **Installa**.

**Da computer, con [adb](https://developer.android.com/tools/releases/platform-tools)**

```bash
adb install -r -f MG4ADB-0.1.4.apk
```

L'APK è firmato con la chiave di piattaforma e gira come utente di sistema: solo così può comandare l'ADB.

### Aggiornamenti

MG4 ADB si aggiorna da sola: in Wi-Fi le nuove versioni si scaricano e si installano da sole; con la connessione dati
dell'auto prima chiede l'ok, dicendo quanti MB servono. Si aggiorna anche da **MG4 Store**. Dopo un aggiornamento USB
e Wi-Fi tornano come li avevi lasciati.

### Togliere l'app

Usa **Impostazioni → Sistema → Disinstalla** (pulsante rosso): MG4 ADB prima spegne USB e Wi-Fi, rimette la porta USB
com'era, dimentica i computer autorizzati e solo dopo si disinstalla. Se la togli in un altro modo (per esempio con
`adb uninstall`) non ha il tempo di spegnere niente: spegni prima i due interruttori.

### Segnalare un problema

Tocca **Impostazioni → Sistema → Invia ora** (nei log mai l'indirizzo IP né il nome della rete), poi apri una
[segnalazione](https://github.com/ernestomicco2026-cell/MG4-ADB/issues) o scrivi nel gruppo Telegram, dicendo il
software dell'auto (es. SWI68 R69) e cosa è successo.

### Sostieni il progetto

MG4 ADB è e resterà **gratuita**. Se ti è utile puoi lasciare un'offerta **volontaria**, senza importo minimo: anche
**2 €** sono un aiuto prezioso. Lo sono anche una stella al repository o una segnalazione. Grazie!

[![Offrimi un caffè con PayPal](https://img.shields.io/badge/Offrimi%20un%20caff%C3%A8-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Versioni

#### 0.1.4
- Officina comune: in modalità officina il debug USB e Wi-Fi si spegne e non si riaccende da solo.
- Tema: segue MG4 Launcher quando è installato.

Versioni precedenti: [`CHANGELOG.md`](CHANGELOG.md).

---

## English

### Features

MG4 ADB turns the infotainment **ADB** (Android Debug Bridge) on and off: the tool to connect a computer to the car to
install apps, read logs or run tests. One app for every software, and it can also be controlled from the MG4 launcher
settings.

- **ADB over USB**: one switch. Connect the computer to the car's USB-C port with a data cable.
- **ADB over Wi-Fi**: one switch, port **5555** (fixed). The screen shows the address for the computer, e.g.
  `adb connect 192.168.1.37:5555`. It turns on **only with the lever in P**, then stays on until you turn it off, even
  after a restart.
- **Always the real status**: after each command MG4 ADB reads the car status again. It says "done" only if it really
  changed; otherwise it says so, puts everything back and does not retry by itself.
- **Computer confirmation**: the first time you connect a computer, MG4 ADB shows its fingerprint and asks «Deny»,
  «Just this once» or «Always allow» (the MG4 infotainment has no such window of its own). Only with the lever in P.
- **Workshop mode** shared by all MG4 apps (Settings → System): while it is on MG4 ADB turns ADB over USB and Wi-Fi
  off and at the end it **does not turn it back on by itself**, for safety: you turn it back on when you need it.
- **Theme**: with MG4 Launcher installed it follows its day/night; without it, automatic day/night, light or dark. **8 languages**: Italian, English, Spanish, German,
  Portuguese, French, Turkish and Polish.

### Risks, in plain words

- **Wi-Fi**: with ADB over Wi-Fi on, **anyone on the car's Wi-Fi network** can try to get into the infotainment. The
  computer must still be confirmed on the screen the first time, but use it only on trusted networks (home, your
  phone) and turn it off when you are done.
- **USB**: the USB-C port is also used by wired CarPlay and Android Auto. With ADB over USB on they **may not work**;
  they come back when you turn it off.
- MG4 ADB **sends no commands to the car**: it only touches ADB and the USB port. It never opens over the camera.

### Installation

**From MG4 Store**: look for **MG4 ADB** (ALPHA label) and tap **Install**.

**From a USB stick**
1. Download the APK with the button at the top and copy it to a **FAT32** or **exFAT** stick.
2. In the car, open a file manager and tap the APK.
3. If Android asks, enable **Allow from this source**, go back and tap **Install**.

**From a computer, with [adb](https://developer.android.com/tools/releases/platform-tools)**

```bash
adb install -r -f MG4ADB-0.1.4.apk
```

The APK is signed with the platform key and runs as the system user: that is the only way to control ADB.

### Updates

MG4 ADB updates itself: on Wi-Fi new versions download and install by themselves; on the car's data connection it asks
first, with the size in MB. It also updates from **MG4 Store**. After an update USB and Wi-Fi go back to how you left
them.

### Removing the app

Use **Settings → System → Uninstall** (red button): MG4 ADB first turns USB and Wi-Fi off, puts the USB port back,
forgets the allowed computers and only then uninstalls. If you remove it another way (e.g. `adb uninstall`) it has no
time to turn anything off: switch both off first.

### Reporting a problem

Tap **Settings → System → Send now** (logs never contain the IP address or the network name), then open an
[issue](https://github.com/ernestomicco2026-cell/MG4-ADB/issues) or write in the Telegram group with the car software
(e.g. SWI68 R69) and what happened.

### Support the project

MG4 ADB is and will stay **free**. If it is useful to you, you can leave a **voluntary** donation, with no minimum
amount: even **€2** is a great help. So is a star on the repository or a bug report. Thank you!

[![Buy me a coffee with PayPal](https://img.shields.io/badge/Buy%20me%20a%20coffee-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Changelog

#### 0.1.4
- Shared workshop mode: in workshop mode USB and Wi-Fi debugging turns off and does not turn back on by itself.
- Theme: follows MG4 Launcher when it is installed.

Earlier versions: [`CHANGELOG.md`](CHANGELOG.md).

---

## Ringraziamenti / Thanks

- **[lkernan](https://github.com/lkernan)**: l'idea viene da [ADBUtil](https://github.com/lkernan/ADBUtil) (licenza
  MIT), provata su MG4 dal 2022 al 2025; MG4 ADB è scritta da zero · the idea comes from ADBUtil (MIT licence), tested
  on MG4 from 2022 to 2025; MG4 ADB is written from scratch. Testo della licenza · licence text:
  [`licenses/ADBUtil-MIT.txt`](licenses/ADBUtil-MIT.txt).
- **Tutti gli utenti** che mandano log e segnalazioni · **All the users** who send logs and reports.

## Licenza / License

**IT:** MG4 ADB è software libero: il codice di questo repository è pubblicato con licenza [GNU GPL-3.0 o successive (GPL-3.0-or-later)](LICENSE). Puoi usarlo, studiarlo, modificarlo e ridistribuirlo, a condizione di mantenere la stessa licenza, i crediti e il codice sorgente pubblico. È fornito senza alcuna garanzia. Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi. Marchi, loghi, file e materiali di terzi (compresi quelli di MG e SAIC) restano dei rispettivi proprietari. ADBUtil resta con licenza MIT.

**EN:** MG4 ADB is free software: the code in this repository is released under the [GNU GPL-3.0 or later (GPL-3.0-or-later)](LICENSE) license. You may use, study, modify and redistribute it, provided you keep the same license, the credits and the source code public. It comes with no warranty. Copyright © 2026 ernestomicco2026-cell and the authors of the contributions. Third-party trademarks, logos, files and materials (including those of MG and SAIC) belong to their owners. ADBUtil remains under the MIT license.
