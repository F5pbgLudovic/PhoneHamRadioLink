# PhoneHamRadioLink 1.05 — help (English) — @F5PBG 2026

**Android** remote control for [HamRadioLink](https://github.com/F5pbgLudovic/HamRadioLink) (1.34 or later, download from https://github.com/F5pbgLudovic/HamRadioLink/releases/latest) over Wi-Fi: the radio front panel in landscape, receive audio, transmit. Tried on real radios: FT-2000 (receive), FTdx10 (receive and transmit). **Since 1.11**: when the radio chosen in HamRadioLink (2.05 or later) uses a smartphone (portrait) view, the phone screen switches to portrait, the panel fills the height and the button bar moves under the image; a landscape radio brings the landscape display back. **Since 1.12**: the PC side windows (memories, equalizer, amplifier, log…) are shown full screen on the phone, and the **Fermer** (close) button also closes them on the PC. **Since 1.13**: every window already open is shown, and controls stay usable while zoomed; with HamRadioLink 2.06 or later, lists scroll with one finger and drop-down menus stay inside the picture.

![Front panel](docs/face-avant.png)

## Getting started
1. **PC**: HamRadioLink > **Server** button > **Android remote** box (French UI: « Télécommande Android »); set the port (7820 by default) and a password (6 characters minimum); OK. The phone shows the radio currently displayed in HamRadioLink (window open, not minimised). Windows may ask to allow HamRadioLink through the firewall.
2. **Phone**: install `PhoneHamRadioLink-X.XX.apk` (allow unknown sources), open the app, **Réglages** (settings): PC IP address (e.g. 192.168.0.1) or Internet name, port, **user name** (optional), password, **Liaison chiffrée (TLS)** switch for the Internet. Same Wi-Fi network as the PC.
   Option : **Test connection** button: checks address, port, TLS, HamRadioLink answer and password, and tells the likely cause on failure (port closed on the router, wrong port, TLS box, password).
   Option : **Search HamRadioLink** button: finds the server automatically (ports 7800-7899 of the typed address, 7820-7829 on the local network) and fills in address, port and TLS.
   Option : If the link is lost on the LAN network, the app searches the local network for HamRadioLink by itself (UDP broadcast, or ports 7820-7829) and updates the settings if exactly one is found.
   Option : **Débogage sans fil (options développeur)** button: opens Android developer options (to work over wifi with a PC).
   **LAN (local) / WAN (Internet) network** button: one click switches address, port and TLS, remembered for each network.
3. **Receive audio**: in HamRadioLink, right-click the volume (AF) knob > choose the radio's sound card. **Transmit**: right-click PTT > transmit sound card of that radio.

## Use
- **One finger**: tap = click; drag = knobs and sliders; **long press = right click** (lock a control, menus). **Two fingers, vertical drag** = mouse wheel (frequency, etc.).
- Menus that would open on the PC are shown as a list on the phone.
- **Side windows** (memory panel, amplifier, log…): a window that opens on the PC is shown full screen on the phone (same gestures); the **Fermer** (close) button also closes it on the PC. All windows open on the PC are shown, even those open before the connection; no phone keyboard in these windows.
- **Finger held** (0.4 s, without moving): the press is sent at once and held until the finger lifts, which scrolls the frequency with HamRadioLink **1.38** tuning arrows; no effect if the "long press = right click" option is on.
- **Left bar**: radio key (choose among the radios open in HamRadioLink), **Son** (sound) on/off, **Réglages** (settings), link status, **round power icon** = quit the app (confirmation), **PTT** (hold to transmit).
- **Lock**: long press the radio key > *Verrouiller l'application* (lock). Everything is then ignored (image, PTT, sound, settings, Back key) except the **round power symbol**, which stays active (with confirmation); the key turns orange; **long press it to unlock**. The lock is remembered.
- **Sound with the screen off**: a foreground service (notification with a Stop button) keeps the link and the audio; the picture stops in the background and PTT is released.

## Updates
Settings (Réglages) > **Mise à jour** tab: installed version, **Mise à jour automatique** switch (at start-up, at most every 6 h; never when locked or transmitting), **Rechercher** (search) and **Installer** (install) buttons. The app reads the latest GitHub *release*, downloads the APK, then Android asks for confirmation. First time: allow « Install unknown apps » for PhoneHamRadioLink (the app opens that page); Google Play Protect may offer to scan the app.

**First update, step by step**
1. Réglages > Mise à jour > **Rechercher** (search): the app shows « Nouvelle version X disponible » (new version X available).
2. **Installer** (install): the first time, Android opens the « Installation d'applis inconnues » (install unknown apps) page. Turn on **« Autoriser les applis de cette source »** (allow apps from this source), go back (top-left arrow) and press **Installer** again. This is a phone security setting: it is given by hand, once.
3. Google **Play Protect** asks about an app it does not know: **Analyser l'appli** (scan the app: the APK is sent to Google for a few-second check, no phone data) ; « Ne pas installer l'appli » cancels the update. The window may come back at each update.
4. Confirm **Installer / Mettre à jour** in Android's window: the app restarts in the new version, the connection settings are kept.
5. If « Recherche impossible » (search failed) appears: no network, or no release published on the repository.
An update only works if the APK is signed with the same key as the installed app.
## PTT and screen settings (« PTT / écran » tab)
- **PTT**: *Maintenir pour émettre* (hold to transmit, release = receive, as before) or *Un clic pour émettre, un clic pour recevoir* (one tap to transmit, one tap to receive) with a **safety time-out adjustable from 30 s to 30 min** (automatic return to receive; countdown shown on the button). Transmission is also cut if the link drops, if the app leaves the screen or if the lock is set (except with the option below). HamRadioLink has its own safety time-out (right-click PTT): the shorter one cuts transmission.
- **Zoom**: two fingers moving apart (up to ×5); while zoomed, **an immediate drag pans the view**, a short tap is still a click, and a finger **held still for 0.4 s grabs the control** (knob, slider) which you can then drag; two fingers sliding together without changing spacing = mouse wheel; pinching back to ×1 re-centres the view. The picture is received 1500 px wide: strongly zoomed, it gets blurry.
- **PTT disabled** (1.05): third choice of the « PTT / écran » tab: listen only, the PTT button is greyed, shows « PTT désactivé » and does nothing.
- **Long press = HamRadioLink right click**: **on by default since 1.05** (0.55 s: lock a control, menus). On a **tuning arrow** (bottom corners of a dial) the long press stays a **continuous press** (frequency scrolling): needs HamRadioLink 1.47 or later (with an older version the app detects it and a long press sends a plain right click). Switch off = no lock and no zones: finger held 0.4 s = continuous press everywhere (1.04).
- **The lock leaves PTT active**: switch; locking is still done by a long press on the radio key, but the PTT button stays usable (other controls are ignored).
- **Frequency by keypad**: a **short tap on the frequency display** opens the numeric keypad. **App-only feature: no particular HamRadioLink version is needed.** Enter MHz with the dot (14.074), or kHz (14074), or Hz (14074000); the result in Hz is shown before « Valider ». The app sets the radio digit by digit with the display's mouse wheel: the radio briefly goes through 30 kHz then reaches the requested frequency. **Works for the original layouts of the FT-2000 and the FTdx10** (a display moved in HamRadioLink would not be found). A short tap therefore no longer selects a digit (the two-finger wheel still works); refused while transmitting.

## Internet access (TLS)
Since 1.01: HamRadioLink **1.36 or later** > Serveur > Télécommande Android > **Accès par Internet chiffré (TLS)** (encrypted Internet access, port 7822), optional user name, « TLS seulement » (TLS only) option. On your router **forward this TCP port** to the radio PC (never the plain port); changing address: dynamic DNS host name. In the app: public address or name, **TLS port**, user name, password, **Liaison chiffrée (TLS)**.
On the **first encrypted connection** the app shows the certificate **SHA-256 fingerprint**: compare it with HamRadioLink's (Serveur > Télécommande Android), then « Faire confiance » (trust). If it changes later the connection is refused (Réglages > « Oublier le certificat mémorisé » if expected). After a refusal (password, certificate) the app **does not retry**: the server blocks an address for 10 minutes after 5 wrong passwords.


## From 4G with a No-IP host name (HamRadioLink 1.47 or later)
1. Create a free account on noip.com and a **host name** (e.g. myradio.ddns.net).
2. HamRadioLink > Server: tick **Nom No-IP**, enter host name, account (or DDNS credentials) and password, **Mettre à jour maintenant** to test. HamRadioLink then checks the public address every 5 minutes and only updates No-IP when it changes.
3. On the router: forward **TLS port 7822** to the radio PC (never the plain port), tick « TLS seulement ».
4. In the app (4G or someone else's Wi-Fi): address = the No-IP name, port 7822, user name, password, **TLS** box; check the fingerprint on the first connection.

## Safety
PTT is released if the phone stops renewing the press (1.2 s), if the link drops, if the app leaves the screen or if the server stops; the password never travels (HMAC-SHA256 challenge); refused remotely: power off, MENU, SWR measurement. The link is **not encrypted**: local network only.

## See also
Windows program [WebHamRadioLink](https://github.com/F5pbgLudovic/WebHamRadioLink): same server, same encrypted link, for a remote PC.

## Limits
**Transmit still has to be validated** (tried with the FTdx10: start on a dummy load or at low power); not tried: FT-2000 transmitting, hours of listening, other radios. Only the radio displayed in HamRadioLink is visible. The picture is a capture of the window: the larger it is, the sharper the picture.
