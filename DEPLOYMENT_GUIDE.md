# Bet Net — Deployment Guide (Google Cloud Run + Firebase)

## 1. Prerequisites
- Google Cloud & Firebase project with **Cloud Firestore** (Native mode) and **Firebase Storage** enabled.
- `gcloud` CLI and `firebase-tools` CLI installed and authenticated.

---

## 2. Deploy Firestore & Storage Security Rules
From the repository root:
```bash
firebase deploy --only firestore:rules,firestore:indexes,storage
```
Both `firestore.rules` and `storage.rules` deny direct client access; all data and file access flows through the Spring Boot backend via the Firebase Admin SDK.

---

## 3. Deploy Backend to Google Cloud Run
1. Build and deploy from `backend/`:
   ```bash
   gcloud run deploy bet-net-backend \
     --source ./backend \
     --platform managed \
     --region us-central1 \
     --allow-unauthenticated \
     --set-env-vars "BETNET_PERSISTENCE_PROVIDER=firestore,BETNET_STORAGE_PROVIDER=firebase,FIREBASE_PROJECT_ID=YOUR_PROJECT_ID,FIREBASE_STORAGE_BUCKET=YOUR_PROJECT_ID.appspot.com,BETNET_CORS_ALLOWED_ORIGINS=https://YOUR_PROJECT_ID.web.app,BETNET_COOKIE_SAME_SITE=none,BETNET_COOKIE_SECURE=true"
   ```
2. Grant the Cloud Run service account **Cloud Datastore User** and **Storage Object Admin** roles (or mount `FIREBASE_CREDENTIALS_JSON` via Google Secret Manager).
3. Configure SMTP (`SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM`) for email verification.

---

## 4. Deploy Frontend to Firebase Hosting
1. Set `frontend/.env.production`:
   ```env
   VITE_API_BASE_URL=https://YOUR_CLOUD_RUN_SERVICE_URL
   ```
2. Build and deploy:
   ```bash
   cd frontend
   npm ci
   npm run build
   cd ..
   firebase deploy --only hosting
   ```
