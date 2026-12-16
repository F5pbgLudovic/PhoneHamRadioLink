# Historique des versions

## 1.13 — 2026-12-16

- Fenêtres annexes : un seul bouton **Fermer** (le bouton « Masquer » est supprimé) ; fermer sur le téléphone ferme aussi la fenêtre sur le PC.
- **Vue zoomée** : un glissé immédiat déplace la vue ; appui bref = clic ; doigt maintenu 0,4 s sans bouger = saisit la commande (potentiomètre, curseur) que l'on peut ensuite faire glisser ; deux doigts = zoom / molette comme avant.
- Fenêtres annexes : toutes les fenêtres ouvertes sur le PC s'affichent, même celles ouvertes avant la connexion.
- Avec HamRadioLink 2.06 ou plus (côté PC, rien à changer dans l'application) : les listes des fenêtres défilent d'un doigt, les menus déroulants des organes et les listes déroulantes (préréglages de l'égaliseur) restent dans l'image à leur place au lieu d'une grande boîte de choix.
- versionCode 20.

## 1.12 — 2026-12-16

- **Fenêtres annexes du PC sur le téléphone** (panneau des mémoires, ampli, journal…) : la fenêtre qui s'ouvre sur le PC après la connexion s'affiche en plein écran sur le téléphone, touchers renvoyés au PC (HamRadioLink 2.0 ou plus ; protocole W/L/G/D/N/B). Boutons « Masquer » (cache sans fermer sur le PC) et « Fermer sur le PC ». Fenêtres déjà ouvertes à la connexion : non affichées d'office. Pas de saisie au clavier du téléphone dans ces fenêtres (pas encore).
- versionCode 19.

## 1.11 — 2026-12-16

- **Vue smartphone (portrait)** : quand HamRadioLink (2.05 ou plus) envoie une face plus haute que large (poste importé en portrait ou face pivotée en vue config), l'écran passe en portrait, la face remplit la hauteur et la barre de boutons (Poste, son, Réglages, marche/arrêt, PTT) se place sous l'image ; une face en paysage ramène l'affichage en paysage (MainActivity.applyPortrait). Affichage vérifié sur un téléphone en USB ; appuis tactiles non essayés ; libellés de la barre parfois coupés sur petit écran.
- versionCode 18.

## 1.10 — 2026-12-11

- **Verrouillage** : la touche marche/arrêt (rond rouge) reste utilisable quand l'application est verrouillée (confirmation « Couper l'application ? » conservée) ; le verrou est mémorisé et revient après un redémarrage.
- Réglages : bouton « Débogage sans fil (options développeur) » (ouvre les options pour les développeurs d'Android).
- **Nouvelle icône** : miniature de l'affichage de l'application, indicatif F5PBG à la place de la fréquence, S-mètre dessous (app/src/main/res/drawable/ic_launcher.png ; ancienne version vectorielle dans _hors-github/ic_launcher-vecteur.xml).
- versionCode 17.

## 1.09 — 2026-12-10

- **Recherche automatique quand la liaison est perdue** (plus de 15 s, réseau « LAN » seulement, au plus toutes les 2 min, pas après un refus de mot de passe) : découverte par diffusion UDP (« HRL? », port 7823 ; HamRadioLink 1.97 ou plus), sinon balayage TCP des ports 7820 à 7829 du réseau local. Un seul serveur trouvé : réglages LAN mis à jour et liaison relancée ; plusieurs : message « Plusieurs HamRadioLink trouvés ».
- versionCode 16.

## 1.08 — 2026-12-10

- **Bouton « Rechercher HamRadioLink »** (Réglages > Connexion) : recherche automatique d'un serveur HamRadioLink : ports 7800 à 7899 de l'adresse saisie, puis ports 7820 à 7829 de chaque PC du réseau local. Un port n'est retenu que si le serveur répond comme la télécommande ; l'appli indique « en clair » ou « TLS » et reporte adresse, port et TLS dans les Réglages au choix d'une ligne.
- versionCode 15.

## 1.07 — 2026-12-10

- **Bouton « Tester la connexion »** (Réglages > Connexion) : test pas à pas de ce qui est saisi, sans l'enregistrer : adresse du PC (résolution du nom, réseau local ou public), port (joignable, refusé, délai dépassé), liaison chiffrée TLS (empreinte du certificat, comparée à celle mémorisée), réponse de HamRadioLink, identifiant et mot de passe. Chaque échec donne la cause probable. Le test d'identification compte comme une tentative de connexion côté serveur.
- versionCode 14.

## 1.06 — 2026-12-10

- **Bouton Réseau WAN (internet) / Réseau LAN (local)** en haut de l'onglet Connexion : un clic bascule entre les deux réseaux ; l'adresse, le port et la case TLS de chacun restent en mémoire. Au premier lancement, les anciens réglages sont rangés dans WAN s'ils étaient en TLS, sinon dans LAN.
- versionCode 13.

## 1.05 — 2026-12-02

- **Appui long = clic droit de HamRadioLink, activé par défaut** (nouvelle clé de réglage « longpress », défaut oui). Le téléphone envoie l'ordre tactile 5 (appui long) et HamRadioLink décide : flèche d'accord d'une molette = appui continu (défilement de la fréquence), ailleurs = clic droit. HamRadioLink 1.47+ annonce `touch5=1` dans le message d'infos ; avec un serveur plus ancien l'appli envoie un simple clic droit.
- **PTT désactivé** : nouveau choix dans Réglages > PTT / écran (écoute seule) : bouton grisé « PTT désactivé », émission en cours coupée.
- **Liaison non établie : bandeau rouge « PAS DE CONNEXION »** au centre de l'écran (image précédente assombrie) avec la cause ; il disparaît dès que la liaison revient.
- Accès 4G : HamRadioLink 1.47 sait tenir à jour un nom No-IP (Serveur > Nom No-IP) ; dans l'appli : adresse = ce nom, port TLS, case TLS (voir l'aide).
- versionCode 12.

## 1.04 — 2026-11-30

- **Doigt maintenu 0,4 s sans bouger = appui continu** (RemoteView.holdPress, désactivé si « appui long = clic droit » est actif) : permet le défilement de la fréquence avec les flèches d'accord de HamRadioLink 1.38. versionCode 11.

## 1.03 — 2026-11-30

- **Fréquence au clavier entièrement dans l'application** : plus aucune dépendance à une version de HamRadioLink (la 1.02 demandait la 1.37). L'application règle l'afficheur chiffre par chiffre avec la molette (butée basse 30 kHz puis montée jusqu'à la valeur) ; valable pour les dispositions d'origine du FT-2000 et du FTdx10. Les messages Y / K / Z ne sont plus utilisés.

