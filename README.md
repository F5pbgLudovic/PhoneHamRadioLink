# PhoneHamRadioLink — par F5PBG, 2026

*[English version below](#english)*

**PhoneHamRadioLink** est une application **Android** qui télécommande **[HamRadioLink](https://github.com/F5pbgLudovic/HamRadioLink)** (version 1.34 ou plus) par Wi-Fi : elle affiche **en paysage la face avant du poste** (FT-2000, FTdx10…), rejoue vos touchers sur les vrais boutons, apporte le **son de réception** et permet d'**émettre** (PTT maintenu + micro du téléphone).

![Face avant en paysage](docs/face-avant.png)

## Fonctions
- **Face avant fidèle** : l'image de la fenêtre HamRadioLink du poste affiché ; un doigt = clic / glisser (potentiomètres) ; **appui long = clic droit** (verrou d'un organe, menus) ; **deux doigts, glisser vertical = molette** (fréquence…). Les menus qui s'ouvriraient sur le PC s'affichent en liste sur le téléphone.
- **Son de réception** de la carte son du poste, en continu, **écran éteint** grâce à un service au premier plan (notification avec bouton Arrêter).
- **Émission** : bouton **PTT** à maintenir + micro du téléphone vers la carte son d'émission du poste. Le PTT est **relâché** si le téléphone ne renouvelle plus l'appui (1,2 s), si la liaison tombe, si l'appli quitte l'écran ou si le serveur s'arrête.
- **Verrou** : appui long sur la touche du poste ; tout est ignoré (image, PTT, son, réglages, arrêt, touche Retour) jusqu'au déverrouillage par un nouvel appui long. **Sigle rond** = couper l'application (avec confirmation).
- **Mise à jour intégrée** : Réglages > onglet **Mise à jour** (automatique ou manuelle) depuis les *releases* de ce dépôt.
- **Sécurité** : défi-réponse HMAC-SHA256 (le mot de passe ne circule pas) ; refusés à distance : éteindre le poste, MENU, Mesure ROS. La liaison n'est **pas chiffrée** : réseau local seulement (VPN si besoin).

![Application verrouillée](docs/verrouille.png)

## Installation
1. **PC** : HamRadioLink 1.34 ou plus > bouton **Serveur** > case **Télécommande Android** ; port (7820 par défaut) et mot de passe (6 caractères au moins). Gardez la fenêtre HamRadioLink ouverte (non réduite) : le téléphone voit le poste qu'elle affiche. Autorisez HamRadioLink dans le pare-feu Windows si besoin.
2. **Téléphone** : téléchargez `PhoneHamRadioLink-X.XX.apk` dans les [Releases](../../releases/latest), installez-le (autoriser les sources inconnues), ouvrez l'appli, **Réglages > Cnx à HRlink** : adresse IP du PC, port, mot de passe (même réseau Wi-Fi).
3. **Son de réception** : dans HamRadioLink, clic droit sur le volume (AF) > carte son du poste. **Émission** : clic droit sur PTT > carte son d'émission de ce poste.

Mode d'emploi détaillé : [AIDE.md](AIDE.md) (français) · [HELP.md](HELP.md) (English).

## Compilation
Java seulement, aucune bibliothèque tierce. JDK 17, SDK Android 34, Gradle 8.x : `gradle assembleRelease` (ou `build.ps1` sous Windows, qui lit le dossier `jdk\` + `gradle\` + `sdk\` de la variable `PHR_TOOLCHAIN` et crée une clé de signature locale au premier lancement). Créez `local.properties` avec `sdk.dir=...`. Une mise à jour n'est acceptée par Android que si l'APK est signé avec la **même clé** que l'appli installée : gardez votre fichier `.jks`.

## Limites
Essais en réel : FT-2000 (réception) et FTdx10 (réception et émission). **L'émission reste à valider** : essayez d'abord avec une charge ou à faible puissance. Les autres postes de HamRadioLink n'ont pas été essayés. Seul le poste affiché dans HamRadioLink est visible. L'image est une capture de la fenêtre.

**Important** : si vous avez renseigné un **identifiant** dans HamRadioLink (1.36) ou coché **TLS seulement**, l'application Android ne peut plus se connecter (laissez l'identifiant vide, liaison en clair sur le réseau local). Pour un accès **par Internet chiffré**, utilisez le programme Windows [WebHamRadioLink](https://github.com/F5pbgLudovic/WebHamRadioLink).

Licence **GNU GPL v3** — voir [LICENSE](LICENSE) et [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md). **73 de F5PBG.**

---

<a id="english"></a>
# PhoneHamRadioLink — by F5PBG, 2026

**PhoneHamRadioLink** is an **Android** app that remote-controls **[HamRadioLink](https://github.com/F5pbgLudovic/HamRadioLink)** (version 1.34 or later) over Wi-Fi: it shows the **radio front panel in landscape** (FT-2000, FTdx10…), replays your touches on the real controls, brings the **receive audio** and lets you **transmit** (hold-to-talk PTT + phone microphone).

![Front panel in landscape](docs/face-avant.png)

## Features
- **Faithful front panel**: the picture of the HamRadioLink window of the displayed radio; one finger = click / drag (knobs); **long press = right click** (lock a control, menus); **two fingers, vertical drag = mouse wheel** (frequency…). Menus that would open on the PC are shown as a list on the phone.
- **Receive audio** from the radio's sound card, continuously, **screen off** thanks to a foreground service (notification with a Stop button).
- **Transmit**: hold-to-talk **PTT** button + phone microphone to the radio's transmit sound card. PTT is **released** if the phone stops renewing the press (1.2 s), if the link drops, if the app leaves the screen or if the server stops.
- **Lock**: long press the radio key; everything is ignored (picture, PTT, sound, settings, quit, Back key) until a new long press unlocks it. **Round power icon** = quit the app (with confirmation).
- **Built-in updates**: Réglages (settings) > **Mise à jour** tab (automatic or manual) from this repository's *releases*.
- **Security**: HMAC-SHA256 challenge (the password never travels); refused remotely: power off, MENU, SWR measurement. The link is **not encrypted**: local network only (use a VPN if needed).

## Installation
1. **PC**: HamRadioLink 1.34 or later > **Server** button > **Android remote** box (« Télécommande Android »); port (7820 by default) and password (6 characters minimum). Keep the HamRadioLink window open (not minimised): the phone shows the radio it displays. Allow HamRadioLink through the Windows firewall if asked.
2. **Phone**: download `PhoneHamRadioLink-X.XX.apk` from the [Releases](../../releases/latest), install it (allow unknown sources), open the app, **Réglages > Cnx à HRlink**: PC IP address, port, password (same Wi-Fi network).
3. **Receive audio**: in HamRadioLink, right-click the volume (AF) knob > the radio's sound card. **Transmit**: right-click PTT > transmit sound card of that radio.

Detailed manual: [HELP.md](HELP.md) (English) · [AIDE.md](AIDE.md) (français).

## Building
Java only, no third-party library. JDK 17, Android SDK 34, Gradle 8.x: `gradle assembleRelease` (or `build.ps1` on Windows, which reads the `jdk\` + `gradle\` + `sdk\` folder given by the `PHR_TOOLCHAIN` variable and creates a local signing key on first run). Create `local.properties` with `sdk.dir=...`. Android only accepts an update if the APK is signed with the **same key** as the installed app: keep your `.jks` file.

## Limits
Tried on real radios: FT-2000 (receive) and FTdx10 (receive and transmit). **Transmit still has to be validated**: try it first on a dummy load or at low power. Other HamRadioLink radios have not been tried. Only the radio displayed in HamRadioLink is visible. The picture is a capture of the window.

**Important**: if you set a **user name** in HamRadioLink (1.36) or ticked **TLS only**, the Android app can no longer connect (leave the user name empty, plain link on the local network). For **encrypted Internet access** use the Windows program [WebHamRadioLink](https://github.com/F5pbgLudovic/WebHamRadioLink).

**GNU GPL v3** licence — see [LICENSE](LICENSE) and [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md). **73 de F5PBG.**
