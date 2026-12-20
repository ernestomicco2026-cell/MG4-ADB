# MG4 ADB

<!-- AVVISO-INIZIO (nota temporanea, da rimuovere entro il 2026-12-30) -->
> **Due parole da chi fa queste app** 🙂
>
> Queste app MG4 le faccio nel tempo libero, per passione e senza guadagnarci niente: non sono un programmatore di mestiere, e anzi ci metto anche dei soldi miei. In queste settimane ci ho messo tante ore, tolte al riposo e alle mie cose.
>
> Un chiarimento sul codice, perché voglio essere trasparente. Una parte legata all'avvio del launcher era partita dal progetto di Skittle (MG4Dash): l'avevo riadattata, ma veniva dal suo. Lavorando con l'AI mi sono fidato in buona fede e non me ne sono accorto. È stato un mio errore e mi sono scusato con lui. Skittle è stato corretto e disponibile: appena me l'ha fatto notare ho tolto e riscritto quella parte, e ho messo tutte le app sotto licenza GPL-3.0 con il suo credito, d'accordo con lui. Una cosa ci tengo a dirla: lui non mi ha mai attaccato. Le accuse sono arrivate da qualche utente, ed è soprattutto questo che mi ha amareggiato.
>
> Quel codice era nel launcher, dalle versioni di fine ottobre (SWI68 0.9.6, SWI69 0.3.9, SWI132 0.2.6, SWI133 0.2.6) fino alle ultime prima dell'aggiornamento della licenza (SWI68 1.4.5, SWI69 0.7.5, SWI132 0.6.5, SWI133 0.6.4). Nelle versioni attuali non c'è più: SWI68 2.0.0 e SWI69/SWI132/SWI133 1.0.0. Chi è aggiornato è a posto.
>
> Dietro queste app ci sono io e basta, non un'azienda. Quando sbaglio lo ammetto e correggo subito, come ho fatto stavolta. Vado avanti volentieri, perché ci tengo. Le app restano gratuite e libere (GPL-3.0), e nessuno è obbligato a usarle: chi le installa lo fa a proprio rischio. Grazie di cuore a chi capisce com'è nata questa cosa.
>
> ---
>
> **A word from the person behind these apps** 🙂
>
> I make these MG4 apps in my free time, out of passion and without earning anything from it: I'm not a professional developer, and I actually spend my own money on it. These past weeks I've put in a lot of hours, taken from my rest and my own things.
>
> A note about the code, because I want to be transparent. A part tied to the launcher's startup had come from Skittle's project (MG4Dash): I had reworked it, but it came from his. Working with AI I trusted it in good faith and didn't notice. It was my mistake, and I apologised to him. Skittle was fair and helpful: as soon as he pointed it out, I removed and rewrote that part, and I moved all the apps to the GPL-3.0 licence with credit to him, in agreement with him. One thing I want to make clear: he never attacked me. The accusations came from a few users, and that's mostly what upset me.
>
> That code was in the launcher, from the late-October versions (SWI68 0.9.6, SWI69 0.3.9, SWI132 0.2.6, SWI133 0.2.6) up to the last ones before the licence update (SWI68 1.4.5, SWI69 0.7.5, SWI132 0.6.5, SWI133 0.6.4). It's no longer in the current versions: SWI68 2.0.0 and SWI69/SWI132/SWI133 1.0.0. If you're updated, you're fine.
>
> Behind these apps there's just me, not a company. When I make a mistake I admit it and fix it right away, as I did this time. I'll keep going gladly, because I care about it. The apps stay free and open (GPL-3.0), and no one is required to use them: anyone who installs them does so at their own risk. Thank you to everyone who understands the spirit of this.
<!-- AVVISO-FINE -->

<p align="center"><img src="docs/hero.png" alt="MG4 ADB per l'infotainment MG4, tema notte e giorno (dati di prova) · MG4 ADB for the MG4 infotainment, night and day theme (test data)" width="100%"></p>

<p align="center">
<b>Accendi e spegni l'ADB dell'infotainment MG4, via USB e via Wi-Fi: SWI68, SWI69, SWI132, SWI133 e DBI68</b><br>
<i>Turn the MG4 infotainment ADB on and off, over USB and Wi-Fi: SWI68, SWI69, SWI132, SWI133 and DBI68</i>
</p>

