# MG4 ADB — versioni / changelog

[Italiano](#italiano) · [English](#english)

## Italiano

#### 0.1.2
- Leva del cambio: il registro riporta sempre il valore ricevuto dall'auto, compresa la risposta vuota.
- Leva del cambio: prima della marcia si leggono accensione e stato READY; con l'auto spenta o il servizio non pronto la lettura risulta «non disponibile».
- Leva del cambio: i codici diversi da P, R, N e D non sono considerati validi e l'ADB via Wi-Fi resta spento.
- Controllo funzioni: con l'auto spenta la verifica del Wi-Fi non segnala più un errore.

#### 0.1.1
- Controllo funzioni: la verifica del collegamento con il launcher ora dà l'esito corretto.
- Registro: le richieste rifiutate indicano quale app le ha inviate.

#### 0.1.0
- Prima versione (ALPHA): ADB via USB e via Wi-Fi con un interruttore, stato riletto dopo ogni comando, avviso prima
  di accendere, Wi-Fi solo con la leva in P, conferma del computer sullo schermo, porta modificabile.
- Servizio per il launcher MG4, protetto: lo possono usare solo le app MG4.
- Impostazioni come il launcher MG4, Disinstalla rosso che prima spegne tutto, controllo funzioni, log, aggiornamenti
  da soli in Wi-Fi, 8 lingue.

## English

#### 0.1.2
- Gear lever: the log always shows the value received from the car, including an empty reply.
- Gear lever: ignition and READY state are read before the gear; with the car off or the service not ready the reading is "not available".
- Gear lever: codes other than P, R, N and D are not considered valid and ADB over Wi-Fi stays off.
- Function check: with the car off the Wi-Fi check no longer reports an error.

#### 0.1.1
- Function check: the launcher connection check now reports the correct result.
- Log: rejected requests show which app sent them.

#### 0.1.0
- First version (ALPHA): ADB over USB and Wi-Fi with one switch, status read again after each command, warning before
  turning on, Wi-Fi only with the lever in P, computer confirmation on the screen, changeable port.
- Service for the MG4 launcher, protected: only MG4 apps can use it.
- Settings like the MG4 launcher, red Uninstall that first turns everything off, function check, logs, automatic
  updates on Wi-Fi, 8 languages.
