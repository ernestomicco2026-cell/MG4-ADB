#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""Genera app/res/values*/strings.xml di MG4 ADB in 8 lingue (come MG4 Energia e il launcher MG4).

Ogni voce: chiave -> (it, en, es, de, pt, fr, tr, pl). L'inglese è la lingua di riserva (cartella values/).
Uso: python3 i18n.py   (poi ./build.sh per compilare)
"""
import os
import re
import sys

LANGS = ["it", "en", "es", "de", "pt", "fr", "tr", "pl"]

S = {
    "app_name": ("MG4 ADB",) * 8,
    "perm_label": ("Comandare MG4 ADB", "Control MG4 ADB", "Controlar MG4 ADB", "MG4 ADB steuern", "Controlar o MG4 ADB", "Piloter MG4 ADB", "MG4 ADB'yi kontrol et", "Sterowanie MG4 ADB"),
    "perm_desc": ("Accendere e spegnere l'ADB dell'auto tramite MG4 ADB (solo app MG4 firmate)",
                  "Turn the car's ADB on and off through MG4 ADB (signed MG4 apps only)",
                  "Encender y apagar el ADB del coche mediante MG4 ADB (solo apps MG4 firmadas)",
                  "ADB des Autos über MG4 ADB ein- und ausschalten (nur signierte MG4-Apps)",
                  "Ligar e desligar o ADB do carro através do MG4 ADB (só apps MG4 assinadas)",
                  "Activer et désactiver l'ADB de la voiture via MG4 ADB (applis MG4 signées uniquement)",
                  "Aracın ADB'sini MG4 ADB üzerinden açıp kapatma (yalnızca imzalı MG4 uygulamaları)",
                  "Włączanie i wyłączanie ADB auta przez MG4 ADB (tylko podpisane aplikacje MG4)"),
    "s_title": ("Impostazioni", "Settings", "Ajustes", "Einstellungen", "Definições", "Réglages", "Ayarlar", "Ustawienia"),

    # ---- pagina principale
    "m_reading": ("Leggo lo stato…", "Reading the status…", "Leyendo el estado…", "Status wird gelesen…", "A ler o estado…", "Lecture de l'état…", "Durum okunuyor…", "Odczyt stanu…"),
    "m_on": ("Acceso", "On", "Encendido", "Ein", "Ligado", "Activé", "Açık", "Włączone"),
    "m_off": ("Spento", "Off", "Apagado", "Aus", "Desligado", "Désactivé", "Kapalı", "Wyłączone"),
    "m_checking": ("Comando inviato, controllo lo stato…", "Command sent, checking the status…", "Comando enviado, compruebo el estado…", "Befehl gesendet, Status wird geprüft…", "Comando enviado, a verificar o estado…", "Commande envoyée, vérification de l'état…", "Komut gönderildi, durum kontrol ediliyor…", "Polecenie wysłane, sprawdzam stan…"),
    "m_usb_title": ("ADB via USB", "ADB over USB", "ADB por USB", "ADB über USB", "ADB por USB", "ADB par USB", "USB üzerinden ADB", "ADB przez USB"),
    "m_wifi_title": ("ADB via Wi-Fi", "ADB over Wi-Fi", "ADB por Wi-Fi", "ADB über WLAN", "ADB por Wi-Fi", "ADB par Wi-Fi", "Wi-Fi üzerinden ADB", "ADB przez Wi-Fi"),
    "m_usb_how": ("Collega il computer alla porta USB-C dell'auto con un cavo dati.",
                  "Connect the computer to the car's USB-C port with a data cable.",
                  "Conecta el ordenador al puerto USB-C del coche con un cable de datos.",
                  "Verbinde den Computer mit einem Datenkabel mit dem USB-C-Anschluss des Autos.",
                  "Liga o computador à porta USB-C do carro com um cabo de dados.",
                  "Branche l'ordinateur au port USB-C de la voiture avec un câble de données.",
                  "Bilgisayarı bir veri kablosuyla aracın USB-C girişine bağla.",
                  "Podłącz komputer do portu USB-C auta kablem do transmisji danych."),
    "m_usb_carplay": ("Con l'ADB via USB acceso, CarPlay e Android Auto con il cavo possono non funzionare: spegnilo quando hai finito.",
                      "With ADB over USB on, wired CarPlay and Android Auto may not work: turn it off when you are done.",
                      "Con el ADB por USB encendido, CarPlay y Android Auto por cable pueden no funcionar: apágalo al terminar.",
                      "Mit ADB über USB können CarPlay und Android Auto per Kabel ausfallen: schalte es danach aus.",
                      "Com o ADB por USB ligado, o CarPlay e o Android Auto por cabo podem não funcionar: desliga-o no fim.",
                      "Avec l'ADB par USB activé, CarPlay et Android Auto filaires peuvent ne pas fonctionner : désactive-le après.",
                      "USB üzerinden ADB açıkken kablolu CarPlay ve Android Auto çalışmayabilir: işin bitince kapat.",
                      "Przy włączonym ADB przez USB CarPlay i Android Auto po kablu mogą nie działać: wyłącz je po skończeniu."),
    "m_connect": ("Sul computer: %1$s", "On the computer: %1$s", "En el ordenador: %1$s", "Am Computer: %1$s", "No computador: %1$s", "Sur l'ordinateur : %1$s", "Bilgisayarda: %1$s", "Na komputerze: %1$s"),
    "m_no_ip": ("Nessuna rete Wi-Fi: collega l'auto a una rete Wi-Fi o accendi il suo hotspot",
                "No Wi-Fi network: connect the car to Wi-Fi or turn on its hotspot",
                "Sin red Wi-Fi: conecta el coche a una red Wi-Fi o activa su punto de acceso",
                "Kein WLAN: verbinde das Auto mit einem WLAN oder schalte seinen Hotspot ein",
                "Sem rede Wi-Fi: liga o carro a uma rede Wi-Fi ou ativa o seu hotspot",
                "Pas de Wi-Fi : connecte la voiture à un réseau Wi-Fi ou active son point d'accès",
                "Wi-Fi ağı yok: aracı bir Wi-Fi ağına bağla ya da hotspot'unu aç",
                "Brak sieci Wi-Fi: połącz auto z Wi-Fi albo włącz jego hotspot"),
    "m_hotspot": ("hotspot dell'auto", "car hotspot", "punto de acceso del coche", "Hotspot des Autos", "hotspot do carro", "point d'accès de la voiture", "araç hotspot'u", "hotspot auta"),
    "m_wifi_rule": ("Si accende solo con la leva in P", "Turns on only with the lever in P", "Solo se enciende con la palanca en P", "Lässt sich nur in P einschalten", "Só liga com a alavanca em P", "S'active uniquement levier en P", "Yalnızca vites P'deyken açılır", "Włącza się tylko z dźwignią w P"),
    "m_gear_p": ("leva in P", "lever in P", "palanca en P", "Hebel in P", "alavanca em P", "levier en P", "vites P'de", "dźwignia w P"),
    "m_gear_not_p": ("leva non in P", "lever not in P", "palanca fuera de P", "Hebel nicht in P", "alavanca fora de P", "levier pas en P", "vites P'de değil", "dźwignia nie w P"),
    "m_gear_unknown": ("leva non letta", "lever not read", "palanca no leída", "Hebel nicht gelesen", "alavanca não lida", "levier non lu", "vites okunamadı", "dźwignia nieodczytana"),
    "m_gear_reading": ("leggo la leva…", "reading the lever…", "leyendo la palanca…", "Hebel wird gelesen…", "a ler a alavanca…", "lecture du levier…", "vites okunuyor…", "odczyt dźwigni…"),
    "m_warning": ("Chi è sulla stessa rete Wi-Fi dell'auto può entrare nell'infotainment: usa l'ADB via Wi-Fi solo su reti di fiducia e spegnilo quando hai finito.",
                  "Anyone on the car's Wi-Fi network can get into the infotainment: use ADB over Wi-Fi only on trusted networks and turn it off when you are done.",
                  "Cualquiera en la misma red Wi-Fi del coche puede entrar en el infoentretenimiento: usa el ADB por Wi-Fi solo en redes de confianza y apágalo al terminar.",
                  "Jeder im selben WLAN wie das Auto kann ins Infotainment gelangen: nutze ADB über WLAN nur in vertrauenswürdigen Netzen und schalte es danach aus.",
                  "Quem estiver na mesma rede Wi-Fi do carro pode entrar no infoentretenimento: usa o ADB por Wi-Fi só em redes de confiança e desliga-o no fim.",
                  "Toute personne sur le même Wi-Fi que la voiture peut entrer dans l'infodivertissement : utilise l'ADB par Wi-Fi seulement sur des réseaux de confiance et désactive-le après.",
                  "Aracın Wi-Fi ağındaki herkes multimedya sistemine girebilir: Wi-Fi üzerinden ADB'yi yalnızca güvendiğin ağlarda kullan ve işin bitince kapat.",
                  "Każdy w tej samej sieci Wi-Fi co auto może wejść do systemu multimedialnego: używaj ADB przez Wi-Fi tylko w zaufanych sieciach i wyłącz je po skończeniu."),
    "m_none_available": ("Su questo software l'ADB non si può comandare da un'app", "On this software ADB cannot be controlled by an app", "En este software el ADB no se puede controlar desde una app", "Auf dieser Software lässt sich ADB nicht per App steuern", "Neste software o ADB não pode ser controlado por uma app", "Sur ce logiciel, l'ADB ne peut pas être piloté par une appli", "Bu yazılımda ADB bir uygulamayla kontrol edilemiyor", "W tym oprogramowaniu ADB nie da się sterować z aplikacji"),
    "m_none_available_sub": ("Il controllo funzioni in Impostazioni → Sistema dice cosa manca", "The function check in Settings → System says what is missing", "La comprobación en Ajustes → Sistema dice qué falta", "Die Prüfung unter Einstellungen → System zeigt, was fehlt", "A verificação em Definições → Sistema diz o que falta", "Le contrôle dans Réglages → Système indique ce qui manque", "Ayarlar → Sistem'deki kontrol neyin eksik olduğunu söyler", "Kontrola w Ustawienia → System pokazuje, czego brakuje"),

    # ---- avvisi prima di accendere
    "d_turn_on": ("Accendi", "Turn on", "Encender", "Einschalten", "Ligar", "Activer", "Aç", "Włącz"),
    "d_usb_title": ("Accendere l'ADB via USB?", "Turn on ADB over USB?", "¿Encender el ADB por USB?", "ADB über USB einschalten?", "Ligar o ADB por USB?", "Activer l'ADB par USB ?", "USB üzerinden ADB açılsın mı?", "Włączyć ADB przez USB?"),
    "d_usb_text": ("La porta USB-C passa al computer: finché resta acceso CarPlay e Android Auto con il cavo possono non funzionare. Il computer va confermato sullo schermo la prima volta.",
                   "The USB-C port switches to the computer: while it stays on, wired CarPlay and Android Auto may not work. Confirm the computer on the screen the first time.",
                   "El puerto USB-C pasa al ordenador: mientras siga encendido, CarPlay y Android Auto por cable pueden no funcionar. El ordenador se confirma en la pantalla la primera vez.",
                   "Der USB-C-Anschluss wechselt zum Computer: solange es an ist, können CarPlay und Android Auto per Kabel ausfallen. Den Computer beim ersten Mal am Bildschirm bestätigen.",
                   "A porta USB-C passa para o computador: enquanto estiver ligado, o CarPlay e o Android Auto por cabo podem não funcionar. O computador confirma-se no ecrã da primeira vez.",
                   "Le port USB-C passe à l'ordinateur : tant qu'il reste activé, CarPlay et Android Auto filaires peuvent ne pas fonctionner. L'ordinateur se confirme à l'écran la première fois.",
                   "USB-C girişi bilgisayara geçer: açık kaldığı sürece kablolu CarPlay ve Android Auto çalışmayabilir. Bilgisayar ilk seferde ekranda onaylanır.",
                   "Port USB-C przechodzi na komputer: dopóki jest włączone, CarPlay i Android Auto po kablu mogą nie działać. Komputer potwierdza się na ekranie za pierwszym razem."),
    "d_wifi_title": ("Accendere l'ADB via Wi-Fi?", "Turn on ADB over Wi-Fi?", "¿Encender el ADB por Wi-Fi?", "ADB über WLAN einschalten?", "Ligar o ADB por Wi-Fi?", "Activer l'ADB par Wi-Fi ?", "Wi-Fi üzerinden ADB açılsın mı?", "Włączyć ADB przez Wi-Fi?"),
    "d_wifi_text": ("Chi è sulla stessa rete Wi-Fi può entrare nell'infotainment: usalo solo su reti di fiducia. Resta acceso finché non lo spegni tu, anche dopo un riavvio.",
                    "Anyone on the same Wi-Fi network can get into the infotainment: use it only on trusted networks. It stays on until you turn it off, even after a restart.",
                    "Cualquiera en la misma red Wi-Fi puede entrar en el infoentretenimiento: úsalo solo en redes de confianza. Sigue encendido hasta que lo apagues, también tras un reinicio.",
                    "Jeder im selben WLAN kann ins Infotainment gelangen: nur in vertrauenswürdigen Netzen nutzen. Es bleibt an, bis du es ausschaltest, auch nach einem Neustart.",
                    "Quem estiver na mesma rede Wi-Fi pode entrar no infoentretenimento: usa-o só em redes de confiança. Fica ligado até o desligares, mesmo depois de reiniciar.",
                    "Toute personne sur le même Wi-Fi peut entrer dans l'infodivertissement : utilise-le seulement sur des réseaux de confiance. Il reste activé jusqu'à ce que tu le désactives, même après un redémarrage.",
                    "Aynı Wi-Fi ağındaki herkes multimedya sistemine girebilir: yalnızca güvendiğin ağlarda kullan. Sen kapatana kadar, yeniden başlatmadan sonra da açık kalır.",
                    "Każdy w tej samej sieci Wi-Fi może wejść do systemu multimedialnego: używaj tylko w zaufanych sieciach. Zostaje włączone, dopóki go nie wyłączysz, także po restarcie."),

    # ---- esiti
    "e_busy": ("Un altro comando è in corso, aspetta un attimo", "Another command is running, wait a moment", "Hay otro comando en curso, espera un momento", "Ein anderer Befehl läuft, kurz warten", "Outro comando em curso, espera um momento", "Une autre commande est en cours, patiente un instant", "Başka bir komut çalışıyor, biraz bekle", "Trwa inne polecenie, chwilę poczekaj"),
    "e_error": ("Errore: %1$s", "Error: %1$s", "Error: %1$s", "Fehler: %1$s", "Erro: %1$s", "Erreur : %1$s", "Hata: %1$s", "Błąd: %1$s"),
    "e_refused": ("Il sistema ha rifiutato il comando (%1$s)", "The system refused the command (%1$s)", "El sistema rechazó el comando (%1$s)", "Das System hat den Befehl abgelehnt (%1$s)", "O sistema recusou o comando (%1$s)", "Le système a refusé la commande (%1$s)", "Sistem komutu reddetti (%1$s)", "System odrzucił polecenie (%1$s)"),
    "e_not_park": ("Metti la leva in P", "Put the lever in P", "Pon la palanca en P", "Hebel auf P stellen", "Põe a alavanca em P", "Mets le levier en P", "Vitesi P'ye al", "Ustaw dźwignię w P"),
    "e_gear_unknown": ("Non riesco a leggere la leva: l'ADB via Wi-Fi resta spento", "I cannot read the lever: ADB over Wi-Fi stays off", "No consigo leer la palanca: el ADB por Wi-Fi sigue apagado", "Hebel nicht lesbar: ADB über WLAN bleibt aus", "Não consigo ler a alavanca: o ADB por Wi-Fi fica desligado", "Impossible de lire le levier : l'ADB par Wi-Fi reste désactivé", "Vites okunamıyor: Wi-Fi üzerinden ADB kapalı kalıyor", "Nie mogę odczytać dźwigni: ADB przez Wi-Fi zostaje wyłączone"),
    "e_usb_unavailable": ("ADB via USB non disponibile su questo software", "ADB over USB is not available on this software", "ADB por USB no disponible en este software", "ADB über USB auf dieser Software nicht verfügbar", "ADB por USB não disponível neste software", "ADB par USB indisponible sur ce logiciel", "Bu yazılımda USB üzerinden ADB yok", "ADB przez USB niedostępne w tym oprogramowaniu"),
    "e_wifi_unavailable": ("ADB via Wi-Fi non disponibile su questo software", "ADB over Wi-Fi is not available on this software", "ADB por Wi-Fi no disponible en este software", "ADB über WLAN auf dieser Software nicht verfügbar", "ADB por Wi-Fi não disponível neste software", "ADB par Wi-Fi indisponible sur ce logiciel", "Bu yazılımda Wi-Fi üzerinden ADB yok", "ADB przez Wi-Fi niedostępne w tym oprogramowaniu"),
    "e_usb_on_ok": ("ADB via USB acceso e verificato", "ADB over USB on and verified", "ADB por USB encendido y verificado", "ADB über USB ein und geprüft", "ADB por USB ligado e verificado", "ADB par USB activé et vérifié", "USB üzerinden ADB açık ve doğrulandı", "ADB przez USB włączone i sprawdzone"),
    "e_usb_off_ok": ("ADB via USB spento, porta USB come prima", "ADB over USB off, USB port as before", "ADB por USB apagado, puerto USB como antes", "ADB über USB aus, USB-Anschluss wie vorher", "ADB por USB desligado, porta USB como antes", "ADB par USB désactivé, port USB comme avant", "USB üzerinden ADB kapalı, USB girişi eskisi gibi", "ADB przez USB wyłączone, port USB jak wcześniej"),
    "e_usb_already_on": ("ADB via USB era già acceso", "ADB over USB was already on", "El ADB por USB ya estaba encendido", "ADB über USB war schon an", "O ADB por USB já estava ligado", "L'ADB par USB était déjà activé", "USB üzerinden ADB zaten açıktı", "ADB przez USB było już włączone"),
    "e_usb_already_off": ("ADB via USB era già spento", "ADB over USB was already off", "El ADB por USB ya estaba apagado", "ADB über USB war schon aus", "O ADB por USB já estava desligado", "L'ADB par USB était déjà désactivé", "USB üzerinden ADB zaten kapalıydı", "ADB przez USB było już wyłączone"),
    "e_usb_not_changed": ("Comando inviato ma lo stato non è cambiato: guarda il log", "Command sent but the status did not change: see the log", "Comando enviado pero el estado no cambió: mira el registro", "Befehl gesendet, aber der Status hat sich nicht geändert: siehe Log", "Comando enviado mas o estado não mudou: vê o registo", "Commande envoyée mais l'état n'a pas changé : voir le journal", "Komut gönderildi ama durum değişmedi: günlüğe bak", "Polecenie wysłane, ale stan się nie zmienił: zobacz log"),
    "e_wifi_on_ok": ("ADB via Wi-Fi acceso sulla porta %1$d", "ADB over Wi-Fi on, port %1$d", "ADB por Wi-Fi encendido en el puerto %1$d", "ADB über WLAN an, Port %1$d", "ADB por Wi-Fi ligado na porta %1$d", "ADB par Wi-Fi activé sur le port %1$d", "Wi-Fi üzerinden ADB %1$d portunda açık", "ADB przez Wi-Fi włączone na porcie %1$d"),
    "e_wifi_already_on": ("ADB via Wi-Fi era già acceso sulla porta %1$d", "ADB over Wi-Fi was already on, port %1$d", "El ADB por Wi-Fi ya estaba encendido en el puerto %1$d", "ADB über WLAN war schon an, Port %1$d", "O ADB por Wi-Fi já estava ligado na porta %1$d", "L'ADB par Wi-Fi était déjà activé sur le port %1$d", "Wi-Fi üzerinden ADB zaten %1$d portunda açıktı", "ADB przez Wi-Fi było już włączone na porcie %1$d"),
    "e_wifi_off_ok": ("ADB via Wi-Fi spento", "ADB over Wi-Fi off", "ADB por Wi-Fi apagado", "ADB über WLAN aus", "ADB por Wi-Fi desligado", "ADB par Wi-Fi désactivé", "Wi-Fi üzerinden ADB kapalı", "ADB przez Wi-Fi wyłączone"),
    "e_wifi_already_off": ("ADB via Wi-Fi era già spento", "ADB over Wi-Fi was already off", "El ADB por Wi-Fi ya estaba apagado", "ADB über WLAN war schon aus", "O ADB por Wi-Fi já estava desligado", "L'ADB par Wi-Fi était déjà désactivé", "Wi-Fi üzerinden ADB zaten kapalıydı", "ADB przez Wi-Fi było już wyłączone"),
    "e_wifi_not_changed": ("Comando inviato ma adbd non risponde sulla porta: guarda il log", "Command sent but adbd is not listening on the port: see the log", "Comando enviado pero adbd no escucha en el puerto: mira el registro", "Befehl gesendet, aber adbd hört nicht auf dem Port: siehe Log", "Comando enviado mas o adbd não escuta na porta: vê o registo", "Commande envoyée mais adbd n'écoute pas sur le port : voir le journal", "Komut gönderildi ama adbd portta dinlemiyor: günlüğe bak", "Polecenie wysłane, ale adbd nie nasłuchuje na porcie: zobacz log"),
    "e_wifi_external": ("Resta acceso: la porta %1$s è stata impostata da fuori e si toglie solo riavviando l'infotainment", "Still on: port %1$s was set from outside and goes away only by restarting the infotainment", "Sigue encendido: el puerto %1$s se fijó desde fuera y solo se quita reiniciando el infoentretenimiento", "Bleibt an: Port %1$s wurde von außen gesetzt und verschwindet nur mit einem Neustart des Infotainments", "Continua ligado: a porta %1$s foi definida de fora e só sai reiniciando o infoentretenimento", "Reste activé : le port %1$s a été réglé de l'extérieur et ne disparaît qu'en redémarrant l'infodivertissement", "Açık kalıyor: %1$s portu dışarıdan ayarlandı, yalnızca multimedya sistemi yeniden başlatılınca kalkar", "Zostaje włączone: port %1$s ustawiono z zewnątrz, zniknie dopiero po restarcie systemu multimedialnego"),
    "e_all_off_ok": ("ADB spento, tutto come in origine", "ADB off, everything as originally", "ADB apagado, todo como al principio", "ADB aus, alles wie ursprünglich", "ADB desligado, tudo como de origem", "ADB désactivé, tout comme à l'origine", "ADB kapalı, her şey başlangıçtaki gibi", "ADB wyłączone, wszystko jak na początku"),
    "e_all_off_partial": ("Non tutto si è spento: guarda il log", "Not everything turned off: see the log", "No todo se apagó: mira el registro", "Nicht alles wurde ausgeschaltet: siehe Log", "Nem tudo desligou: vê o registo", "Tout ne s'est pas désactivé : voir le journal", "Her şey kapanmadı: günlüğe bak", "Nie wszystko się wyłączyło: zobacz log"),

    # ---- richiesta del computer
    "k_title": ("Consentire il debug da questo computer?", "Allow debugging from this computer?", "¿Permitir la depuración desde este ordenador?", "Debugging von diesem Computer erlauben?", "Permitir a depuração a partir deste computador?", "Autoriser le débogage depuis cet ordinateur ?", "Bu bilgisayardan hata ayıklamaya izin verilsin mi?", "Zezwolić na debugowanie z tego komputera?"),
    "k_text": ("Un computer collegato chiede di usare l'ADB. Consenti solo se è il tuo: controlla che l'impronta sia uguale a quella del tuo computer.",
               "A connected computer wants to use ADB. Allow it only if it is yours: check that the fingerprint matches your computer.",
               "Un ordenador conectado quiere usar ADB. Permítelo solo si es el tuyo: comprueba que la huella coincide con la de tu ordenador.",
               "Ein verbundener Computer möchte ADB nutzen. Nur erlauben, wenn es deiner ist: prüfe, ob der Fingerabdruck übereinstimmt.",
               "Um computador ligado quer usar o ADB. Permite só se for o teu: verifica que a impressão digital coincide com a do teu computador.",
               "Un ordinateur connecté veut utiliser l'ADB. Autorise-le seulement si c'est le tien : vérifie que l'empreinte correspond à ton ordinateur.",
               "Bağlı bir bilgisayar ADB kullanmak istiyor. Yalnızca seninse izin ver: parmak izinin bilgisayarınla aynı olduğunu kontrol et.",
               "Podłączony komputer chce użyć ADB. Zezwól tylko, jeśli jest twój: sprawdź, czy odcisk zgadza się z twoim komputerem."),
    "k_fingerprint": ("Impronta della chiave RSA del computer:", "Computer's RSA key fingerprint:", "Huella de la clave RSA del ordenador:", "Fingerabdruck des RSA-Schlüssels des Computers:", "Impressão digital da chave RSA do computador:", "Empreinte de la clé RSA de l'ordinateur :", "Bilgisayarın RSA anahtarı parmak izi:", "Odcisk klucza RSA komputera:"),
    "k_deny": ("Rifiuta", "Deny", "Rechazar", "Ablehnen", "Recusar", "Refuser", "Reddet", "Odrzuć"),
    "k_once": ("Solo questa volta", "Just this once", "Solo esta vez", "Nur dieses Mal", "Só desta vez", "Juste cette fois", "Yalnızca bu sefer", "Tylko ten raz"),
    "k_always": ("Consenti sempre", "Always allow", "Permitir siempre", "Immer erlauben", "Permitir sempre", "Toujours autoriser", "Her zaman izin ver", "Zawsze zezwalaj"),
    "k_allowed": ("Computer consentito", "Computer allowed", "Ordenador permitido", "Computer erlaubt", "Computador permitido", "Ordinateur autorisé", "Bilgisayara izin verildi", "Komputer dozwolony"),
    "k_denied": ("Computer rifiutato", "Computer denied", "Ordenador rechazado", "Computer abgelehnt", "Computador recusado", "Ordinateur refusé", "Bilgisayar reddedildi", "Komputer odrzucony"),

    # ---- impostazioni
    "s_sec_look": ("Aspetto e lingua", "Look and language", "Aspecto e idioma", "Aussehen und Sprache", "Aspeto e idioma", "Apparence et langue", "Görünüm ve dil", "Wygląd i język"),
    "s_sec_look_sub": ("Tema giorno/notte e lingua dell'app", "Day/night theme and app language", "Tema día/noche e idioma", "Tag/Nacht-Design und Sprache", "Tema dia/noite e idioma", "Thème jour/nuit et langue", "Gündüz/gece teması ve dil", "Motyw dzień/noc i język"),
    "s_sec_system": ("Sistema", "System", "Sistema", "System", "Sistema", "Système", "Sistem", "System"),
    "s_sec_system_sub": ("Aggiornamenti, log, controlli, Disinstalla", "Updates, logs, checks, Uninstall", "Actualizaciones, registros, controles", "Updates, Logs, Prüfungen, Deinstallieren", "Atualizações, registos, verificações", "Mises à jour, journaux, contrôles", "Güncellemeler, günlükler, kontroller", "Aktualizacje, logi, kontrole"),
    "n_setting_sub": ("In Wi-Fi gli aggiornamenti si scaricano e si installano da soli", "On Wi-Fi updates download and install by themselves", "Con Wi-Fi las actualizaciones se descargan e instalan solas", "Im WLAN werden Updates von selbst geladen und installiert", "Em Wi-Fi as atualizações descarregam e instalam sozinhas", "En Wi-Fi les mises à jour se téléchargent et s'installent seules", "Wi-Fi'de güncellemeler kendiliğinden iner ve kurulur", "W Wi-Fi aktualizacje pobierają się i instalują same"),
    "s_log": ("Invio log", "Send logs", "Envío de registros", "Logs senden", "Envio de registos", "Envoi des journaux", "Günlük gönderimi", "Wysyłanie logów"),
    "s_log_sub": ("Mai l'indirizzo IP né il nome della rete", "Never the IP address or the network name", "Nunca la dirección IP ni el nombre de la red", "Nie die IP-Adresse oder den Netzwerknamen", "Nunca o endereço IP nem o nome da rede", "Jamais l'adresse IP ni le nom du réseau", "IP adresi ve ağ adı asla gönderilmez", "Nigdy adres IP ani nazwa sieci"),
    "s_log_last": ("Ultimo invio: %1$s", "Last send: %1$s", "Último envío: %1$s", "Letzter Versand: %1$s", "Último envio: %1$s", "Dernier envoi : %1$s", "Son gönderim: %1$s", "Ostatnie wysłanie: %1$s"),
    "s_send_now": ("Invia ora", "Send now", "Enviar ahora", "Jetzt senden", "Enviar agora", "Envoyer", "Şimdi gönder", "Wyślij teraz"),
    "s_sending": ("Invio del log…", "Sending the log…", "Enviando el registro…", "Log wird gesendet…", "A enviar o registo…", "Envoi du journal…", "Günlük gönderiliyor…", "Wysyłanie logu…"),
    "s_sent": ("Log inviato", "Log sent", "Registro enviado", "Log gesendet", "Registo enviado", "Journal envoyé", "Günlük gönderildi", "Log wysłany"),
    "s_not_sent": ("Log non inviato: %1$s", "Log not sent: %1$s", "Registro no enviado: %1$s", "Log nicht gesendet: %1$s", "Registo não enviado: %1$s", "Journal non envoyé : %1$s", "Günlük gönderilmedi: %1$s", "Log nie wysłany: %1$s"),
    "g_checks": ("Controlli", "Checks", "Controles", "Prüfungen", "Verificações", "Contrôles", "Kontroller", "Kontrole"),
    "s_check": ("Controllo funzioni", "Function check", "Comprobación de funciones", "Funktionsprüfung", "Verificação de funções", "Contrôle des fonctions", "İşlev kontrolü", "Kontrola funkcji"),
    "s_check_never": ("Solo letture, non accende niente", "Read-only, turns nothing on", "Solo lecturas, no enciende nada", "Nur Lesen, schaltet nichts ein", "Só leituras, não liga nada", "Lecture seule, n'active rien", "Yalnızca okur, hiçbir şeyi açmaz", "Tylko odczyt, niczego nie włącza"),
    "s_check_last": ("Ultimo: %1$s", "Last: %1$s", "Último: %1$s", "Zuletzt: %1$s", "Último: %1$s", "Dernier : %1$s", "Son: %1$s", "Ostatnio: %1$s"),
    "s_check_running": ("Controllo in corso…", "Check running…", "Comprobación en curso…", "Prüfung läuft…", "Verificação em curso…", "Contrôle en cours…", "Kontrol sürüyor…", "Kontrola w toku…"),
    "s_check_btn_run": ("Esegui", "Run", "Ejecutar", "Starten", "Executar", "Lancer", "Çalıştır", "Uruchom"),
    "s_check_done": ("Controllo finito: %1$s", "Check finished: %1$s", "Comprobación terminada: %1$s", "Prüfung beendet: %1$s", "Verificação concluída: %1$s", "Contrôle terminé : %1$s", "Kontrol bitti: %1$s", "Kontrola zakończona: %1$s"),
    "s_keys": ("Computer autorizzati", "Allowed computers", "Ordenadores permitidos", "Erlaubte Computer", "Computadores permitidos", "Ordinateurs autorisés", "İzinli bilgisayarlar", "Dozwolone komputery"),
    "s_keys_sub": ("Dimenticali tutti: la prossima volta ogni computer va confermato di nuovo", "Forget them all: next time every computer must be confirmed again", "Olvidarlos todos: la próxima vez cada ordenador se confirma de nuevo", "Alle vergessen: beim nächsten Mal muss jeder Computer neu bestätigt werden", "Esquecer todos: da próxima vez cada computador tem de ser confirmado de novo", "Tous les oublier : la prochaine fois chaque ordinateur devra être reconfirmé", "Hepsini unut: bir dahaki sefere her bilgisayar yeniden onaylanır", "Zapomnij wszystkie: następnym razem każdy komputer trzeba potwierdzić ponownie"),
    "s_keys_btn": ("Dimentica", "Forget", "Olvidar", "Vergessen", "Esquecer", "Oublier", "Unut", "Zapomnij"),
    "s_keys_done": ("Computer autorizzati dimenticati", "Allowed computers forgotten", "Ordenadores permitidos olvidados", "Erlaubte Computer vergessen", "Computadores permitidos esquecidos", "Ordinateurs autorisés oubliés", "İzinli bilgisayarlar unutuldu", "Dozwolone komputery zapomniane"),
    "s_keys_failed": ("Non riuscito: %1$s", "Failed: %1$s", "No se pudo: %1$s", "Fehlgeschlagen: %1$s", "Não foi possível: %1$s", "Échec : %1$s", "Başarısız: %1$s", "Nie udało się: %1$s"),
    "d_keys_title": ("Dimenticare i computer autorizzati?", "Forget the allowed computers?", "¿Olvidar los ordenadores permitidos?", "Erlaubte Computer vergessen?", "Esquecer os computadores permitidos?", "Oublier les ordinateurs autorisés ?", "İzinli bilgisayarlar unutulsun mu?", "Zapomnieć dozwolone komputery?"),
    "d_keys_text": ("Ogni computer dovrà essere confermato di nuovo sullo schermo dell'auto.", "Every computer will have to be confirmed again on the car's screen.", "Cada ordenador tendrá que confirmarse de nuevo en la pantalla del coche.", "Jeder Computer muss erneut am Bildschirm des Autos bestätigt werden.", "Cada computador terá de ser confirmado de novo no ecrã do carro.", "Chaque ordinateur devra être reconfirmé sur l'écran de la voiture.", "Her bilgisayarın araç ekranında yeniden onaylanması gerekecek.", "Każdy komputer trzeba będzie ponownie potwierdzić na ekranie auta."),
    "s_uninstall_sub": ("Prima spegne l'ADB via USB e via Wi-Fi e rimette tutto come in origine", "First turns ADB over USB and Wi-Fi off and puts everything back as originally", "Primero apaga el ADB por USB y Wi-Fi y deja todo como al principio", "Schaltet zuerst ADB über USB und WLAN aus und stellt alles wie ursprünglich her", "Primeiro desliga o ADB por USB e Wi-Fi e repõe tudo como de origem", "Désactive d'abord l'ADB par USB et Wi-Fi et remet tout comme à l'origine", "Önce USB ve Wi-Fi üzerinden ADB'yi kapatır ve her şeyi eski haline getirir", "Najpierw wyłącza ADB przez USB i Wi-Fi i przywraca wszystko jak na początku"),
    "d_uninstall_title": ("Disinstallare MG4 ADB?", "Uninstall MG4 ADB?", "¿Desinstalar MG4 ADB?", "MG4 ADB deinstallieren?", "Desinstalar o MG4 ADB?", "Désinstaller MG4 ADB ?", "MG4 ADB kaldırılsın mı?", "Odinstalować MG4 ADB?"),
    "d_uninstall_text": ("Prima spengo l'ADB via USB e via Wi-Fi, rimetto la porta USB com'era e dimentico i computer autorizzati. Se lo spegnimento non è confermato, l'app resta installata.",
                         "First I turn ADB over USB and Wi-Fi off, put the USB port back as it was and forget the allowed computers. If turning off is not confirmed, the app stays installed.",
                         "Primero apago el ADB por USB y Wi-Fi, dejo el puerto USB como estaba y olvido los ordenadores permitidos. Si el apagado no se confirma, la app sigue instalada.",
                         "Zuerst schalte ich ADB über USB und WLAN aus, stelle den USB-Anschluss wieder her und vergesse die erlaubten Computer. Ohne bestätigtes Ausschalten bleibt die App installiert.",
                         "Primeiro desligo o ADB por USB e Wi-Fi, reponho a porta USB como estava e esqueço os computadores permitidos. Se o desligar não for confirmado, a app fica instalada.",
                         "D'abord je désactive l'ADB par USB et Wi-Fi, je remets le port USB comme avant et j'oublie les ordinateurs autorisés. Si l'arrêt n'est pas confirmé, l'appli reste installée.",
                         "Önce USB ve Wi-Fi üzerinden ADB'yi kapatır, USB girişini eski haline getirir ve izinli bilgisayarları unuturum. Kapatma doğrulanmazsa uygulama kurulu kalır.",
                         "Najpierw wyłączam ADB przez USB i Wi-Fi, przywracam port USB i zapominam dozwolone komputery. Jeśli wyłączenie nie zostanie potwierdzone, aplikacja zostaje."),
    "u_turning_off": ("Spengo tutto prima di disinstallare…", "Turning everything off before uninstalling…", "Apagando todo antes de desinstalar…", "Alles wird vor dem Deinstallieren ausgeschaltet…", "A desligar tudo antes de desinstalar…", "Désactivation de tout avant la désinstallation…", "Kaldırmadan önce her şey kapatılıyor…", "Wyłączam wszystko przed odinstalowaniem…"),
    "u_not_uninstalled": ("Non disinstallata: %1$s", "Not uninstalled: %1$s", "No desinstalada: %1$s", "Nicht deinstalliert: %1$s", "Não desinstalada: %1$s", "Non désinstallée : %1$s", "Kaldırılmadı: %1$s", "Nie odinstalowano: %1$s"),
    "u_apk_missing": ("APK non trovato", "APK not found", "APK no encontrado", "APK nicht gefunden", "APK não encontrado", "APK introuvable", "APK bulunamadı", "Nie znaleziono APK"),

    # ---- ripresi da MG4 Energia (aggiornamenti, rete dati, aspetto)
    'd_cancel': ('Annulla', 'Cancel', 'Cancelar', 'Abbrechen', 'Cancelar', 'Annuler', 'İptal', 'Anuluj'),
    'g_lang': ('Lingua', 'Language', 'Idioma', 'Sprache', 'Idioma', 'Langue', 'Dil', 'Język'),
    'g_theme': ('Tema', 'Theme', 'Tema', 'Design', 'Tema', 'Thème', 'Tema', 'Motyw'),
    'g_upd_log': ('Aggiornamenti e log', 'Updates and logs', 'Actualizaciones y registros', 'Updates und Logs', 'Atualizações e registos', 'Mises à jour et journaux', 'Güncellemeler ve kayıtlar', 'Aktualizacje i logi'),
    'n_download': ('Scarica', 'Download', 'Descargar', 'Herunterladen', 'Descarregar', 'Télécharger', 'İndir', 'Pobierz'),
    'n_later': ('Più tardi', 'Later', 'Más tarde', 'Später', 'Mais tarde', 'Plus tard', 'Sonra', 'Później'),
    'n_setting': ('Con la connessione dati: chiedi prima', 'On the data connection: ask first', 'Con la conexión de datos: preguntar antes', 'Mit der Datenverbindung: vorher fragen', 'Com a ligação de dados: perguntar antes', 'Avec la connexion de données : demander avant', 'Veri bağlantısında: önce sor', 'Na połączeniu danych: najpierw zapytaj'),
    'n_text': ("Sei collegato con la connessione dati dell'auto, che ha pochi MB. Scarico lo stesso %1$s MB?", "You are on the car's data connection, which has only a few MB. Download %1$s MB anyway?", 'Estás con la conexión de datos del coche, que tiene pocos MB. ¿Descargo igualmente %1$s MB?', 'Du bist mit der Datenverbindung des Autos verbunden, die nur wenige MB hat. Trotzdem %1$s MB herunterladen?', 'Estás ligado à ligação de dados do carro, que tem poucos MB. Descarrego na mesma %1$s MB?', 'Tu es sur la connexion de données de la voiture, qui a peu de Mo. Je télécharge quand même %1$s Mo ?', "Aracın az MB'lık veri bağlantısındasın. Yine de %1$s MB indireyim mi?", 'Jesteś na połączeniu danych auta, które ma mało MB. Pobrać mimo to %1$s MB?'),
    'n_title_app': ('Aggiornamento MG4 ADB %1$s', 'MG4 ADB update %1$s', 'Actualización de MG4 ADB %1$s', 'MG4 ADB Update %1$s', 'Atualização do MG4 ADB %1$s', 'Mise à jour MG4 ADB %1$s', 'MG4 ADB güncellemesi %1$s', 'Aktualizacja MG4 ADB %1$s'),
    's_auto': ('Automatico', 'Automatic', 'Automático', 'Automatisch', 'Automático', 'Automatique', 'Otomatik', 'Automatyczny'),
    's_check_btn': ('Controlla', 'Check', 'Comprobar', 'Prüfen', 'Verificar', 'Vérifier', 'Kontrol et', 'Sprawdź'),
    's_dark': ('Scuro', 'Dark', 'Oscuro', 'Dunkel', 'Escuro', 'Sombre', 'Koyu', 'Ciemny'),
    's_install_btn': ('Installa', 'Install', 'Instalar', 'Installieren', 'Instalar', 'Installer', 'Yükle', 'Zainstaluj'),
    's_lang': ('Lingua', 'Language', 'Idioma', 'Sprache', 'Idioma', 'Langue', 'Dil', 'Język'),
    's_lang_auto': ("Come l'auto", 'Same as the car', 'Como el coche', 'Wie im Auto', 'Como o carro', 'Comme la voiture', 'Araçla aynı', 'Jak w aucie'),
    's_light': ('Chiaro', 'Light', 'Claro', 'Hell', 'Claro', 'Clair', 'Açık', 'Jasny'),
    's_never_checked': ('Non ancora controllato', 'Not checked yet', 'Aún no comprobado', 'Noch nicht geprüft', 'Ainda não verificado', 'Pas encore vérifié', 'Henüz kontrol edilmedi', 'Jeszcze nie sprawdzono'),
    's_theme': ('Tema', 'Theme', 'Tema', 'Design', 'Tema', 'Thème', 'Tema', 'Motyw'),
    's_theme_sub': ('Automatico: come il launcher MG4', 'Automatic: like the MG4 launcher', 'Automático: como el launcher MG4', 'Automatisch: wie der MG4 Launcher', 'Automático: como o launcher MG4', 'Automatique : comme le launcher MG4', 'Otomatik: MG4 launcher gibi', 'Automatyczny: jak launcher MG4'),
    's_up_to_date': ('Versione aggiornata', 'Up to date', 'Versión actualizada', 'Aktuell', 'Versão atualizada', 'Version à jour', 'Güncel sürüm', 'Wersja aktualna'),
    's_version': ('MG4 ADB %1$s', 'MG4 ADB %1$s', 'MG4 ADB %1$s', 'MG4 ADB %1$s', 'MG4 ADB %1$s', 'MG4 ADB %1$s', 'MG4 ADB %1$s', 'MG4 ADB %1$s'),
    's_uninstall': ('Disinstalla MG4 ADB', 'Uninstall MG4 ADB', 'Desinstalar MG4 ADB', 'MG4 ADB deinstallieren', 'Desinstalar o MG4 ADB', 'Désinstaller MG4 ADB', "MG4 ADB'yi kaldır", 'Odinstaluj MG4 ADB'),
    's_uninstall_btn': ('Disinstalla', 'Uninstall', 'Desinstalar', 'Deinstallieren', 'Desinstalar', 'Désinstaller', 'Kaldır', 'Odinstaluj'),
    'u_available': ('Disponibile la %1$s', 'Available: %1$s', 'Disponible: %1$s', 'Verfügbar: %1$s', 'Disponível: %1$s', 'Disponible : %1$s', 'Mevcut: %1$s', 'Dostępna: %1$s'),
    'u_bad_file': ('il file scaricato non è quello giusto', 'the downloaded file is not the right one', 'el archivo descargado no es el correcto', 'die heruntergeladene Datei ist nicht die richtige', 'o ficheiro transferido não é o correto', "le fichier téléchargé n'est pas le bon", 'indirilen dosya doğru değil', 'pobrany plik nie jest właściwy'),
    'u_bad_sign': ('firma diversa: non installato', 'different signature: not installed', 'firma distinta: no instalado', 'andere Signatur: nicht installiert', 'assinatura diferente: não instalado', 'signature différente : non installé', 'farklı imza: yüklenmedi', 'inny podpis: nie zainstalowano'),
    'u_check_failed': ('Controllo non riuscito: %1$s', 'Check failed: %1$s', 'Búsqueda fallida: %1$s', 'Prüfung fehlgeschlagen: %1$s', 'Verificação falhou: %1$s', 'Vérification échouée : %1$s', 'Denetim başarısız: %1$s', 'Sprawdzanie nie powiodło się: %1$s'),
    'u_checking': ('Controllo…', 'Checking…', 'Buscando…', 'Prüfe…', 'A verificar…', 'Vérification…', 'Denetleniyor…', 'Sprawdzanie…'),
    'u_download_pct': ('Download %1$d%%', 'Downloading %1$d%%', 'Descargando %1$d%%', 'Lade herunter %1$d%%', 'A transferir %1$d%%', 'Téléchargement %1$d%%', 'İndiriliyor %%%1$d', 'Pobieranie %1$d%%'),
    'u_downloading': ('Download…', 'Downloading…', 'Descargando…', 'Lade herunter…', 'A transferir…', 'Téléchargement…', 'İndiriliyor…', 'Pobieranie…'),
    'u_failed': ('Non riuscito: %1$s', 'Failed: %1$s', 'Fallido: %1$s', 'Fehlgeschlagen: %1$s', 'Falhou: %1$s', 'Échec : %1$s', 'Başarısız: %1$s', 'Niepowodzenie: %1$s'),
    'u_install_failed': ('Installazione non riuscita: %1$s', 'Install failed: %1$s', 'Instalación fallida: %1$s', 'Installation fehlgeschlagen: %1$s', 'Instalação falhou: %1$s', 'Installation échouée : %1$s', 'Yükleme başarısız: %1$s', 'Instalacja nie powiodła się: %1$s'),
    'u_installing': ('Installazione della %1$s…', 'Installing %1$s…', 'Instalando %1$s…', 'Installiere %1$s…', 'A instalar %1$s…', 'Installation de la %1$s…', '%1$s yükleniyor…', 'Instalowanie %1$s…'),
    'u_latest': ("Hai l'ultima versione (%1$s)", 'You have the latest version (%1$s)', 'Tienes la última versión (%1$s)', 'Du hast die neueste Version (%1$s)', 'Tens a versão mais recente (%1$s)', 'Tu as la dernière version (%1$s)', 'En son sürüm sende (%1$s)', 'Masz najnowszą wersję (%1$s)'),
    'u_none': ('Nessuna versione pubblicata', 'No version published', 'Ninguna versión publicada', 'Keine Version veröffentlicht', 'Nenhuma versão publicada', 'Aucune version publiée', 'Yayımlanmış sürüm yok', 'Brak opublikowanej wersji'),
    'u_not_app': ('non è MG4 ADB', 'not MG4 ADB', 'no es MG4 ADB', 'nicht MG4 ADB', 'não é o MG4 ADB', "ce n'est pas MG4 ADB", 'MG4 ADB değil', 'to nie MG4 ADB'),
    'u_paused_data': ('In pausa con la connessione dati (%1$s di %2$s MB)', 'Paused on the data connection (%1$s of %2$s MB)', 'En pausa con la conexión de datos (%1$s de %2$s MB)', 'Pausiert bei Datenverbindung (%1$s von %2$s MB)', 'Em pausa com a ligação de dados (%1$s de %2$s MB)', 'En pause sur la connexion de données (%1$s sur %2$s Mo)', 'Veri bağlantısında duraklatıldı (%1$s / %2$s MB)', 'Wstrzymane na połączeniu danych (%1$s z %2$s MB)'),
    'u_updated': ('Aggiornata', 'Updated', 'Actualizada', 'Aktualisiert', 'Atualizada', 'Mise à jour faite', 'Güncellendi', 'Zaktualizowano'),
    'u_wait_data': ("Connessione dati: aspetto l'ok o il Wi-Fi (%1$s MB)", 'Data connection: waiting for your OK or Wi-Fi (%1$s MB)', 'Conexión de datos: espero el OK o el Wi-Fi (%1$s MB)', 'Datenverbindung: warte auf OK oder WLAN (%1$s MB)', 'Ligação de dados: espero o OK ou o Wi-Fi (%1$s MB)', "Connexion de données : j'attends l'accord ou le Wi-Fi (%1$s Mo)", 'Veri bağlantısı: onay ya da Wi-Fi bekleniyor (%1$s MB)', 'Połączenie danych: czekam na zgodę lub Wi-Fi (%1$s MB)'),

    # ---- licenza (0.1.3)
    "g_app": ("App", "App", "Aplicación", "App", "App", "Application", "Uygulama", "Aplikacja"),
    "s_licence": ("Licenza", "Licence", "Licencia", "Lizenz", "Licença", "Licence", "Lisans", "Licencja"),
    "s_licence_sub": ("Software libero · GNU GPL-3.0 o successive", "Free software · GNU GPL-3.0 or later", "Software libre · GNU GPL-3.0 o posterior", "Freie Software · GNU GPL-3.0 oder neuer", "Software livre · GNU GPL-3.0 ou posterior", "Logiciel libre · GNU GPL-3.0 ou ultérieure", "Özgür yazılım · GNU GPL-3.0 veya sonrası", "Wolne oprogramowanie · GNU GPL-3.0 lub nowsza"),
    "s_licence_btn": ("Apri", "Open", "Abrir", "Öffnen", "Abrir", "Ouvrir", "Aç", "Otwórz"),
    "l_title": ("Licenza", "Licence", "Licencia", "Lizenz", "Licença", "Licence", "Lisans", "Licencja"),
    "l_copyright": ("%1$s © 2026 ernestomicco2026-cell e gli autori dei contributi", "%1$s © 2026 ernestomicco2026-cell and the contributors", "%1$s © 2026 ernestomicco2026-cell y los autores de las contribuciones", "%1$s © 2026 ernestomicco2026-cell und die Mitwirkenden", "%1$s © 2026 ernestomicco2026-cell e os autores das contribuições", "%1$s © 2026 ernestomicco2026-cell et les auteurs des contributions", "%1$s © 2026 ernestomicco2026-cell ve katkıda bulunanlar", "%1$s © 2026 ernestomicco2026-cell i autorzy wkładów"),
    "l_free": ("È software libero con licenza GNU GPL-3.0 o successive: si può usare, studiare, modificare e ridistribuire con la stessa licenza.",
               "It is free software under the GNU GPL-3.0 or later: you can use, study, modify and redistribute it under the same licence.",
               "Es software libre con licencia GNU GPL-3.0 o posterior: se puede usar, estudiar, modificar y redistribuir con la misma licencia.",
               "Es ist freie Software unter der GNU GPL-3.0 oder neuer: Sie darf unter derselben Lizenz genutzt, untersucht, verändert und weitergegeben werden.",
               "É software livre com licença GNU GPL-3.0 ou posterior: pode ser usado, estudado, modificado e redistribuído com a mesma licença.",
               "C'est un logiciel libre sous licence GNU GPL-3.0 ou ultérieure : on peut l'utiliser, l'étudier, le modifier et le redistribuer sous la même licence.",
               "GNU GPL-3.0 veya sonrası lisanslı özgür yazılımdır: aynı lisansla kullanılabilir, incelenebilir, değiştirilebilir ve yeniden dağıtılabilir.",
               "To wolne oprogramowanie na licencji GNU GPL-3.0 lub nowszej: można je używać, badać, zmieniać i rozpowszechniać na tej samej licencji."),
    "l_warranty": ("È fornita senza alcuna garanzia.", "It comes with no warranty of any kind.", "Se ofrece sin ninguna garantía.", "Sie wird ohne jede Gewährleistung bereitgestellt.", "É fornecida sem qualquer garantia.", "Il est fourni sans aucune garantie.", "Hiçbir garanti olmaksızın sunulur.", "Jest dostarczane bez żadnej gwarancji."),
    "l_source": ("Codice sorgente: %1$s", "Source code: %1$s", "Código fuente: %1$s", "Quellcode: %1$s", "Código-fonte: %1$s", "Code source : %1$s", "Kaynak kod: %1$s", "Kod źródłowy: %1$s"),
    "l_read": ("Leggi la licenza completa", "Read the full licence", "Leer la licencia completa", "Vollständige Lizenz lesen", "Ler a licença completa", "Lire la licence complète", "Lisansın tamamını oku", "Przeczytaj pełną licencję"),
    "l_third": ("Parti di terzi", "Third-party parts", "Partes de terceros", "Teile von Dritten", "Partes de terceiros", "Éléments tiers", "Üçüncü taraf bölümleri", "Elementy stron trzecich"),
    "l_third_adbutil": ("ADBUtil di lkernan · licenza MIT (idea di partenza: il codice di MG4 ADB è scritto da zero)",
                        "ADBUtil by lkernan · MIT licence (starting idea: MG4 ADB's code is written from scratch)",
                        "ADBUtil de lkernan · licencia MIT (idea de partida: el código de MG4 ADB está escrito desde cero)",
                        "ADBUtil von lkernan · MIT-Lizenz (Ausgangsidee: der Code von MG4 ADB ist von Grund auf neu geschrieben)",
                        "ADBUtil de lkernan · licença MIT (ideia de partida: o código do MG4 ADB foi escrito de raiz)",
                        "ADBUtil de lkernan · licence MIT (idée de départ : le code de MG4 ADB est écrit de zéro)",
                        "lkernan'ın ADBUtil'i · MIT lisansı (çıkış fikri: MG4 ADB'nin kodu sıfırdan yazıldı)",
                        "ADBUtil autorstwa lkernan · licencja MIT (pomysł wyjściowy: kod MG4 ADB napisano od zera)"),
    "l_marks": ("I marchi e i loghi MG e SAIC restano dei loro proprietari.", "MG and SAIC trademarks and logos belong to their owners.", "Las marcas y logotipos de MG y SAIC pertenecen a sus propietarios.", "Marken und Logos von MG und SAIC gehören ihren Inhabern.", "As marcas e os logótipos MG e SAIC pertencem aos seus proprietários.", "Les marques et logos MG et SAIC appartiennent à leurs propriétaires.", "MG ve SAIC markaları ve logoları sahiplerine aittir.", "Znaki towarowe i logo MG oraz SAIC należą do ich właścicieli."),
    "l_full_title": ("Licenza completa (in inglese, come l'originale)", "Full licence", "Licencia completa (en inglés, como el original)", "Vollständige Lizenz (auf Englisch, wie das Original)", "Licença completa (em inglês, como o original)", "Licence complète (en anglais, comme l'original)", "Lisansın tamamı (aslı gibi İngilizce)", "Pełna licencja (po angielsku, jak oryginał)"),
    "l_missing": ("Il testo della licenza non è nell'app: lo trovi nel file LICENSE del codice sorgente.", "The licence text is not in the app: you can find it in the LICENSE file of the source code.", "El texto de la licencia no está en la app: está en el archivo LICENSE del código fuente.", "Der Lizenztext ist nicht in der App: Du findest ihn in der Datei LICENSE im Quellcode.", "O texto da licença não está na app: está no ficheiro LICENSE do código-fonte.", "Le texte de la licence n'est pas dans l'appli : il se trouve dans le fichier LICENSE du code source.", "Lisans metni uygulamada yok: kaynak koddaki LICENSE dosyasında bulabilirsin.", "Tekstu licencji nie ma w aplikacji: znajdziesz go w pliku LICENSE w kodzie źródłowym."),
    "d_close": ("Chiudi", "Close", "Cerrar", "Schließen", "Fechar", "Fermer", "Kapat", "Zamknij"),

    # ---- officina comune (0.1.4: testi uguali in tutte le app MG4)
    "g_officina": ("Modalità officina (tutte le app MG4)", "Workshop mode (all MG4 apps)", "Modo taller (todas las apps MG4)", "Werkstattmodus (alle MG4-Apps)", "Modo oficina (todas as apps MG4)", "Mode atelier (toutes les applis MG4)", "Servis modu (tüm MG4 uygulamaları)", "Tryb serwisowy (wszystkie aplikacje MG4)"),
    "s_officina_off": ("Spenta", "Off", "Desactivado", "Aus", "Desligado", "Désactivé", "Kapalı", "Wyłączony"),
    "s_officina_sub": ("Ridà le app originali MG e ferma aggiornamenti e avvisi di tutte le app MG4.",
                       "Brings back the original MG apps and stops updates and alerts of all MG4 apps.",
                       "Devuelve las apps originales de MG y detiene actualizaciones y avisos de todas las apps MG4.",
                       "Holt die originalen MG-Apps zurück und stoppt Updates und Hinweise aller MG4-Apps.",
                       "Repõe as apps originais MG e para atualizações e avisos de todas as apps MG4.",
                       "Rétablit les applis MG d'origine et arrête mises à jour et alertes de toutes les applis MG4.",
                       "Orijinal MG uygulamalarını geri getirir, tüm MG4 uygulamalarının güncellemelerini ve uyarılarını durdurur.",
                       "Przywraca oryginalne aplikacje MG i wstrzymuje aktualizacje i powiadomienia wszystkich aplikacji MG4."),
    "s_officina_1d": ("1 giorno", "1 day", "1 día", "1 Tag", "1 dia", "1 jour", "1 gün", "1 dzień"),
    "s_officina_3d": ("3 giorni", "3 days", "3 días", "3 Tage", "3 dias", "3 jours", "3 gün", "3 dni"),
    "s_officina_7d": ("7 giorni", "7 days", "7 días", "7 Tage", "7 dias", "7 jours", "7 gün", "7 dni"),
    "s_officina_on": ("Attiva", "Turn on", "Activar", "Einschalten", "Ativar", "Activer", "Aç", "Włącz"),
    "s_officina_until": ("Attiva fino al %1$s alle %2$s", "On until %1$s at %2$s", "Activo hasta el %1$s a las %2$s", "Aktiv bis %1$s um %2$s", "Ativo até %1$s às %2$s", "Actif jusqu'au %1$s à %2$s", "%1$s %2$s saatine kadar açık", "Włączony do %1$s, godz. %2$s"),
    "s_officina_end": ("Termina", "End", "Terminar", "Beenden", "Terminar", "Terminer", "Bitir", "Zakończ"),
    "s_officina_store": ("Apri MG4 Store", "Open MG4 Store", "Abrir MG4 Store", "MG4 Store öffnen", "Abrir MG4 Store", "Ouvrir MG4 Store", "MG4 Store'u aç", "Otwórz MG4 Store"),
    "s_officina_nowrite": ("Si attiva e si termina da MG4 Store.", "It is turned on and ended from MG4 Store.", "Se activa y se termina desde MG4 Store.", "Wird in MG4 Store eingeschaltet und beendet.", "Ativa-se e termina-se no MG4 Store.", "S'active et se termine depuis MG4 Store.", "MG4 Store'dan açılır ve bitirilir.", "Włącza się i kończy w MG4 Store."),
    "d_officina_title": ("Attivare la modalità officina per tutte le app MG4?", "Turn on workshop mode for all MG4 apps?", "¿Activar el modo taller para todas las apps MG4?", "Werkstattmodus für alle MG4-Apps einschalten?", "Ativar o modo oficina para todas as apps MG4?", "Activer le mode atelier pour toutes les applis MG4 ?", "Tüm MG4 uygulamaları için servis modu açılsın mı?", "Włączyć tryb serwisowy dla wszystkich aplikacji MG4?"),
    "d_officina_text": ("Per %1$s:\n· tornano le app originali MG\n· nessun aggiornamento e nessun avviso delle app MG4\n· MG4 ADB spegne il debug USB e Wi-Fi: alla fine lo riaccendi tu\nSi può terminare prima da Impostazioni → Sistema.",
                        "For %1$s:\n· the original MG apps come back\n· no updates and no alerts from MG4 apps\n· MG4 ADB turns USB and Wi-Fi debugging off: afterwards you turn it back on\nIt can be ended earlier from Settings → System.",
                        "Durante %1$s:\n· vuelven las apps originales de MG\n· ninguna actualización ni aviso de las apps MG4\n· MG4 ADB apaga la depuración USB y Wi-Fi: al final la vuelves a activar tú\nSe puede terminar antes en Ajustes → Sistema.",
                        "Für %1$s:\n· die originalen MG-Apps kommen zurück\n· keine Updates und keine Hinweise der MG4-Apps\n· MG4 ADB schaltet das USB- und WLAN-Debugging aus: danach schaltest du es selbst wieder ein\nKann vorher unter Einstellungen → System beendet werden.",
                        "Durante %1$s:\n· voltam as apps originais MG\n· nenhuma atualização nem aviso das apps MG4\n· o MG4 ADB desliga a depuração USB e Wi-Fi: no fim voltas a ligá-la tu\nPode terminar antes em Definições → Sistema.",
                        "Pendant %1$s :\n· les applis MG d'origine reviennent\n· aucune mise à jour ni alerte des applis MG4\n· MG4 ADB coupe le débogage USB et Wi-Fi : à la fin, c'est toi qui le réactives\nOn peut terminer avant dans Réglages → Système.",
                        "%1$s boyunca:\n· orijinal MG uygulamaları geri gelir\n· MG4 uygulamalarından güncelleme ve uyarı gelmez\n· MG4 ADB USB ve Wi-Fi hata ayıklamayı kapatır: sonunda yeniden sen açarsın\nAyarlar → Sistem'den daha önce bitirilebilir.",
                        "Przez %1$s:\n· wracają oryginalne aplikacje MG\n· żadnych aktualizacji ani powiadomień z aplikacji MG4\n· MG4 ADB wyłącza debugowanie USB i Wi-Fi: potem włączasz je sam\nMożna zakończyć wcześniej w Ustawienia → System."),
    "m_officina_active": ("Modalità officina attiva fino al %1$s alle %2$s: il debug è spento.", "Workshop mode on until %1$s at %2$s: debugging is off.", "Modo taller activo hasta el %1$s a las %2$s: la depuración está apagada.", "Werkstattmodus aktiv bis %1$s um %2$s: das Debugging ist aus.", "Modo oficina ativo até %1$s às %2$s: a depuração está desligada.", "Mode atelier actif jusqu'au %1$s à %2$s : le débogage est coupé.", "Servis modu %1$s %2$s saatine kadar açık: hata ayıklama kapalı.", "Tryb serwisowy włączony do %1$s, godz. %2$s: debugowanie jest wyłączone."),
    "m_officina_done": ("Il debug è stato spento per l'officina. Riaccendilo a mano quando ti serve.", "Debugging was turned off for the workshop. Turn it back on by hand when you need it.", "La depuración se apagó por el taller. Vuelve a activarla a mano cuando la necesites.", "Das Debugging wurde für die Werkstatt ausgeschaltet. Schalte es bei Bedarf von Hand wieder ein.", "A depuração foi desligada para a oficina. Volta a ligá-la à mão quando precisares.", "Le débogage a été coupé pour l'atelier. Réactive-le à la main quand tu en as besoin.", "Hata ayıklama servis için kapatıldı. Gerektiğinde elle yeniden aç.", "Debugowanie wyłączono na czas serwisu. Włącz je ręcznie, gdy będzie potrzebne."),
    "u_officina": ("Modalità officina attiva: aggiornamenti fermi fino alla fine.", "Workshop mode on: updates are paused until it ends.", "Modo taller activo: actualizaciones detenidas hasta que termine.", "Werkstattmodus aktiv: Updates pausieren bis zum Ende.", "Modo oficina ativo: atualizações paradas até ao fim.", "Mode atelier actif : mises à jour suspendues jusqu'à la fin.", "Servis modu açık: güncellemeler bitene kadar durdu.", "Tryb serwisowy włączony: aktualizacje wstrzymane do końca."),

    # ---- tema dal launcher (0.1.4: testo uguale in tutte le app MG4)
    "s_theme_launcher": ("Il tema segue MG4 Launcher", "The theme follows MG4 Launcher", "El tema sigue a MG4 Launcher", "Das Design folgt MG4 Launcher", "O tema segue o MG4 Launcher", "Le thème suit MG4 Launcher", "Tema MG4 Launcher'ı izler", "Motyw podąża za MG4 Launcher"),
    "s_theme_launcher_sub": ("Giorno e notte cambiano insieme al launcher.", "Day and night change together with the launcher.", "Día y noche cambian junto con el launcher.", "Tag und Nacht wechseln zusammen mit dem Launcher.", "Dia e noite mudam junto com o launcher.", "Jour et nuit changent en même temps que le launcher.", "Gündüz ve gece launcher ile birlikte değişir.", "Dzień i noc zmieniają się razem z launcherem."),
}


def esc(t):
    t = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    t = t.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if t.startswith("?") or t.startswith("@"):
        t = "\\" + t
    return t


def main():
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "app", "res")
    bad = [k for k, v in S.items() if len(v) != len(LANGS)]
    if bad:
        sys.exit("voci senza %d traduzioni: %s" % (len(LANGS), bad))
    for i, lang in enumerate(LANGS):
        folder = "values" if lang == "en" else "values-" + lang
        os.makedirs(os.path.join(root, folder), exist_ok=True)
        lines = ['<?xml version="1.0" encoding="utf-8"?>',
                 '<!-- generato da i18n.py: non modificare a mano -->', '<resources>']
        for k, v in S.items():
            t = v[i]
            fmt = re.search(r"%(\d+\$)?[sd]", t)
            attr = "" if fmt else ' formatted="false"'
            lines.append('    <string name="%s"%s>%s</string>' % (k, attr, esc(t)))
        lines.append("</resources>")
        with open(os.path.join(root, folder, "strings.xml"), "w", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")
    print("%d testi × %d lingue" % (len(S), len(LANGS)))


if __name__ == "__main__":
    main()