## 1.02 — 2026-11-30

- **Réglages > onglet « PTT / écran »** : PTT *maintenu* ou *un clic pour émettre, un clic pour recevoir* avec délai de sécurité de 30 s à 30 min (compte à rebours sur le bouton) ; **appui long = clic droit désactivé par défaut** (option) ; option **le verrou laisse le PTT actif**.
- **Zoom à deux doigts** (jusqu'à ×5) et **déplacement à un doigt** ; molette = deux doigts qui glissent ensemble.
- **Fréquence au clavier** : appui bref sur l'afficheur de fréquence (HamRadioLink **1.37 ou plus**, *remplacé en 1.03 par une saisie faite par l'application seule*) ; saisie en MHz, kHz ou Hz.

## 1.01 — 2026-11-30

- **Accès par Internet** : identifiant facultatif et **liaison TLS 1.2** (HamRadioLink 1.36 ou plus) ; certificat auto-signé reconnu par son **empreinte SHA-256** (demandée à la première connexion, refus si elle change, bouton « Oublier le certificat mémorisé ») ; après un refus (mot de passe, certificat) l'appli ne réessaie plus (le serveur bloque l'adresse après 5 échecs).
- Réglages > Cnx à HRlink : champs Identifiant et interrupteur TLS.

## 1.00 — 2026-11-30

Première version publiée (@F5PBG 2026).

- Télécommande Android de HamRadioLink (1.34 ou plus) par Wi-Fi : face avant du poste affiché (FT-2000, FTdx10…) en **paysage**, touchers rejoués sur les vrais organes (clic, glisser, molette à deux doigts, appui long = clic droit), menus du PC affichés en liste sur le téléphone.
- **Son de réception** (carte son du poste) et **émission** : bouton PTT maintenu + micro du téléphone ; PTT relâché si l'appui n'est pas renouvelé (1,2 s), si la liaison tombe ou si l'appli quitte l'écran.
- **Service au premier plan** : liaison et son gardés écran éteint (notification avec bouton Arrêter).
- **Verrou** (appui long sur la touche du poste) et **sigle rond d'arrêt** avec confirmation.
- **Mise à jour** : Réglages > onglet « Mise à jour » (automatique au démarrage au plus toutes les 6 h, ou recherche manuelle) depuis les releases de ce dépôt.
- Essais en réel : FT-2000 (réception), FTdx10 (réception et émission) ; **émission à valider**.
- Sécurité : défi-réponse HMAC-SHA256 (le mot de passe ne circule pas) ; liaison non chiffrée, réseau local seulement.
