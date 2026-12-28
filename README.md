# Suivi Candidatures — Android v1.2 locale — catégories personnalisées

Application Android hors ligne de suivi des candidatures, en français. Une seule catégorie Général au départ. Le tableau de bord propose des raccourcis « Candidature » et « Entretien ». La catégorie Entretiens est créée au premier enregistrement uniquement. Le formulaire entretien est simplifié : Entreprise, Date, Mail, Date d’entretien, statut et notes. Les catégories peuvent être renommées, ou supprimées seulement si elles sont vides. Les anciennes dates d’appels et d’entretiens restaurées sont préservées dans les notes. L’utilisateur peut créer ses propres catégories et choisir un modèle (Général, État, Privé, École, Entretien). Dashboard, graphiques, recherche, fiches modifiables, export CSV, sauvegarde JSON et restauration JSON. Enregistrement dans les préférences privées du téléphone, sans Internet, sans serveur, sans Excel et sans sauvegarde automatique vers le cloud.

## Confidentialité
Cette version du code source prête pour GitHub ne contient ni le classeur réel, ni les 365 candidatures, ni les sauvegardes, ni la clé de signature privée. Le fichier seed.json ne contient aucune fiche et démarre avec la seule catégorie Général. Les données se saisissent dans l’application ou se restaurent à partir d’une sauvegarde JSON existante, sur décision de l’utilisateur. Cette version autonome est dérivée du code d’origine, avec la synchronisation Excel retirée.

## Ouvrir et compiler
Dans Android Studio, ouvrir ce dossier (racine contenant settings.gradle), utiliser JDK 17, Gradle 8.7 et Android SDK 35. Synchroniser Gradle, puis Build > Build APK(s). Le projet utilise une configuration Gradle classique, sans wrapper fourni ; Android Studio peut provisionner la version de Gradle. Il conserve le même identifiant d'application. Un APK signé avec une autre clé ne pourra pas être installé comme mise à jour de l'APK d'origine : ne pas désinstaller cette dernière sans avoir exporté une sauvegarde.

## Publier le code sur GitHub
1. Créer un nouveau dépôt GitHub, de préférence **privé**, sans README ni .gitignore.
2. Extraire ce ZIP puis ouvrir un terminal dans le dossier Suivi_Candidatures_Dynamic_Source.
3. Exécuter :

```bash
git init
git add .
git commit -m "Initial commit - Suivi Candidatures categories"
git branch -M main
git remote add origin https://github.com/VOTRE_COMPTE/Suivi_Candidatures.git
git push -u origin main
```

Remplacer VOTRE_COMPTE et le nom du dépôt par l'URL GitHub exacte. S'authentifier via Git Credential Manager ou GitHub CLI, sans partager de token ou de mot de passe. Ne jamais ajouter de classeur Excel, sauvegarde utilisateur ou keystore dans le dépôt.

## Structure
- android/src : activité Java et stockage local.
- android/assets/index.html : interface mobile, gestion des données locales.
- android/assets/seed.json : une catégorie Général et aucune fiche.
- android/res : icônes, style.
- android/AndroidManifest.xml : identité, permissions (aucune permission Internet), configuration Android.
