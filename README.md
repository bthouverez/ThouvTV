# ThouvTV

Appli Android TV d'exercices de calcul pour enfants : les doubles (1 + 1 … 10 + 10),
les tables de multiplication (de 0 à 10, au choix) ou des petits calculs (additions et
soustractions de 0 à 20, classiques ou à trous : « … − 7 = 3 »). Une partie = 10 calculs différents,
15 secondes par calcul (réglable), réponse tapée avec les chiffres de la télécommande.

En option, un **gardien** bloque les autres applis de la télé tant que l'enfant n'a pas atteint le score demandé
(10/10 par défaut, réglable) ;
la télé reste ensuite débloquée pendant 1 h.

## Premier lancement

Au premier lancement, l'appli ouvre l'écran des réglages et demande de choisir un **code parent**
(4 chiffres, tapés deux fois). Ensuite, taper ce code sur l'écran d'accueil (rien ne s'affiche
pendant la saisie) ouvre les réglages :

- l'exercice proposé (doubles, tables ou petits calculs) et les tables travaillées ;
- pour chaque exercice, le temps par question (5 à 60 s) et le score qui débloque la télé (1 à 10 sur 10) ;
- débloquer la télé (chaque appui ajoute 1 h), ou la rebloquer tout de suite ;
- changer le code parent.

Après 5 min sans activité, les réglages se referment et l'appli revient à l'accueil.

## Installation

L'appli toute prête est dans [`apk/ThouvTV.apk`](apk/ThouvTV.apk) : pas besoin de la compiler.

1. Mettre la TV en mode développeur : *Paramètres > Système > À propos*, cliquer 7 fois sur *Build*,
   puis activer le *débogage USB / ADB* dans les options pour les développeurs.
   Noter l'adresse IP de la TV (*Paramètres > Réseau*).
2. Sur l'ordinateur, installer les [outils `adb`](https://developer.android.com/tools/releases/platform-tools)
   (dézipper suffit), puis :

```powershell
adb connect <IP-de-la-TV>:5555        # accepter l'autorisation qui s'affiche sur la TV
adb install -r apk/ThouvTV.apk
```

L'appli apparaît dans la liste des applis de la TV sous le nom **ThouvTV**.

Sans ordinateur, on peut aussi copier `ThouvTV.apk` sur une clé USB et l'ouvrir avec un
gestionnaire de fichiers sur la TV (il faut alors autoriser l'installation d'applis inconnues
pour ce gestionnaire). Mais `adb` reste nécessaire pour activer le gardien ci-dessous.

### Recompiler (optionnel)

Avec [Android Studio](https://developer.android.com/studio) installé :

```powershell
./gradlew.bat assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Une version compilée sur un autre ordinateur n'a pas la même signature : pour l'installer par-dessus
celle de `apk/`, il faut d'abord désinstaller l'ancienne (`adb uninstall fr.thouv.hello`),
ce qui efface les scores et les réglages.

## Activer le gardien (blocage des autres applis)

Le gardien est un service d'accessibilité. Sans lui, l'appli marche normalement mais ne bloque rien.

```powershell
adb shell settings put secure enabled_accessibility_services fr.thouv.hello/fr.thouv.hello.GuardianService
adb shell settings put secure accessibility_enabled 1
```

Sur les TV **TCL**, il faut aussi autoriser l'appli à démarrer toute seule, sinon le système
refuse de lancer le gardien :

```powershell
adb shell appops set fr.thouv.hello AUTO_START allow
```

Puis relancer les deux commandes `settings put` ci-dessus.

Pour désactiver le gardien : `adb shell settings put secure enabled_accessibility_services ""`,
ou désinstaller l'appli (le gardien part avec elle).

## Lampe témoin Home Assistant (optionnel)

L'appli peut prévenir un webhook Home Assistant de l'état de la télé : `POST <adresse>?etat=…` avec
`bloquee`, `debloquee` ou `gagne` (série réussie). Les couleurs se règlent dans Home Assistant.
L'adresse se met dans `local.properties` (jamais commité), puis on recompile :

```properties
maison.webhook=http://<IP>:8123/api/webhook/<identifiant>
```

L'APK de `apk/` est compilé sans adresse (aucun appel réseau) :

```powershell
./gradlew.bat assembleDebug -PsansMaison
```

## Projet

Kotlin, sans dépendance AndroidX ; minSdk 26, targetSdk 35. Les icônes sont générées depuis
`design/logo_source.webp` par `design/make_icons.py`.
