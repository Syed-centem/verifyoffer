# VerifyOffer — Real-Time Job Offer, Internship Scam & Ghost-Posting Verification Engine

VerifyOffer protects students, freshers, and job seekers from recruitment fraud, typosquatted lookalike employer domains, upfront fee traps, and ghost job postings.

## Architecture

- **Backend (`/backend`)**: Java 17+, Spring Boot 3.3.5, Spring Security (JWT Access + Refresh Tokens), Spring Data JPA / Hibernate, Bean Validation, Spring Scheduling, Apache PDFBox 3.0.3, MySQL 8.x (`verifyoffer_db`).
- **Frontend (`/frontend`)**: React 18+, Vite, Tailwind CSS, Framer Motion, Lucide React, Recharts, Axios with JWT auto-refresh interceptors.

## Quick Start (Windows)

1. Ensure **MySQL 8.x** is running on `localhost:3306` (default user `root`, empty password — or set `DB_USER` / `DB_PASSWORD` environment variables before launching).
2. Double-click or run `start-verifyoffer.bat` from the project root.
   - `verifyoffer_db` is auto-created via JDBC (`createDatabaseIfNotExist=true`) and seeded with 100+ verified corporate domains, 15 historical scam reports, ghost-job statistics, and demo accounts.
3. Open **http://localhost:5173** in your browser.

### Demo Accounts (1-Click Fill in Sign-In Modal)
- **Student**: `student@verifyoffer.com` / `Student@123`
- **Admin**: `admin@verifyoffer.com` / `Admin@123`

## Manual Build & Verification Commands

### Backend
```powershell
cd backend
mvn clean test
mvn spring-boot:run
```

### Frontend
```powershell
cd frontend
npm install
npm run build
npm run dev
```
