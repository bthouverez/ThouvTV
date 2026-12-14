# Thouv'

Appli Android TV d'exercices de calcul pour enfants : les doubles (1 + 1 … 10 + 10)
ou les tables de multiplication (de 0 à 10, au choix). Une partie = 10 calculs différents,
15 secondes par calcul, réponse tapée avec les chiffres de la télécommande.

En option, un **gardien** bloque les autres applis de la télé tant que l'enfant n'a pas fait 10/10 ;
la télé reste ensuite débloquée pendant 1 h.

## Premier lancement

Au premier lancement, l'appli ouvre l'écran des réglages et demande de choisir un **code parent**
(4 chiffres, tapés deux fois). Ensuite, taper ce code sur l'écran d'accueil (rien ne s'affiche
pendant la saisie) ouvre les réglages :

- l'exercice proposé (doubles ou tables) et les tables travaillées ;
- débloquer la télé pendant 1 h, ou la rebloquer tout de suite ;
- changer le code parent.

## Installation

Il faut [Android Studio](https://developer.android.com/studio) (pour le SDK et `adb`) et la TV
en mode développeur : *Paramètres > Système > À propos*, cliquer 7 fois sur *Build*, puis activer
le *débogage USB / ADB* dans les options pour les développeurs. Noter l'adresse IP de la TV.

```powershell
adb connect <IP-de-la-TV>:5555        # accepter l'autorisation qui s'affiche sur la TV
./gradlew.bat assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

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

## Projet

Kotlin, sans dépendance AndroidX ; minSdk 26, targetSdk 35. Les icônes sont générées depuis
`design/logo_source.webp` par `design/make_icons.py`.
