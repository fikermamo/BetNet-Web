# Bet Net — Technology Stack

| Layer | Technology | Version / Details |
| :--- | :--- | :--- |
| **Frontend** | React, Vite, React Router, Lucide Icons, Vanilla CSS3 | React `19.1`, Vite `6.3`, `tokens.css` design tokens (`Manrope` + `Inter`) |
| **Backend** | Java, Spring Boot, Spring Security, Spring WebMVC, Spring Validation, Spring Mail | Java `25`, Spring Boot `4.1.3`, BCrypt(12), Session + CSRF (`X-XSRF-TOKEN`) |
| **Database** | Firebase Cloud Firestore (NoSQL) | `com.google.firebase:firebase-admin:9.4.3`, transactional uniqueness guards |
| **File Storage** | Firebase Cloud Storage | Private bucket mediated by `FirebaseStorageService` + `FileUploadValidator` |
| **Build Tools** | Apache Maven, npm | Maven `3.9+`, Node.js + npm |
| **Hosting** | Firebase Hosting (Frontend) + Google Cloud Run (Backend) | `firebase.json`, `backend/Dockerfile` |
