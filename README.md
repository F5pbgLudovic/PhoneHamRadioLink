README EN: puce non trouvée # PhoneHamRadioLink — par F5PBG, 2026

*[English version below](#english)*

**PhoneHamRadioLink** est une application **Android** qui télécommande **[HamRadioLink](https://github.com/F5pbgLudovic/HamRadioLink)** (version 1.34 ou plus) par Wi-Fi : elle affiche **en paysage la face avant du poste** (FT-2000, FTdx10…), rejoue vos touchers sur les vrais boutons, apporte le **son de réception** et permet d'**émettre** (PTT maintenu + micro du téléphone). **Depuis la 1.11** : si le poste choisi dans HamRadioLink (2.05 ou plus) est en vue smartphone (portrait), l'écran du téléphone passe en portrait, la face remplit la hauteur et la barre de boutons se place sous l'image ; un poste en paysage ramène l'affichage en paysage. **Depuis la 1.12** : les fenêtres annexes du PC (mémoires, égaliseur, ampli, journal…) s'affichent en plein écran sur le téléphone, le bouton **Fermer** les ferme aussi sur le PC. **Depuis la 1.13** : toutes les fenêtres déjà ouvertes s'affichent, et en vue zoomée les commandes restent utilisables ; avec HamRadioLink 2.06 ou plus, les listes défilent d'un doigt et les menus déroulants restent dans l'image.

![Face avant en paysage](docs/face-avant.png)

## Fonctions
- **Face avant fidèle** : l'image de la fenêtre HamRadioLink du poste affiché ; un doigt = clic / glisser (potentiomètres) ; appui long = clic droit (verrouille un organe ; sur une flèche d'accord = appui continu, HamRadioLink 1.47+) ; **deux doigts, glisser vertical = molette** (fréquence…). Les menus qui s'ouvriraient sur le PC s'affichent en liste sur le téléphone ; les **fenêtres annexes** (mémoires, ampli, journal…) qui s'ouvrent sur le PC s'affichent en plein écran sur le téléphone (1.12).
- **Son de réception** de la carte son du poste, en continu, **écran éteint** grâce à un service au premier plan (notification avec bouton Arrêter).
- **Émission** : bouton **PTT** à maintenir + micro du téléphone vers la carte son d'émission du poste. Le PTT est **relâché** si le téléphone ne renouvelle plus l'appui (1,2 s), si la liaison tombe, si l'appli quitte l'écran ou si le serveur s'arrête.
- **Verrou** : appui long sur la touche du poste ; tout est ignoré (image, PTT, son, réglages, touche Retour) sauf le sigle rond marche/arrêt (qui reste actif, avec confirmation) jusqu'au déverrouillage par un nouvel appui long. **Sigle rond** = couper l'application (avec confirmation).
- **PTT** au choix : maintenu, ou **un clic pour émettre / un clic pour recevoir** avec délai de sécurité de 30 s à 30 min ; **zoom à deux doigts** (×5) puis déplacement à un doigt ; **fréquence au clavier** par un appui bref sur l'afficheur (FT-2000 et FTdx10, application seule) ; option « le verrou laisse le PTT actif ». Choix **PTT désactivé** (écoute seule). **Bandeau rouge « PAS DE CONNEXION »** quand la liaison est coupée. Accès **4G** : nom No-IP tenu à jour par HamRadioLink 1.47+ (voir AIDE.md).
- **Mise à jour intégrée** : Réglages > onglet **Mise à jour** (automatique ou manuelle) depuis les *releases* de ce dépôt.
- **Réseau LAN / WAN** (un bouton, adresse, port et TLS mémorisés pour chacun), **Tester la connexion**, **Rechercher HamRadioLink**, recherche automatique en cas de perte de liaison (LAN)
- **Sécurité** : défi-réponse HMAC-SHA256 (le mot de passe ne circule pas) ; refusés à distance : éteindre le poste, MENU, Mesure ROS. Liaison **chiffrée TLS 1.2** pour Internet (empreinte du certificat vérifiée, identifiant + mot de passe) ; en clair, réseau local seulement.

![Application verrouillée](docs/verrouille.png)

## Installation
1. **PC** : HamRadioLink 1.34 ou plus > bouton **Serveur** > case **Télécommande Android** ; port (7820 par défaut) et mot de passe (6 caractères au moins). Gardez la fenêtre HamRadioLink ouverte (non réduite) : le téléphone voit le poste qu'elle affiche. Autorisez HamRadioLink dans le pare-feu Windows si besoin.
2. **Téléphone** : téléchargez `PhoneHamRadioLink-X.XX.apk` dans les [Releases](../../releases/latest), installez-le (autoriser les sources inconnues), ouvrez l'appli, **Réglages > Cnx à HRlink** : adresse IP du PC (ou nom Internet), port, identifiant (facultatif), mot de passe ; par Internet : cochez **Liaison chiffrée (TLS)** et utilisez le port TLS (7822).
3. **Son de réception** : dans HamRadioLink, clic droit sur le volume (AF) > carte son du poste. **Émission** : clic droit sur PTT > carte son d'émission de ce poste.

Mode d'emploi détaillé : [AIDE.md](AIDE.md) (français) · [HELP.md](HELP.md) (English).

## Compilation
Java seulement, aucune bibliothèque tierce. JDK 17, SDK Android 34, Gradle 8.x : `gradle assembleRelease` (ou `build.ps1` sous Windows, qui lit le dossier `jdk\` + `gradle\` + `sdk\` de la variable `PHR_TOOLCHAIN` et crée une clé de signature locale au premier lancement). Créez `local.properties` avec `sdk.dir=...`. Une mise à jour n'est acceptée par Android que si l'APK est signé avec la **même clé** que l'appli installée : gardez votre fichier `.jks`.

## Limites
Essais en réel : FT-2000 (réception) et FTdx10 (réception et émission). TLS + identifiant : essayés avec le poste virtuel ; accès réel par Internet non essayé. **L'émission reste à valider** : essayez d'abord avec une charge ou à faible puissance. Les autres postes de HamRadioLink n'ont pas été essayés. Seul le poste affiché dans HamRadioLink est visible. L'image est une capture de la fenêtre.

**Internet** : depuis la 1.01 l'application gère l'**identifiant** et la liaison **TLS** (HamRadioLink 1.36 ou plus : Serveur > Télécommande Android > Accès par Internet chiffré, port 7822 ; ouvrir ce port TCP de la box vers le PC, jamais le port en clair). À la première connexion chiffrée, l'appli affiche l'**empreinte du certificat** à comparer à celle de HamRadioLink. Sur un PC, le programme Windows [WebHamRadioLink](https://github.com/F5pbgLudovic/WebHamRadioLink) fait la même chose.

Licence **GNU GPL v3** — voir [LICENSE](LICENSE) et [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md). **73 de F5PBG.**

---

<a id="english"></a>
# PhoneHamRadioLink — by F5PBG, 2026

**PhoneHamRadioLink** is an **Android** app that remote-controls **[HamRadioLink](https://github.com/F5pbgLudovic/HamRadioLink)** (version 1.34 or later) over Wi-Fi: it shows the **radio front panel in landscape** (FT-2000, FTdx10…), replays your touches on the real controls, brings the **receive audio** and lets you **transmit** (hold-to-talk PTT + phone microphone). **Since 1.11**: when the radio chosen in HamRadioLink (2.05 or later) uses a smartphone (portrait) view, the phone screen switches to portrait, the panel fills the height and the button bar moves under the image; a landscape radio brings the landscape display back. **Since 1.12**: the PC side windows (memories, equalizer, amplifier, log…) are shown full screen on the phone, and the **Fermer** (close) button also closes them on the PC. **Since 1.13**: every window already open is shown, and controls stay usable while zoomed; with HamRadioLink 2.06 or later, lists scroll with one finger and drop-down menus stay inside the picture.

![Front panel in landscape](docs/face-avant.png)

## Features
- **Faithful front panel**: the picture of the HamRadioLink window of the displayed radio; one finger = click / drag (knobs); long press = right click (locks a control; on a tuning arrow = continuous press, HamRadioLink 1.47+); **two fingers, vertical drag = mouse wheel** (frequency…). Menus that would open on the PC are shown as a list on the phone; **side windows** (memories, amplifier, log…) opened on the PC are shown full screen on the phone (1.12).
- **Receive audio** from the radio's sound card, continuously, **screen off** thanks to a foreground service (notification with a Stop button).
- **Transmit**: hold-to-talk **PTT** button + phone microphone to the radio's transmit sound card. PTT is **released** if the phone stops renewing the press (1.2 s), if the link drops, if the app leaves the screen or if the server stops.
- **Lock**: long press the radio key; everything is ignored (picture, PTT, sound, settings, Back key; the round power icon stays active) until a new long press unlocks it. **Round power icon** = quit the app (with confirmation).
- **PTT** your way: hold, or **one tap to transmit / one tap to receive** with a 30 s to 30 min safety time-out; **two-finger zoom** (×5) then one-finger panning; **frequency by keypad** with a short tap on the display (FT-2000 and FTdx10, app-only); « lock leaves PTT active » option. Choice **PTT disabled** (listen only). **Red « PAS DE CONNEXION » banner** when the link is down. **4G** access: No-IP name kept up to date by HamRadioLink 1.47+ (see HELP.md).
- **Built-in updates**: Réglages (settings) > **Mise à jour** tab (automatic or manual) from this repository's *releases*.
- **Security**: HMAC-SHA256 challenge (the password never travels); refused remotely: power off, MENU, SWR measurement. **TLS 1.2** encryption for the Internet (certificate fingerprint checked, user name + password); plain link on the local network only.

## Installation
1. **PC**: HamRadioLink 1.34 or later > **Server** button > **Android remote** box (« Télécommande Android »); port (7820 by default) and password (6 characters minimum). Keep the HamRadioLink window open (not minimised): the phone shows the radio it displays. Allow HamRadioLink through the Windows firewall if asked.
2. **Phone**: download `PhoneHamRadioLink-X.XX.apk` from the [Releases](../../releases/latest), install it (allow unknown sources), open the app, **Réglages > Cnx à HRlink**: PC IP address (or Internet name), port, user name (optional), password; for the Internet switch on **Liaison chiffrée (TLS)** and use the TLS port (7822).
3. **Receive audio**: in HamRadioLink, right-click the volume (AF) knob > the radio's sound card. **Transmit**: right-click PTT > transmit sound card of that radio.

Detailed manual: [HELP.md](HELP.md) (English) · [AIDE.md](AIDE.md) (français).

## Building
Java only, no third-party library. JDK 17, Android SDK 34, Gradle 8.x: `gradle assembleRelease` (or `build.ps1` on Windows, which reads the `jdk\` + `gradle\` + `sdk\` folder given by the `PHR_TOOLCHAIN` variable and creates a local signing key on first run). Create `local.properties` with `sdk.dir=...`. Android only accepts an update if the APK is signed with the **same key** as the installed app: keep your `.jks` file.

## Limits
Tried on real radios: FT-2000 (receive) and FTdx10 (receive and transmit). TLS + user name: tried with the virtual radio; real Internet access not tried. **Transmit still has to be validated**: try it first on a dummy load or at low power. Other HamRadioLink radios have not been tried. Only the radio displayed in HamRadioLink is visible. The picture is a capture of the window.

**Internet**: since 1.01 the app handles the **user name** and the **TLS** link (HamRadioLink 1.36 or later: Serveur > Télécommande Android > encrypted Internet access, port 7822; forward this TCP port on your router to the PC, never the plain port). On the first encrypted connection the app shows the **certificate fingerprint** to compare with HamRadioLink's. On a PC, the Windows program [WebHamRadioLink](https://github.com/F5pbgLudovic/WebHamRadioLink) does the same.

**GNU GPL v3** licence — see [LICENSE](LICENSE) and [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md). **73 de F5PBG.**
