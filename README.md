# Learn Without Limits

Learn Without Limits is a full-stack e-learning platform where Learners browse Courses and ordered Modules, sit server-owned proctored exams, earn publicly verifiable Certificates with Credential IDs, pay certificate fees via Razorpay, connect with peers, chat in real time over WebSocket/STOMP, and use an AI study assistant with a local deterministic fallback.

Built for the IT643 Software Design and Testing project.

## Live Application URL

- **Configured production domain:** `https://elearning.bitecodes.com` (referenced in `Frontend/src/config/api.js` and `Backend/src/main/resources/application-dev.properties`).
- **Verification status:** **NOT VERIFIED** from this environment (no live deployment test was executed). To deploy, run the Spring Boot JAR with `SPRING_PROFILES_ACTIVE=prod` (or PostgreSQL `DB_URL`/`DB_USERNAME`/`DB_PASSWORD`, `JWT_SECRET`, `APP_FRONTEND_URL`, and Razorpay/SMTP/Cloudinary secrets) behind HTTPS, and serve the `Frontend/build` static bundle with `REACT_APP_API_BASE` pointing to the backend URL.

## Team

| Name | GitHub |
|---|---|
| Ismail Mansuri | [@BitecodesHub](https://github.com/BitecodesHub) |
| Mohammed Afif Momin | [@Afif-Momin](https://github.com/Afif-Momin) |
| Piyush Tanwani | [@Piyushtanwani](https://github.com/Piyushtanwani) |
| Deep Soni | [@DeepSoni04](https://github.com/DeepSoni04) |

## Main Features

- **Accounts & Onboarding:** Email/password registration with 6-digit OTP verification (5-minute expiry, 5-attempt lockout over 15 minutes), BCrypt password hashing, stateless JWT authentication, and optional Google OAuth ID token sign-in.
- **Catalog:** Courses with auto-generated slugs and ordered Modules (`Module Number`, text content, and images), seeded on startup by `ContentSeeder`.
- **Proctored Exams:** Server-owned `ExamAttempt` sessions drawing up to 25 randomized Exam Questions with per-sitting option re-lettering, signed Exam Draw Tokens, server-enforced timers/autosave, proctor signal weighting, and an Admin integrity review/void console.
- **Certificates & Verification:** Issued once per Learner per Course for a certifiable Exam Attempt with Score >= 80, carrying a unique `BC...` Credential ID, QR code, public verification endpoint, Leaderboard, and automatic revocation/restoration when an Admin voids or clears the underlying attempt.
- **Payments:** Fixed `50.0` INR certificate fee via Razorpay with server-side HMAC-SHA256 signature verification and a single-spend fee ledger (`Payment.certificateId`).
- **Community & Assistant:** Learner Skills, directed Connections (`PENDING`/`ACCEPTED`/`REJECTED`), real-time WebSocket/STOMP + REST messaging between accepted Connections, an in-browser code editor/practice view, and a deterministic offline-capable `AssistantService` (plus Telegram/WhatsApp webhooks).

## Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React 18, React Router 6, Tailwind CSS 3, Framer Motion, Axios, CodeMirror, SockJS/STOMP, jsPDF, qrcode.react |
| Backend | Java 21, Spring Boot 3.3.2, Spring Security + JJWT 0.11.5, Spring Data JPA, Spring WebSocket, Spring Mail, springdoc OpenAPI 2.2.0 |
| Database | H2 (zero-setup `dev` & test default in PostgreSQL mode) / PostgreSQL (production) |
| Integrations | Razorpay Java SDK 1.4.8, Cloudinary 1.37.0, Google API Client 2.2.0, SMTP |
| Testing | JUnit 5, Mockito, Spring Security Test, Spring Boot `MockMvc`, Jest |

## Architecture Overview

- `Backend/`: Spring Boot layered architecture (`controller` -> `services` -> `repositories` -> `models`), stateless JWT filter (`security/JwtAuthenticationFilter`), and `SecurityConfig` deny-by-default HTTP boundary.
- `Frontend/`: React SPA (`src/components`, `src/context`, `src/config/api.js`, `src/utils`) using light theme by default (`ThemeContext.js`).

## Local Setup (5 Commands)

Prerequisites: Java 21, Maven 3.9+ (or `./mvnw`), Node.js 18+.

1. Clone the repository:
   `git clone https://github.com/Piyushtanwani/SDT-project.git && cd SDT-project`
2. Start the backend (uses zero-setup H2 PostgreSQL-mode database by default):
   `cd Backend && mvn spring-boot:run`
3. Install frontend dependencies (in a second terminal from repo root):
   `cd Frontend && npm install`
4. Configure frontend environment (or copy `.env.example`):
   `cp .env.example .env`
5. Start the frontend dev server:
   `npm start`

- Frontend: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

## Database Setup & Environment Variables

By default, `Backend/src/main/resources/application-dev.properties` runs an in-memory H2 database (`jdbc:h2:mem:sdt;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1`). To use PostgreSQL instead, set:

- `DB_URL` (e.g. `jdbc:postgresql://localhost:5432/elearning`)
- `DB_USERNAME`, `DB_PASSWORD`, `DDL_AUTO` (default `update`)
- `JWT_SECRET` (ephemeral key generated locally if unset)
- `APP_FRONTEND_URL` (default `http://localhost:3000`)
- `BOOTSTRAP_ADMIN_PASSWORD` (default `admin123` in `dev`)
- Optional integrations: `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `GOOGLE_CLIENT_ID`, `TELEGRAM_BOT_TOKEN`, `WHATSAPP_TOKEN`.
- Frontend (`Frontend/.env`): `REACT_APP_LOCAL_API`, `REACT_APP_LIVE_API`, `REACT_APP_API_BASE`, `REACT_APP_GOOGLE_CLIENT_ID`, `REACT_APP_AI_SERVICE_URL`.

## Test Execution

```powershell
# Backend (199 tests)
cd Backend
mvn test

# Frontend (78 tests) and production build
cd Frontend
$env:CI="true"; npm test -- --watchAll=false
npm run build
```

## Documentation

- [UBIQUITOUS_LANGUAGE.md](UBIQUITOUS_LANGUAGE.md) — domain vocabulary and flagged ambiguities
- [DESIGN.md](DESIGN.md) — five business rules, three design decisions, payment boundary, AI use
- [TESTING.md](TESTING.md) — rule-to-test mapping, execution results, and coverage limitations
- [DOCUMENTATION_AUDIT.md](DOCUMENTATION_AUDIT.md) — line-by-line citation verification audit
