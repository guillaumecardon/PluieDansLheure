# Pluie dans l'heure 🌧️

**Pluie dans l'heure** est une application Android qui porte bien son nom, conçue pour fournir des prévisions de précipitations précises dans l'heure directement sur votre écran d'accueil grâce à un widget.
Vous en avez ras-le-bol de lancer l'application Météo-France, subir une pub, attendre que les données chargent, déplier un encart pour voir les prévisions de pluie ? Bah voila, là c'est directement en widget sur le bureau.

---

## 🚀 Fonctionnalités Principales

- **Widget Écran d'Accueil Interactif (Jetpack Glance)** : Affiche une timeline heure par heure des prévisions de pluie (pas de pluie, faibles, modérées, fortes).
- **Mise à Jour en Arrière-Plan** : Utilisation de **WorkManager** pour actualiser automatiquement les données météorologiques toutes les 30 minutes (nécessite une connexion réseau).
- **Géolocalisation Automatique** : Récupération de la position précise de l'utilisateur (via *Fused Location Provider*) pour afficher la météo exacte de son emplacement.
- **Sécurité et Authentification API** : Génération dynamique de jetons JWT signés en HMAC-SHA256 pour interroger l'API Météo-France en toute sécurité.
- **Persistance au Redémarrage** : Reprogrammation automatique des tâches de fond après le redémarrage de l'appareil (`BootReceiver`).
- **Interface Moderne** : Écran d'accueil principal en Jetpack Compose (Material 3) permettant de gérer les autorisations de localisation et d'afficher les instructions d'installation du widget.

---

## 🛠️ Stack Technique

- **Langage** : [Kotlin](https://kotlinlang.org/) (v2.1.0)
- **UI Framework** : [Jetpack Compose](https://developer.android.com/jetpack/compose) & Material 3
- **Widgets d'écran d'accueil** : [Jetpack Glance](https://developer.android.com/jetpack/androidx/releases/glance) (v1.2.0)
- **Tâches de fond** : [Android WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) (v2.12.0)
- **Localisation** : Google Play Services Location (v21.4.0)
- **Build System** : Gradle avec Version Catalogs (`libs.versions.toml`)
- **SDK Cible** : Android 17 (compileSdk/targetSdk 37, minSdk 29)

---

## ⚙️ Configuration & Installation

Pour compiler et exécuter le projet, vous devez configurer la clé secrète de l'API Météo-France :

1. Créez (ou modifiez) un fichier `local.properties` à la racine du projet (`D:/laragon/www/PluieDansHeure/local.properties`).
2. Ajoutez votre clé secrète sous la forme suivante :
   ```properties
   METEO_SECRET=votre_cle_secrete_meteo_france
   ```
   *(Une valeur par défaut de secours est inclue pour le développement).*

3. Ouvrez le projet dans [Android Studio](https://developer.android.com/studio) et lancez la compilation/déploiement sur un émulateur ou un appareil physique (Android 14+ / API 36+).

---

## 📱 Utilisation

1. Lancez l'application **Pluie** sur votre appareil.
2. Autorisez l'accès à la géolocalisation lorsque demandé.
3. Rendez-vous sur votre écran d'accueil, maintenez l'appui pour ouvrir le sélecteur de widgets et ajoutez le widget **"Pluie dans l'heure"**.
4. Touchez le widget à tout moment pour forcer son rafraîchissement.

---
