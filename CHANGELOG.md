# Historique des versions

## 1.00 — 2026-11-30

Première version publiée (@F5PBG 2026).

- Télécommande Android de HamRadioLink (1.34 ou plus) par Wi-Fi : face avant du poste affiché (FT-2000, FTdx10…) en **paysage**, touchers rejoués sur les vrais organes (clic, glisser, molette à deux doigts, appui long = clic droit), menus du PC affichés en liste sur le téléphone.
- **Son de réception** (carte son du poste) et **émission** : bouton PTT maintenu + micro du téléphone ; PTT relâché si l'appui n'est pas renouvelé (1,2 s), si la liaison tombe ou si l'appli quitte l'écran.
- **Service au premier plan** : liaison et son gardés écran éteint (notification avec bouton Arrêter).
- **Verrou** (appui long sur la touche du poste) et **sigle rond d'arrêt** avec confirmation.
- **Mise à jour** : Réglages > onglet « Mise à jour » (automatique au démarrage au plus toutes les 6 h, ou recherche manuelle) depuis les releases de ce dépôt.
- Essais en réel : FT-2000 (réception), FTdx10 (réception et émission) ; **émission à valider**.
- Sécurité : défi-réponse HMAC-SHA256 (le mot de passe ne circule pas) ; liaison non chiffrée, réseau local seulement.