<p align="center">
<a href="releases/MG4ADB-0.1.3.apk"><img alt="Scarica / Download 0.1.3" src="https://img.shields.io/badge/Scarica%20%2F%20Download-0.1.3-2ea44f?style=for-the-badge&logo=android&logoColor=white"></a>
<a href="https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT"><img alt="Sostieni il progetto con PayPal · Support the project with PayPal" src="https://img.shields.io/badge/Sostieni%20%2F%20Support-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white"></a>
</p>

<p align="center">
🇮🇹 <a href="#italiano">Italiano</a> · 🇬🇧 <a href="#english">English</a> ·
<a href="#versioni">Versioni</a> / <a href="#changelog">Changelog</a>
</p>

> ⚠️ **Compatibilità / Compatibility:** **un unico APK** per **SWI68 SAIC 1.0+**, **SWI69 Color Radio**, **SWI132**,
> **SWI133** e **DBI68** (mercato turco, famiglia SWI68): il software si riconosce da solo · **one APK** for all of them,
> the car software is detected by itself.
> Versione **0.1.3 ALPHA**: studiata sui firmware originali, da provare in auto · version **0.1.3 ALPHA**: built from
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
<td width="50%" valign="top"><img src="docs/1-schermata-notte.png" alt="Schermata" width="100%"><br>
<sub><b>Una pagina sola</b>: stato vero di USB e Wi-Fi, i due interruttori, indirizzo e porta da scrivere sul computer · <i><b>One page</b>: real USB and Wi-Fi status, two switches, address and port for the computer</i></sub></td>
<td width="50%" valign="top"><img src="docs/2-avviso-wifi-giorno.png" alt="Avviso Wi-Fi" width="100%"><br>
<sub><b>Avviso</b> prima di accendere il Wi-Fi, con «Accendi» · <i><b>Warning</b> before turning Wi-Fi on, with «Turn on»</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/6-conferma-computer-notte.png" alt="Conferma del computer" width="100%"><br>
<sub><b>Conferma del computer</b> con l'impronta della sua chiave (impronta d'esempio) · <i><b>Computer confirmation</b> with its key fingerprint (sample)</i></sub></td>
<td width="50%" valign="top"><img src="docs/3-impostazioni-sistema-giorno.png" alt="Impostazioni" width="100%"><br>
<sub><b>Impostazioni</b> come il launcher MG4: Aspetto e lingua, Sistema, Licenza, Disinstalla in rosso · <i><b>Settings</b> like the MG4 launcher, with Licence</i></sub></td>
</tr>
</table>

---

## Italiano

### Cosa fa

MG4 ADB accende e spegne l'**ADB** (Android Debug Bridge) dell'infotainment, lo strumento per collegare un computer
all'auto e installare app, leggere i log o fare prove. È un'unica app per tutti i software e si può comandare anche
dalle impostazioni del launcher MG4.

- **ADB via USB**: un interruttore. Il computer va collegato alla porta USB-C dell'auto con un cavo dati.
- **ADB via Wi-Fi**: un interruttore, porta **5555** (fissa). La schermata mostra l'indirizzo da
  scrivere sul computer, per esempio `adb connect 192.168.1.37:5555`. Si accende **solo con la leva in P**; poi resta
  acceso finché non lo spegni tu, anche dopo un riavvio.
- **Stato sempre vero**: dopo ogni comando MG4 ADB rilegge lo stato dell'auto. Dice «fatto» solo se è cambiato davvero;
  se no lo scrive, rimette tutto com'era e non riprova da sola.
