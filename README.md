# Bulle de Secours

**Bulle de Secours** est une application Android qui ajoute une bulle flottante donnant accès aux commandes essentielles du téléphone. Elle a été conçue à l'origine pour un Motorola One 5G Ace dont les boutons physiques étaient défaillants.

## Fonctionnalités

- Navigation : Accueil, Retour et applications récentes.
- Commandes : volume, notifications, réglages rapides, menu d'alimentation et verrouillage de l'écran.
- Raccourcis : capture d'écran, commandes multimédia, lampe torche et caméra.
- Bulle personnalisable : taille, opacité, position et boutons affichés.

## Compatibilité

- Android 9 ou version ultérieure (API 28+).
- Testée à l'origine sur un Motorola One 5G Ace sous Android 10. Le comportement peut varier selon le fabricant et la version d'Android.

## Installation et activation

1. Téléchargez et installez l'APK, ou générez-le avec Android Studio / Gradle :

   ```bash
   ./gradlew assembleDebug
   ```

   L'APK de débogage se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.
2. Ouvrez **Bulle de Secours**, puis activez son service dans les paramètres d'accessibilité d'Android.
3. Autorisez l'exemption d'optimisation de batterie si Android ou le fabricant interrompt le service en arrière-plan.

L'accès au service d'accessibilité est nécessaire pour afficher la bulle et exécuter les commandes système. Android demande de l'autoriser explicitement. Sur Android 13 ou version ultérieure, une installation hors Play Store peut aussi nécessiter d'autoriser les paramètres restreints de l'application.

## Confidentialité

- L'application ne déclare pas de permission Internet.
- Le service d'accessibilité est configuré pour ne pas récupérer le contenu de l'écran ni écouter les événements d'accessibilité.

## Limites connues

- La bulle ne peut pas rallumer un écran éteint. Utilisez une méthode de réveil prise en charge par votre appareil.
- Android bloque les captures d'écran dans les applications qui les protègent (par exemple certaines applications bancaires ou de streaming).
- Le redémarrage direct n'est pas autorisé pour une application ordinaire : la commande ouvre le menu d'alimentation, où le redémarrage peut être sélectionné.
