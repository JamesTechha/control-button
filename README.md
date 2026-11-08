# Bulle Flottante de Secours (Android)

Application Android personnelle en Kotlin conçue pour remplacer les **boutons physiques (volume et alimentation) défaillants** ainsi que les touches de navigation système, particulièrement optimisée pour le **Motorola One 5G Ace** (Android 10 / API 29).

---

## 1. Fonctionnalités et Architecture

L'application repose sur un service d'accessibilité autonome (`BubbleAccessibilityService`) :
- **Bulle flottante permanente** (`TYPE_ACCESSIBILITY_OVERLAY`) :
  - Déplaçable au doigt avec aimantation automatique aux bords gauche et droit de l'écran.
  - Taille configurable (48 à 56 dp, par défaut 52 dp).
  - Baisse automatique d'opacité au repos après 3 secondes d'inactivité (réglable, par défaut 40%).
  - Mémorisation persistante de la dernière position et maintien lors des rotations d'écran.
- **Panneau de secours (Grille 4 colonnes)** :
  - **Navigation système** : Accueil (`Home`), Retour (`Back`), Récents (`Recents`).
  - **Commandes système** : Notifications, Réglages rapides, Menu d'alimentation (`Power`), Redémarrer (`Redémarrer (menu power)`), Verrouiller l'écran (`Lock Screen`), Capture d'écran temporisée (`Screenshot`).
  - **Gestion du volume** : Volume +, Volume −, Muet (avec maintien ouvert du panneau et répétition automatique en appui long toutes les 150 ms).
  - **Commandes multimédia** : Morceau précédent, Lecture / Pause, Morceau suivant.
  - **Outils rapides** : Lampe torche (avec synchronisation de l'icône via `TorchCallback`), Caméra.
- **Écran de configuration (`MainActivity`)** :
  - Statut en temps réel du service d'accessibilité et raccourci d'activation.
  - Exemption d'optimisation de batterie et conseils pour Motorola.
  - Sliders pour la taille de la bulle et l'opacité au repos.
  - Interrupteurs pour le retour haptique et l'auto-fermeture du panneau après action.
  - Réorganisation et activation/désactivation personnalisée de chaque bouton.

---

## 2. Respect strict de la confidentialité et des ressources

- **0 permission INTERNET** : aucune connexion réseau, aucune fuite ni transmission de données.
- **Aucune lecture de contenu d'écran** : `canRetrieveWindowContent="false"` et aucun événement d'accessibilité écouté.
- **Aucun service au premier plan obligatoire** ni notification permanente intrusive. Le service d'accessibilité est relancé automatiquement par Android après un redémarrage.

---

## 3. Compilation du projet

### Méthode 1 : Avec Android Studio
1. Lancez Android Studio.
2. Choisissez **Open** et sélectionnez le dossier racine du projet (`control button`).
3. Attendez la synchronisation Gradle (Gradle Kotlin DSL).
4. Allez dans le menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. L'APK sera généré dans `app/build/outputs/apk/debug/app-debug.apk`.

### Méthode 2 : En ligne de commande (Gradle Wrapper)
Sous Windows :
```cmd
gradlew.bat assembleDebug
```
Sous Linux / macOS / WSL :
```bash
./gradlew assembleDebug
```

---

## 4. Installation et activation sur le téléphone

### Étape 1 : Installation par ADB (sideload)
Connectez votre Motorola One 5G Ace avec le débogage USB activé :
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
*(ou installez directement le fichier `app-debug.apk` généré).*

### Étape 2 : Activation du service d'accessibilité
1. Ouvrez l'application **Bulle de Secours**.
2. Appuyez sur **Ouvrir les paramètres d'accessibilité**.
3. Dans la liste des services installés, sélectionnez **Bulle de Secours** et activez l'interrupteur.
4. Confirmez l'invite du système. La bulle flottante apparaît immédiatement au bord de votre écran.

> **Note Android 13+** *(non requis sur ce téléphone sous Android 10)* : Si l'APK est installé hors Play Store sur Android 13 ou version ultérieure et que le commutateur est grisé, allez dans *Infos sur l'appli > menu ⋮ > Autoriser les paramètres restreints*.

### Étape 3 : Fiabilité en arrière-plan (Indispensable pour Motorola)
Les surcouches constructeur (dont Motorola) peuvent fermer les services en arrière-plan lors de veilles prolongées :
1. Dans l'application, touchez **Désactiver l'optimisation de batterie** et validez l'exemption.
2. Ouvrez l'écran des **Applications récentes** de votre téléphone.
3. Touchez l'icône de l'application **Bulle de Secours** en haut de la vignette et sélectionnez **Verrouiller** (cadenas). Cela empêche Android de tuer l'application quand vous videz la mémoire.

---

## 5. Limites techniques connues

1. **Réveil de l'écran éteint** :
   - Quand l'écran est complètement éteint et en veille, la bulle n'est pas affichée et ne peut pas rallumer l'écran (le CPU et l'affichage sont en sommeil).
   - **Solutions matérielles/logicielles pour réveiller le téléphone sans bouton Power** :
     - Utiliser le **capteur d'empreinte digitale** à l'arrière.
     - Activer dans les réglages Motorola les options gestuelles : **Toucher pour réveiller** (double appui sur l'écran) ou **Lever pour réveiller** (*Attentive Display / Moto Actions*).
     - Brancher le chargeur ou câble USB.
2. **Écran de verrouillage** :
   - La fenêtre de la bulle intègre le drapeau de compatibilité `FLAG_SHOW_WHEN_LOCKED` pour rester visible au-dessus de l'écran de verrouillage dès que l'écran est allumé.
3. **Capture d'écran dans les applications sécurisées** :
   - Les applications bancaires ou de streaming protégées par `FLAG_SECURE` (DRM) bloquent la capture d'écran, ce qui est le comportement de sécurité normal d'Android.
4. **Redémarrage de l'appareil** :
   - Android interdit à toute application normale non-rootée de redémarrer directement le système. Le bouton **Redémarrer (menu power)** ouvre instantanément la boîte de dialogue d'alimentation où vous n'avez plus qu'à toucher l'option « Redémarrer ».

---

## 6. Structure du projet

```
control button/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/wrapper/gradle-wrapper.properties
├── README.md
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/
        │   ├── drawable/ (icônes vectorielles et formes d'habillage)
        │   ├── layout/
        │   │   ├── activity_main.xml (écran de configuration)
        │   │   ├── view_floating_bubble.xml (bulle tactile déplaçable)
        │   │   ├── view_control_panel.xml (panneau 4 colonnes)
        │   │   ├── item_control_button.xml (bouton de commande >= 48dp)
        │   │   └── item_button_config.xml (ligne de réorganisation)
        │   ├── values/ (strings.xml en français, colors.xml, themes.xml)
        │   └── xml/accessibility_service_config.xml
        └── java/com/antigravity/rescuebubble/
            ├── ActionType.kt (définition des 17 actions)
            ├── ActionHandler.kt (exécution système, capture, volume, caméra, lampe)
            ├── SettingsStore.kt (persistance SharedPreferences)
            ├── BubbleAccessibilityService.kt (gestionnaire WindowManager et cycle de vie)
            ├── ButtonConfigAdapter.kt (réorganisation des boutons)
            ├── MainActivity.kt (UI d'accueil et gestion des permissions)
            └── ui/ControlButtonAdapter.kt (adaptateur du panneau avec auto-repeat)
```
