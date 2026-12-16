# PhoneHamRadioLink 1.05 — aide (français) — @F5PBG 2026

Télécommande **Android** de [HamRadioLink](https://github.com/F5pbgLudovic/HamRadioLink) (1.34 ou plus, à télécharger sur https://github.com/F5pbgLudovic/HamRadioLink/releases/latest) par Wi-Fi : face avant du poste en paysage, son de réception, émission. Essais en réel : FT-2000 (réception), FTdx10 (réception et émission). **Depuis la 1.11** : si le poste choisi dans HamRadioLink (2.05 ou plus) est en vue smartphone (portrait), l'écran du téléphone passe en portrait, la face remplit la hauteur et la barre de boutons se place sous l'image ; un poste en paysage ramène l'affichage en paysage. **Depuis la 1.12** : les fenêtres annexes du PC (mémoires, égaliseur, ampli, journal…) s'affichent en plein écran sur le téléphone, le bouton **Fermer** les ferme aussi sur le PC. **Depuis la 1.13** : toutes les fenêtres déjà ouvertes s'affichent, et en vue zoomée les commandes restent utilisables ; avec HamRadioLink 2.06 ou plus, les listes défilent d'un doigt et les menus déroulants restent dans l'image.

![Face avant](docs/face-avant.png)

## Mise en route
1. **PC** : HamRadioLink > bouton **Serveur** > case **Télécommande Android** ; choisir le port (7820 par défaut) et un mot de passe (6 caractères au moins) ; OK. Le poste affiché dans HamRadioLink est celui que voit le téléphone (fenêtre ouverte, non réduite). Windows peut demander d'autoriser HamRadioLink dans le pare-feu.
2. **Téléphone** : installer `PhoneHamRadioLink-X.XX.apk` (autoriser les sources inconnues), ouvrir l'appli, **Réglages** : adresse IP du PC (ex. 192.168.0.1) ou nom Internet, port, **identifiant** (facultatif), mot de passe, interrupteur **Liaison chiffrée (TLS)** pour Internet. Même réseau Wi-Fi que le PC.
   Option : Bouton **Tester la connexion** : vérifie l'adresse, le port, le TLS, la réponse de HamRadioLink et le mot de passe, et indique la cause en cas d'échec (port fermé sur la box, mauvais port, case TLS, mot de passe).
   Option : Bouton **Rechercher HamRadioLink** : trouve automatiquement le serveur (ports 7800-7899 de l'adresse saisie, 7820-7829 sur le réseau local) et reporte adresse, port et TLS.
   Option : Si la liaison est perdue en réseau LAN, l'appli cherche seule HamRadioLink sur le réseau local (diffusion UDP, ou ports 7820-7829) et met les réglages à jour s'il n'y en a qu'un.
   Option : Bouton **Débogage sans fil (options développeur)** : ouvre les options pour les développeurs d'Android (pour travailler par le wifi avec un PC).
   Bouton **Réseau LAN (local) / WAN (internet)** : un clic change d'adresse, de port et de TLS, mémorisés pour chaque réseau.
3. **Son de réception** : dans HamRadioLink, clic droit sur le bouton de volume (AF) > choisir la carte son du poste. **Émission** : clic droit sur PTT > carte son d'émission de ce poste.

## Utilisation
- **Un doigt** : toucher = clic ; glisser = potentiomètres et curseurs ; **appui long = clic droit** (verrou d'un organe, menus). **Deux doigts, glisser vertical** = molette (fréquence, etc.).
- Les menus qui s'ouvriraient sur le PC s'affichent en liste sur le téléphone.
- **Fenêtres annexes** (panneau des mémoires, ampli, journal…) : une fenêtre qui s'ouvre sur le PC s'affiche en plein écran sur le téléphone (mêmes gestes) ; le bouton **Fermer** la ferme aussi sur le PC. Toutes les fenêtres ouvertes sur le PC s'affichent, même celles ouvertes avant la connexion ; pas de clavier du téléphone dans ces fenêtres.
- **Doigt maintenu** (0,4 s, sans bouger) : l'appui est envoyé tout de suite et tenu jusqu'au lever du doigt, ce qui fait défiler la fréquence avec les flèches d'accord de HamRadioLink **1.38** ; sans effet si l'option « appui long = clic droit » est activée.
- **Barre de gauche** : touche du poste (choix du poste ouvert dans HamRadioLink), **Son** actif/coupé, **Réglages**, état de la liaison, **sigle rond** = couper l'application (confirmation), **PTT** (maintenir pour émettre).
- **Verrou** : appui long sur la touche du poste > *Verrouiller l'application*. Tout est alors ignoré (image, PTT, Son, Réglages, touche Retour) sauf le **sigle rond marche/arrêt**, qui reste actif (avec confirmation) ; la touche devient orange ; **appui long dessus = déverrouiller**. Le verrou est mémorisé.
- **Son écran éteint** : un service au premier plan (notification avec bouton Arrêter) garde la liaison et le son ; l'image est coupée en arrière-plan et le PTT relâché.

## Mise à jour
Réglages > onglet **Mise à jour** : version installée, case **Mise à jour automatique** (au démarrage, au plus toutes les 6 h ; jamais si l'appli est verrouillée ou en émission), bouton **Rechercher**, bouton **Installer**. L'appli lit la dernière *release* du dépôt GitHub, télécharge l'APK puis Android demande de confirmer. À la première fois : autoriser « Installer des applis inconnues » pour PhoneHamRadioLink (page ouverte par l'appli) ; Google Play Protect peut proposer d'analyser l'appli.

**Première mise à jour, pas à pas**
1. Réglages > Mise à jour > **Rechercher** : l'appli indique « Nouvelle version X disponible ».
2. **Installer** : la première fois, Android ouvre la page « Installation d'applis inconnues ». Activer **« Autoriser les applis de cette source »**, puis revenir en arrière (flèche en haut à gauche) et appuyer de nouveau sur **Installer**. Cette autorisation est un réglage de sécurité du téléphone : elle se donne à la main, une seule fois.
3. Google **Play Protect** demande « Cette appli est inconnue de Play Protect » : **Analyser l'appli** (l'APK est envoyé à Google pour un contrôle de quelques secondes, aucune donnée du téléphone) ; « Ne pas installer l'appli » annule la mise à jour. La fenêtre peut revenir à chaque mise à jour.
4. Confirmer **Installer / Mettre à jour** dans la fenêtre d'Android : l'appli se relance dans la nouvelle version, les réglages de connexion sont conservés.
5. Si « Recherche impossible » s'affiche : pas de réseau, ou aucune version publiée sur le dépôt.
Une mise à jour ne fonctionne que si l'APK est signé avec la même clé que l'appli installée.
## Réglages PTT et écran (onglet « PTT / écran »)
- **PTT** : *Maintenir pour émettre* (relâcher = réception, comme avant) ou *Un clic pour émettre, un clic pour recevoir* avec un **délai de sécurité réglable de 30 s à 30 min** (retour automatique en réception ; compte à rebours affiché sur le bouton). L'émission est aussi coupée si la liaison tombe, si l'appli quitte l'écran ou si le verrou est mis (sauf option ci-dessous). HamRadioLink a son propre délai de sécurité (clic droit sur PTT) : le plus court coupe l'émission.
- **Zoom** : deux doigts qui s'écartent (jusqu'à ×5) ; vue agrandie, **un glissé immédiat déplace la vue**, un appui bref reste un clic, et un doigt **posé sans bouger 0,4 s saisit la commande** (potentiomètre, curseur) que l'on peut alors faire glisser ; deux doigts qui glissent ensemble sans changer d'écart = molette ; en rapprochant les doigts jusqu'à ×1 la vue se recale. L'image est reçue en 1500 px de large : très agrandie, elle devient floue.
- **PTT désactivé** (1.05) : 3e choix de l'onglet « PTT / écran » : écoute seule, le bouton PTT est grisé, affiche « PTT désactivé » et ne fait rien.
- **Appui long = clic droit de HamRadioLink** : **activé par défaut depuis la 1.05** (0,55 s : verrou d'un organe, menus). Sur une **flèche d'accord** (coins du bas d'une molette) l'appui long reste un **appui continu** (défilement de la fréquence) : demande HamRadioLink 1.47 ou plus (avec une version plus ancienne l'appli le détecte et l'appui long envoie un simple clic droit). Interrupteur coupé = ni verrou ni zone : doigt maintenu 0,4 s = appui continu partout (1.04).
- **Le verrou laisse le PTT actif** : interrupteur ; le verrouillage se fait toujours par appui long sur la touche du poste, mais le bouton PTT reste utilisable (les autres commandes sont ignorées).
- **Fréquence au clavier** : un **appui bref sur l'afficheur de fréquence** ouvre le clavier numérique. **Fonction de l'application seule : aucune version particulière de HamRadioLink n'est nécessaire.** Saisie en MHz avec le point (14.074), ou kHz (14074), ou Hz (14074000) ; le résultat en Hz s'affiche avant « Valider ». L'application règle le poste chiffre par chiffre avec la molette de l'afficheur : le poste passe brièvement par 30 kHz puis arrive à la fréquence demandée. **Valable pour les dispositions d'origine du FT-2000 et du FTdx10** (un afficheur déplacé dans HamRadioLink ne serait pas retrouvé). L'appui bref ne sélectionne donc plus un chiffre (la molette à deux doigts reste possible) ; refusé pendant l'émission.

## Accès par Internet (TLS)
Depuis la 1.01 : HamRadioLink **1.36 ou plus** > Serveur > Télécommande Android > **Accès par Internet chiffré (TLS)** (port 7822), identifiant facultatif, option « TLS seulement ». Sur la box, **rediriger ce port TCP** vers le PC du poste (jamais le port en clair) ; adresse changeante : nom d'hôte dynamique. Dans l'appli : adresse publique ou nom, **port TLS**, identifiant, mot de passe, **Liaison chiffrée (TLS)**.
À la **première connexion chiffrée**, l'appli affiche l'**empreinte SHA-256** du certificat : la comparer à celle de HamRadioLink (Serveur > Télécommande Android), puis « Faire confiance ». Si elle change ensuite, la connexion est refusée (Réglages > « Oublier le certificat mémorisé » si c'est normal). Après un refus (mot de passe, certificat) l'appli **n'insiste pas** : le serveur bloque 10 minutes une adresse après 5 mots de passe faux.


## Depuis la 4G avec un nom No-IP (HamRadioLink 1.47 ou plus)
1. Créer un compte gratuit sur noip.com et un **nom d'hôte** (ex. monposte.ddns.net).
2. HamRadioLink > Serveur : cocher **Nom No-IP**, saisir nom d'hôte, compte (ou identifiants DDNS) et mot de passe, **Mettre à jour maintenant** pour essayer. HamRadioLink contrôle ensuite l'adresse publique toutes les 5 minutes et ne met à jour No-IP qu'en cas de changement.
3. Sur la box : rediriger le port **TLS 7822** vers le PC du poste (jamais le port en clair), cocher « TLS seulement ».
4. Dans l'application (4G ou Wi-Fi de quelqu'un d'autre) : adresse = le nom No-IP, port 7822, identifiant, mot de passe, case **TLS** ; vérifier l'empreinte à la première connexion.

## Sécurités
PTT relâché si le téléphone ne renouvelle plus l'appui (1,2 s), si la liaison tombe, si l'appli quitte l'écran ou si le serveur s'arrête ; le mot de passe ne circule pas (défi HMAC-SHA256) ; refusés à distance : éteindre le poste, MENU, Mesure ROS. La liaison est chiffrée si l'option TLS est activée ; en clair, réseau local seulement.

## Voir aussi
Programme Windows [WebHamRadioLink](https://github.com/F5pbgLudovic/WebHamRadioLink) : même serveur, même liaison chiffrée, pour un PC distant.

## Limites
**L'émission reste à valider** (essayée avec le FTdx10 : commencer sur une charge ou à faible puissance) ; non essayé : FT-2000 en émission, écoute de plusieurs heures, autres postes. Seul le poste affiché dans HamRadioLink est visible. Image = capture de la fenêtre : plus elle est grande, plus l'image est nette.
