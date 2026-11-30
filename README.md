# VerifyOffer — Real-Time Job Offer, Internship Scam & Ghost-Posting Verification Engine

VerifyOffer protects students, freshers, and job seekers from recruitment fraud, typosquatted lookalike employer domains, upfront fee traps, scanned-image PDF scams, and ghost job postings.

## Screenshots

### Hero & 4-Layer Verification Workbench
![VerifyOffer Hero and Offer Verification Workbench](docs/screenshots/hero-workbench.png)

### Forensic Verdict Card (Authenticity Gauge, DNS/MX Telemetry & Findings)
![VerifyOffer Forensic Verdict Card](docs/screenshots/forensic-verdict.png)

### Community Scam Intelligence Ledger
![VerifyOffer Community Scam Ledger](docs/screenshots/scam-ledger.png)

### Ghost-Posting Transparency Tracker
![VerifyOffer Ghost-Posting Tracker](docs/screenshots/ghost-tracker.png)

---

## Key Capabilities

- **Multi-Layer Forensic Engine (`OfferForensicEngine`)**:
  - Live DNS `A` and JNDI `MX` mail-server verification on recruiter email domains and job URLs.
  - Levenshtein distance typosquatting checks against 100+ verified corporate domains plus free webmail impersonator detection.
  - Weighted NLP heuristics for upfront fee/UPI deposit traps, urgency coercion, unrealistic CTC outliers, and statutory identifiers (`CIN` / `GSTIN`).
- **Digital & Scanned-Image PDF OCR**:
  - Apache PDFBox extracts selectable text and detects embedded/full-page scanned images; Tesseract.js converts scanned images into readable text with **Read Aloud**, **Copy**, and `.txt` export.
- **Crowd-Verified Scam Ledger & Anti-Brigading Consensus**:
  - SHA-256 deduplication (`reportCount`), duplicate-vote protection, and weighted trust consensus before flagging domains.
- **Ghost-Job Transparency Tracker**:
  - Community-sourced response rates, 90+ day stagnant posting telemetry, interactive Recharts visualizations, and expandable employer logs.

## Architecture

- **Backend (`/backend`)**: Java 17+, Spring Boot 3.3.5, Spring Security (JWT Access + Refresh Tokens), Spring Data JPA / Hibernate, Bean Validation, Spring Scheduling, Apache PDFBox 3.0.3, MySQL 8.x (`verifyoffer_db`).
- **Frontend (`/frontend`)**: React 18+, Vite, Tailwind CSS, Framer Motion, Lucide React, Recharts, Tesseract.js (local WASM + English traineddata), Axios with JWT auto-refresh interceptors.

## Quick Start (Windows)

1. Ensure **MySQL 8.x** is running on `localhost:3306`. Set `DB_PASSWORD` in your environment (or locally in `start-verifyoffer.bat` without committing it) if your `root` user requires a password.
2. Double-click or run `start-verifyoffer.bat` from the project root:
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

## Cloud Deployment

- **Backend (`/backend/Dockerfile`)**: Deploy on Render or Railway with `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS`.
- **Frontend (`/frontend`)**: Deploy on Vercel or Netlify (`npm run build` → `dist`) with `VITE_API_URL=https://<your-backend-url>/api`.