- **Conferma del computer**: la prima volta che colleghi un computer, MG4 ADB mostra la sua impronta e chiede
  «Rifiuta», «Solo questa volta» o «Consenti sempre» (l'infotainment MG4 non ha questa finestra di suo). Compare solo
  con la leva in P.
- **Tema** giorno/notte come il launcher, oppure Chiaro o Scuro. **8 lingue**: italiano, inglese, spagnolo, tedesco,
  portoghese, francese, turco e polacco.

### Rischi, spiegati semplici

- **Wi-Fi**: con l'ADB via Wi-Fi acceso, **chiunque sia sulla stessa rete Wi-Fi dell'auto** può provare a entrare
  nell'infotainment. Il computer deve comunque essere confermato sullo schermo la prima volta, ma usalo solo su reti
  di fiducia (casa, il tuo telefono) e spegnilo quando hai finito.
- **USB**: la porta USB-C serve anche a CarPlay e Android Auto con il cavo. Con l'ADB via USB acceso **possono non
  funzionare**; tornano come prima quando lo spegni.
- MG4 ADB **non dà comandi all'auto**: tocca solo l'ADB e la porta USB. Non si apre mai sopra la telecamera.

### Disinstallare

Usa **Impostazioni → Sistema → Disinstalla** (pulsante rosso): MG4 ADB prima spegne USB e Wi-Fi, rimette la porta USB
com'era, dimentica i computer autorizzati e solo dopo si disinstalla. Se la togli in un altro modo (per esempio con
`adb uninstall`) non ha il tempo di spegnere niente: spegni prima i due interruttori.

### Installazione

MG4 ADB si trova nello **Store** MG4 (etichetta ALPHA). Oppure:

```bash
adb install -r -f MG4ADB-0.1.3.apk
```

L'APK è firmato con la chiave di piattaforma e gira come utente di sistema: solo così può comandare l'ADB.

### Aggiornamenti

In Wi-Fi le nuove versioni si scaricano e si installano da sole; con la connessione dati dell'auto prima chiede l'ok,
dicendo quanti MB servono. Dopo un aggiornamento USB e Wi-Fi tornano come li avevi lasciati.

### Segnalare un problema

