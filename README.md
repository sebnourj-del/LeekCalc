# Leek Calc

Une bulle flottante qui s'affiche par-dessus **Leek Factory Tycoon**. Elle t'indique le niveau à donner à chaque usine pour transformer tous tes poireaux dans la chaîne la plus rentable.

L'appli ne lit pas l'écran du jeu : elle calcule seulement avec ce que tu saisis. Elle n'utilise pas internet, n'affiche pas de publicité, et tes données restent sur le téléphone (elles ne partent pas non plus dans la sauvegarde Google).

## 1. Construire l'appli sur le PC

Il te faut Android Studio, qui installe le JDK et le SDK Android.

Dans un terminal, depuis ce dossier :

```powershell
.\gradlew.bat test
```

```powershell
.\gradlew.bat assembleDebug
```

La première commande lance les tests. La deuxième fabrique l'appli : `app\build\outputs\apk\debug\app-debug.apk`.

Tu peux aussi ouvrir le dossier dans Android Studio et cliquer sur **Run**.

## 2. Installer l'appli sur le téléphone

### Méthode A : par câble USB

1. Sur le téléphone, active les **Options pour les développeurs** : Paramètres > À propos du téléphone > Informations sur le logiciel, puis touche 7 fois **Numéro de version**.
2. Dans Paramètres > Options pour les développeurs, active **Débogage USB**.
3. Branche le téléphone et accepte la demande « Autoriser le débogage USB ».
4. Sur le PC :

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

(`adb install -r ...` suffit si `adb` est dans ton PATH.)

### Méthode B : en copiant le fichier

1. Copie `app-debug.apk` sur le téléphone (câble, Drive, mail…).
2. Ouvre-le avec l'appli **Mes fichiers**.
3. Android te demande d'autoriser l'installation depuis cette source : accepte pour **Mes fichiers** seulement.

### Si l'installation est bloquée (Samsung)

Sur les Galaxy récents, le **Blocage automatique** (Auto Blocker) empêche d'installer une appli hors du Play Store, même par câble. Désactive-le le temps de l'installation : Paramètres > Sécurité et confidentialité > Blocage automatique. Tu peux le réactiver ensuite.

## 3. Autorisations

Au premier lancement, l'appli explique et demande :

- **Afficher par-dessus les autres applications** : indispensable pour la bulle. Le bouton ouvre le bon écran des réglages : choisis Leek Calc et active l'option.
- **Notifications** (Android 13 et plus) : la notification « Leek Calc est actif » reste affichée tant que la bulle tourne, avec un bouton **Arrêter**.

Si l'option de superposition est grisée ou refusée (« paramètre restreint »), c'est qu'Android protège les applis installées hors du Play Store. Va dans Paramètres > Applications > Leek Calc, touche le menu **⋮** en haut à droite, puis **Autoriser les paramètres restreints**. Réessaie ensuite.

Ce sont les seules autorisations demandées.

## 4. Utilisation

1. Dans l'appli, remplis les onglets **Champs** (vitesse de chaque champ, en poireaux par seconde) et **Usines** (ton niveau et ton nombre d'usines pour chaque recette). La virgule et le point sont acceptés, ainsi que les unités du jeu : `2,5K`, `40M`, `3B`, `1,2a`… Attention à la casse : `B` (milliard) vient avant `a`, `b` vient après.
2. Touche **Lancer la bulle**, puis ouvre le jeu.
3. **Bulle repliée** : déplace-la au doigt. Elle se colle au bord gauche ou droit quand tu la lâches. Pour l'arrêter, fais-la glisser sur le **X** rouge en bas de l'écran.
4. **Touche la bulle** pour ouvrir le panneau. Tu peux le déplacer par sa barre de titre « Leek Calc », et le replier avec le bouton **–**.
5. Quand tu touches un champ de saisie, le clavier s'ouvre et le panneau remonte. Touche **OK** sur le clavier, ou touche le jeu à côté du panneau : le jeu reprend la main.

L'onglet **Plan** te montre, pour le produit choisi (n'importe laquelle des 12 recettes du monde 2, du Jus au Burger Quantique) :

- le gain de base par minute et combien de fois plus que les poireaux vendus bruts ;
- **la prochaine action à faire** : l'usine qui bloque la chaîne, la plus en amont ;
- pour chaque usine : la cadence nécessaire, le niveau à viser avec une seule usine, le nombre d'usines nécessaires à ton niveau actuel, les poireaux à lui envoyer par seconde, et son état (vert **OK**, orange **À améliorer**, gris **À construire**).

L'interrupteur **Réutiliser les sous-produits** est activé par défaut : ce que les usines rendent en plus (jus, extraits, poireaux…) revient dans la chaîne. Désactivé, tout est compté comme vendu et tes usines doivent produire davantage.

Tout ce que tu saisis est enregistré tout de suite, et reste après un redémarrage du téléphone. L'appli et la bulle partagent les mêmes données : une modification d'un côté apparaît aussitôt de l'autre.

## 5. Réglages avancés

Bouton **Réglages** en haut de l'appli :

- **Vitesses au niveau 1** de chaque recette. Elles ont été relevées à la main : si le jeu affiche une autre valeur, corrige-la ici. **Rétablir les valeurs par défaut** remet les valeurs d'origine.
- **Opacité** de la bulle au repos et **taille** du panneau (petit, moyen, grand).
- **Réinitialiser toutes les données**.

## 6. Modifier les données du jeu dans le code

Tout est dans `app/src/main/java/com/leekcalc/app/domain/` :

| Fichier | Contenu |
|---|---|
| `Recettes.kt` | Les 12 recettes : nom, prix de vente, vitesse au niveau 1, ingrédients et ce qu'elles rendent en plus |
| `Chaines.kt` | Calcule chaque chaîne à partir des ingrédients ; les sous-produits rendus sont réutilisés dans la chaîne |
| `Calculs.kt` | Les formules |
| `Formats.kt` | L'affichage des nombres et des cadences |

Les valeurs par défaut des champs et des usines sont dans `data/EtatJeu.kt`.

Après une modification, relance `.\gradlew.bat test` : les tests vérifient les valeurs de contrôle (niveau 7 pour le Steak, multiplicateurs 31,9 / 58,8 / 112,4, etc.). Si tu changes volontairement une donnée du jeu, adapte le test qui la contrôle dans `app/src/test/`.

## 7. Organisation du code

- `domain` : calculs purs en Kotlin, sans Android, testés par `app/src/test/`.
- `data` : l'état sauvegardé (`EtatJeu`) et son stockage DataStore (`Depot`).
- `ui` : l'appli principale et les trois onglets, partagés avec la bulle.
- `overlay` : le service de premier plan, la bulle et le panneau flottant.

Les tests de `app/src/testDebug/` utilisent Robolectric : ils vérifient le stockage, les écrans et la bulle sans téléphone. Ils écrivent des captures d'écran dans `app/build/captures/`.
