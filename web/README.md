# Portail Web Synchronisé — JCB Bondoukou

Ce dossier `web/` contient l'espace web complet de la **JCB – Jeunesse Consciente de Bondoukou**, directement synchronisé avec la **même base Cloud Firestore** (`ai-studio-android-jcbbondo-56ced4c3-d3fa-48c0-bc26-5a88843e9a8f`) que l'application Android.

## Contenu synchronisé
- **Logo officiel animé en temps réel** (`/public_config/branding`) — tout remplacement depuis l'onglet Admin **Logo & Web** (sur Android ou sur le Web) se propage instantanément aux deux plateformes avec une animation fluide.
- **Compteurs en temps réel** (`/public_stats/summary`) et mode nuit/jour adaptatif.
- **Mêmes écrans** : Accueil, Vie JCB (Actualités, Activités, Sections, Documents, Bureau), Projets, Cotisations (200 FCFA / mois), Profil & Carte numérique QR, Administration.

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