Impostazioni → Sistema → **Invia ora** (nei log mai l'indirizzo IP né il nome della rete). Poi scrivi nel gruppo
Telegram, dicendo il software dell'auto (es. SWI68 R69) e cosa è successo.

### Crediti

L'idea viene da **[ADBUtil](https://github.com/lkernan/ADBUtil)** di **lkernan** (licenza MIT), provata su MG4 dal
2022 al 2025. MG4 ADB è scritta da zero, nello stile delle app MG4.
Il testo della sua licenza è in [`licenses/ADBUtil-MIT.txt`](licenses/ADBUtil-MIT.txt).

### Sostieni il progetto

MG4 ADB è e resterà **gratuita**. Se ti è utile e ti va di contribuire alle ore passate a svilupparla e provarla in
auto, puoi lasciare un'offerta: è del tutto **volontaria** e **non c'è un importo minimo**, puoi donare quello che
vuoi. Anche una stella al repository o una segnalazione di un problema sono un aiuto prezioso. Grazie!

Anche solo **2 €** sono un aiuto prezioso per continuare a sviluppare e provare in auto le nuove versioni.

[![Offrimi un caffè con PayPal](https://img.shields.io/badge/Offrimi%20un%20caff%C3%A8-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Versioni

#### 0.1.3
- ADB via Wi-Fi: la porta è sempre 5555; una porta scelta in precedenza viene riportata a 5555.
- Conferma del computer: quando l'ADB si spegne il registro indica «ascolto fermato» invece di un errore.
- Schermata: X e ingranaggio con lo stesso disegno, la stessa misura e la stessa posizione delle altre app MG4.
- Licenza: nuova voce in Impostazioni → Sistema con la licenza GNU GPL-3.0 o successive, leggibile anche senza internet.
- Icona: versione chiara per il tema giorno, usata da launcher, Store e Task Manager.

Le versioni precedenti sono in [`CHANGELOG.md`](CHANGELOG.md).

---

## English

### Features

MG4 ADB turns the infotainment **ADB** (Android Debug Bridge) on and off: the tool to connect a computer to the car to
install apps, read logs or run tests. One app for every software, and it can also be controlled from the MG4 launcher
settings.

- **ADB over USB**: one switch. Connect the computer to the car's USB-C port with a data cable.
- **ADB over Wi-Fi**: one switch, port **5555** (fixed). The screen shows the address for the
  computer, e.g. `adb connect 192.168.1.37:5555`. It turns on **only with the lever in P**, then stays on until you
  turn it off, even after a restart.
- **Always the real status**: after each command MG4 ADB reads the car status again. It says "done" only if it really
  changed; otherwise it says so, puts everything back and does not retry by itself.
- **Computer confirmation**: the first time you connect a computer, MG4 ADB shows its fingerprint and asks «Deny»,
  «Just this once» or «Always allow» (the MG4 infotainment has no such window of its own). Only with the lever in P.
- Day/night **theme** like the launcher, or Light/Dark. **8 languages**.

### Risks, in plain words

- **Wi-Fi**: with ADB over Wi-Fi on, **anyone on the car's Wi-Fi network** can try to get into the infotainment. The
  computer must still be confirmed on the screen the first time, but use it only on trusted networks and turn it off
  when you are done.
- **USB**: the USB-C port is also used by wired CarPlay and Android Auto. With ADB over USB on they **may not work**;
  they come back when you turn it off.
- MG4 ADB **sends no commands to the car**: it only touches ADB and the USB port. It never opens over the camera.

### Uninstalling

Use **Settings → System → Uninstall** (red button): MG4 ADB first turns USB and Wi-Fi off, puts the USB port back,
forgets the allowed computers and only then uninstalls. If you remove it another way (e.g. `adb uninstall`) it has no
time to turn anything off: switch both off first.

### Installation

MG4 ADB is in the MG4 **Store** (ALPHA label), or: `adb install -r -f MG4ADB-0.1.3.apk`. The APK is signed with the
platform key and runs as the system user: that is the only way to control ADB.

### Updates

On Wi-Fi new versions download and install by themselves; on the car's data connection it asks first, with the size in
MB. After an update USB and Wi-Fi go back to how you left them.

### Reporting a problem

Settings → System → **Send now** (logs never contain the IP address or the network name). Then write in the Telegram
group with the car software (e.g. SWI68 R69) and what happened.

### Credits

The idea comes from **[ADBUtil](https://github.com/lkernan/ADBUtil)** by **lkernan** (MIT licence), tested on MG4 from
2022 to 2025. MG4 ADB is written from scratch, in the style of the MG4 apps.
The text of its licence is in [`licenses/ADBUtil-MIT.txt`](licenses/ADBUtil-MIT.txt).

### Support the project

MG4 ADB is and will stay **free**. If it is useful to you and you would like to support the hours spent developing and
testing it in the car, you can leave a donation: it is completely **voluntary** and **there is no minimum amount**,
give whatever you like. A star on the repository or a bug report also help a lot. Thank you!

Even just **€2** is a great help to keep developing and testing new versions in the car.

[![Buy me a coffee with PayPal](https://img.shields.io/badge/Buy%20me%20a%20coffee-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Changelog

#### 0.1.3
- ADB over Wi-Fi: the port is always 5555; a port chosen before is set back to 5555.
- Computer confirmation: when ADB turns off the log shows "listening stopped" instead of an error.
- Screen: X and gear with the same drawing, size and position as the other MG4 apps.
- Licence: new item in Settings → System with the GNU GPL-3.0 or later licence, readable without internet.
- Icon: light version for the day theme, used by the launcher, the Store and the Task Manager.

Earlier versions are in [`CHANGELOG.md`](CHANGELOG.md).

---

## Licenza / License

**IT:** MG4 ADB è software libero: il codice di questo repository è pubblicato con licenza [GNU GPL-3.0 o successive (GPL-3.0-or-later)](LICENSE). Puoi usarlo, studiarlo, modificarlo e ridistribuirlo, a condizione di mantenere la stessa licenza, i crediti e il codice sorgente pubblico. È fornito senza alcuna garanzia. Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi. Marchi, loghi, file e materiali di terzi (compresi quelli di MG e SAIC) restano dei rispettivi proprietari. ADBUtil resta con licenza MIT.

**EN:** MG4 ADB is free software: the code in this repository is released under the [GNU GPL-3.0 or later (GPL-3.0-or-later)](LICENSE) license. You may use, study, modify and redistribute it, provided you keep the same license, the credits and the source code public. It comes with no warranty. Copyright © 2026 ernestomicco2026-cell and the authors of the contributions. Third-party trademarks, logos, files and materials (including those of MG and SAIC) belong to their owners. ADBUtil remains under the MIT license.
