# Portail Web Synchronisé — JCB Bondoukou

Ce dossier `web/` contient l'espace web complet de la **JCB – Jeunesse Consciente de Bondoukou**, directement synchronisé avec la **même base Cloud Firestore** (`ai-studio-android-jcbbondo-56ced4c3-d3fa-48c0-bc26-5a88843e9a8f`) que l'application Android.

## Contenu synchronisé
- **Logo officiel animé en temps réel** (`/public_config/branding`) — tout remplacement depuis l'onglet Admin **Logo & Web** (sur Android ou sur le Web) se propage instantanément aux deux plateformes avec une animation fluide.
- **Compteurs en temps réel** (`/public_stats/summary`) et mode nuit/jour adaptatif.
- **Mêmes écrans** : Accueil, Vie JCB (Actualités, Activités, Sections, Documents, Bureau), Projets, Cotisations (200 FCFA / mois), Profil & Carte numérique QR, Administration.

## Prévisualiser en local sur votre ordinateur
Comme ce projet AI Studio cible Android, l'émulateur intégré n'affiche que l'application mobile. Pour prévisualiser le portail web :
1. Exportez/téléchargez le projet et ouvrez un terminal dans le dossier racine.
2. Lancez :
   ```bash
   python3 -m http.server 8000
   ```
3. Ouvrez `http://localhost:8000` dans votre navigateur (`localhost` est déjà autorisé par défaut pour tester la connexion Google).

## Déploiement sur GitHub Pages (recommandé si votre code est sur GitHub)
Un fichier `index.html` (et `.nojekyll`) est placé à la racine du dépôt et charge directement `web/styles.css`, `web/app.js` et `web/assets/` pour éviter toute erreur 404.
1. Poussez les dernières modifications sur votre dépôt GitHub.
2. Sur GitHub, ouvrez **Settings → Pages → Build and deployment**.
3. Choisissez **Deploy from a branch**, branche `main`, dossier **`/ (root)`**, puis cliquez sur **Save**.
4. Dans la console **Firebase Authentication → Settings → Authorized domains**, ajoutez votre domaine GitHub Pages (ex. `votre-compte.github.io`) pour activer la connexion Google.
5. Collez l'URL publique HTTPS du site dans l'onglet **Admin → Logo & Web** de l'application Android.

## Déploiement rapide sur Firebase Hosting
1. Dans `firebase.json`, ajoutez :
   ```json
   "hosting": {
     "public": "web",
     "ignore": ["firebase.json", "**/.*", "**/node_modules/**"]
   }
   ```
2. Déployez :
   ```bash
   firebase deploy --only hosting
   ```
3. Dans la console **Firebase Authentication → Settings → Authorized domains**, ajoutez le domaine HTTPS hébergé pour activer Google Sign-In.
4. Saisissez cette URL HTTPS dans l'onglet **Admin → Logo & Web** de l'application Android pour l'ouvrir directement depuis le mobile.
