# Design

All domain terms in this document follow [UBIQUITOUS_LANGUAGE.md](UBIQUITOUS_LANGUAGE.md). In every citation below, `.../` abbreviates `Backend/src/main/java/com/elearning/`.

## 1. Product Overview

Learn Without Limits is a full-stack e-learning platform built with a **Spring Boot 3.3.2 (Java 21)** REST + WebSocket/STOMP API and a **React 18** single-page application:

- **API & Security Layer:** Stateless JWT authentication (`JwtAuthenticationFilter` + `JwtService`), role-based authorization (`SecurityConfig`, `@PreAuthorize`), and per-key sliding-window throttling (`RequestThrottle`).
- **Domain Services:**
  - Onboarding & Accounts (`RegistrationService`, `OtpService`, `EmailService`, `CustomUserDetailsService`).
  - Catalog (`CourseService`, `ModuleService`).
  - Server-Owned Proctored Exams (`ExamPolicy`, `ExamDrawService`, `ExamSessionService`, `ExamProctorService`, `ExamIntegrityService`).
  - Credentials & Fee Ledger (`CertificateService`, `PaymentService`).
  - Community & Deterministic Assistant (`AuthController` connections, `MessageController` REST + STOMP chat, `AssistantService`, `MessagingService`).
- **Persistence:** Spring Data JPA over PostgreSQL in production and zero-setup H2 (PostgreSQL compatibility mode) in `dev` and tests.

## 2. Five Business Rules

1. **Rule 1 — A Learner cannot sign in before verifying their OTP.**
   - *Why:* Prevents unverified or spoofed email addresses from accessing Learner features and blocks OTP brute-force enumeration.
   - *Where enforced:* `RegistrationService.registerUser` (`.../services/RegistrationService.java:96-104`) creates disabled accounts (`enabled = false`) with a 6-digit OTP valid for 5 minutes (`.../services/OtpService.java:11-27`); `RegistrationService.verifyOtp` (`.../services/RegistrationService.java:134-175`) throttles failed attempts (5 attempts per 15 minutes), validates the OTP in constant time (`MessageDigest.isEqual`), checks expiry, and activates the account; `AuthController.login` (`.../controller/AuthController.java:503-510`) rejects disabled accounts with HTTP `403`.
   - *Violation outcome:* Login returns `403 Forbidden` before activation and `401 Unauthorized` on bad credentials; repeated invalid OTPs lock verification for 15 minutes.
   - *Tests:* `RegistrationServiceTest` (`Backend/src/test/java/com/elearning/RegistrationServiceTest.java:52-180`), `AccountStatusTest` (`Backend/src/test/java/com/elearning/AccountStatusTest.java:48-94`), and `AuthControllerLoginTest` (`Backend/src/test/java/com/elearning/AuthControllerLoginTest.java:81-151`).

2. **Rule 2 — Only an Admin can manage Courses, Modules, Exam Questions, Skills, and Learner accounts; Learners can only access or modify their own private resources.**
   - *Why:* Protects catalog integrity, question-bank confidentiality, and Learner privacy against direct API calls bypassing frontend route guards.
   - *Where enforced:* `SecurityConfig.securityFilterChain` (`.../security/SecurityConfig.java:48-124`) enforces `hasRole("ADMIN")` on `/course/add`, `/course/deletecourse/**`, `/module/add/**`, `/module/update/**`, `/module/delete/**`, `/api/questions/**`, `/api/admin/**`, `/api/auth/getallusers`, `/api/auth/deleteuser/**`, `/api/auth/updateuser/**`, and `POST/PUT/DELETE /api/skills/**`, and requires authentication for all non-public routes; `@PreAuthorize("hasRole('ADMIN')")` reinforces `ExamQuestionController` (`.../controller/ExamQuestionController.java:17`) and `UserController` (`.../controller/UserController.java:21`); ownership checks guard `CertificateController` (`.../controller/CertificateController.java:50-101`), `ExamAttemptController` (`.../controller/ExamAttemptController.java:36-47`), `PaymentController` (`.../controller/PaymentController.java:36-94`), and `AuthController.updateUser` (`.../controller/AuthController.java:127-138`).
   - *Violation outcome:* Unauthenticated requests return `401 Unauthorized`; unauthorized Learner requests return `403 Forbidden`.
   - *Tests:* `SecurityAuthorizationTest` (`Backend/src/test/java/com/elearning/SecurityAuthorizationTest.java:66-143`), `CertificateControllerTest` (`Backend/src/test/java/com/elearning/CertificateControllerTest.java:61-135`), and `PaymentControllerTest` (`Backend/src/test/java/com/elearning/PaymentControllerTest.java:45-109`).

3. **Rule 3 — Exam Attempts are server-owned; Score is computed server-side over the served Exam Question set (up to 25 questions per sitting).**
   - *Why:* Prevents clients from forging Scores, extending deadlines, cherry-picking questions, or inflating percentages by submitting partial answer maps.
   - *Where enforced:* `ExamSessionService.start` (`.../services/ExamSessionService.java:100-151`) draws up to `ExamPolicy.QUESTIONS_PER_EXAM` (25) questions via `ExamDrawService.draw` (`.../services/ExamDrawService.java:63-79`), re-letters options per sitting, sets the server deadline, and mints a bound Exam Draw Token (`.../security/JwtService.java:133-152`); `ExamSessionService.submit` (`.../services/ExamSessionService.java:246-285`) verifies ownership and draw-token binding, enforces deadline/grace, and delegates grading to `ExamDrawService.grade` (`.../services/ExamDrawService.java:111-147`) which divides `correct` by `byId.size()` (the served set).
   - *Violation outcome:* Token replay or wrong-attempt tokens are logged as `TOKEN_REPLAY` and rejected with `409 Conflict` (`ExamRuleException.Kind.STALE`); late submissions are graded only from autosaved answers and marked `EXPIRED`.
   - *Tests:* `ExamDrawServiceTest` (`Backend/src/test/java/com/elearning/ExamDrawServiceTest.java:166-260`) and `ExamSessionServiceTest` (`Backend/src/test/java/com/elearning/ExamSessionServiceTest.java:181-585`).

4. **Rule 4 — A Certificate requires a clean/certifiable Exam Attempt with Score >= 80, is issued at most once per Learner per Course, and is revoked if its underlying Exam Attempt is flagged or voided.**
   - *Why:* Ensures credentials reflect genuine passing performance and prevents flagged/voided sittings or duplicate issuance from undermining public verification.
   - *Where enforced:* `CertificateService.issueCertificate` (`.../services/CertificateService.java:92-166`) enforces idempotency (`findByUserIdAndCourseId`), filters attempts through `isCertifiable` (`.../services/CertificateService.java:235-243`), requires `bestScore >= PASSING_SCORE` (`80.0`), and generates a unique `BC...` Credential ID; `Certificate` enforces a database unique constraint `uq_certificate_learner_course` on `(user_id, course_id)` (`.../models/Certificate.java:6-7`); `CertificateService.syncCredentialsFor` (`.../services/CertificateService.java:177-216`) revokes or restores Certificates when an Admin reviews or voids the linked Exam Attempt.
   - *Violation outcome:* Issuance fails with `400 Bad Request` if no certifiable passing attempt exists; public verification (`/api/certificates/credential/{credentialId}`) exposes `status = REVOKED`, `withdrawnAt`, and `withdrawalReason` (`.../controller/CertificateController.java:65-85`).
   - *Tests:* `CertificateServiceTest` (`Backend/src/test/java/com/elearning/CertificateServiceTest.java:62-279`) and `ExamIntegrityServiceTest` (`Backend/src/test/java/com/elearning/ExamIntegrityServiceTest.java`).

5. **Rule 5 — A Payment becomes `SUCCESS` only after server-side Razorpay HMAC-SHA256 signature verification, and each verified fee can buy at most one Certificate.**
   - *Why:* Prevents forged client callbacks from marking unpaid orders as `SUCCESS` and prevents a single `50.0` INR payment from unlocking multiple Certificates.
   - *Where enforced:* `PaymentService.verifyAndConfirmPayment` (`.../services/PaymentService.java:129-151`) recomputes `HmacSHA256(orderId + "|" + paymentId)` in `verifySignature` (`.../services/PaymentService.java:153-178`) before writing `SUCCESS`; `PaymentService.updatePaymentStatus` (`.../services/PaymentService.java:181-197`) rejects unverified `SUCCESS` updates and refuses to downgrade verified payments; `PaymentService.hasUnspentCertificateFee` and `spendCertificateFee` (`.../services/PaymentService.java:65-89`) bind `Payment.certificateId` when `CertificateService.issueCertificate` (`.../services/CertificateService.java:129-164`) issues a Certificate.
   - *Violation outcome:* Invalid signatures mark `FAILED_VERIFICATION` and return `400 Bad Request`; missing fees cause `CertificateController.issueCertificate` to return `402 Payment Required` (`.../controller/CertificateController.java:108-111`).
   - *Tests:* `PaymentServiceTest` (`Backend/src/test/java/com/elearning/PaymentServiceTest.java:50-163`) and `PaymentControllerTest` (`Backend/src/test/java/com/elearning/PaymentControllerTest.java:45-109`).

## 3. Three Design Decisions

### 1. Deny-by-default HTTP Security Boundary
- **Applicable principle:** Architectural boundary & least privilege.
- **Original implementation:** Early iterations permitted all routes under `/api/**`, `/payments/**`, `/course/**`, and `/module/**` through `permitAll()`, relying on frontend React route hiding (`ProtectedAdmin`).
- **Why problematic:** Any caller using `curl` or a browser console could invoke Admin endpoints, mutate Payment statuses, or read/submit another Learner's Exam Attempts.
- **What changed:** `SecurityConfig.securityFilterChain` (`.../security/SecurityConfig.java:48-124`) enumerates a minimal public allowlist (`53-89`), locks Admin routes (`90-105`) to `ROLE_ADMIN`, and requires authentication via `.anyRequest().authenticated()` (`107`) backed by `JwtAuthenticationFilter`.
- **File:line:** `.../security/SecurityConfig.java:48-108` (`securityFilterChain`).
- **Why better:** Authorization is centralized, auditable, and enforced on every HTTP request regardless of client UI state.

### 2. Server-Owned Exam Session & Per-Sitting Option Re-lettering
- **Applicable principle:** Single Responsibility Principle (separating draw/grading math in `ExamDrawService` from sitting lifecycle/clock in `ExamSessionService` and HTTP auth in `ExamController`).
- **Original implementation:** `evaluateExam(Map answers)` divided correct answers by `answers.size()` and trusted client-submitted question lists/timers.
- **Why problematic:** Answering 1 question correctly out of 25 yielded 100%, and clients could manipulate timers or replay leaked answer keys (`"Q7 = B"`).
- **What changed:** `ExamDrawService.draw` (`.../services/ExamDrawService.java:63-79`) samples up to 25 questions and permutes `optionA`–`optionD` per sitting; `ExamSessionService` (`.../services/ExamSessionService.java:100-312`) owns deadlines, autosave, and draw-token binding, and grades against the full served set via `ExamDrawService.grade` (`.../services/ExamDrawService.java:111-147`).
- **File:line:** `.../services/ExamDrawService.java:63-147`; `.../services/ExamSessionService.java:246-312`.
- **Why better:** Pure grading logic is unit-testable without Spring/HTTP, leaked letter keys do not transfer across sittings, and partial submissions cannot inflate Scores.

### 3. Dependency Inversion for Password Hashing (`PasswordEncoder`)
- **Applicable principle:** Dependency Inversion Principle.
- **Original implementation:** Registration and profile update paths stored plaintext passwords directly on `User`.
- **Why problematic:** Any database read or leak exposed raw user credentials.
- **What changed:** `RegistrationService` (`.../services/RegistrationService.java:30-41`, `102-104`) and `AuthController` (`.../controller/AuthController.java:109`, `495`) depend on Spring Security's `PasswordEncoder` abstraction (`.../security/SecurityConfig.java:42-45`), with `DataInitializer` (`.../config/DataInitializer.java:113-116`) migrating legacy plaintext admin passwords.
- **File:line:** `.../security/SecurityConfig.java:42-45`; `.../services/RegistrationService.java:102-104`.
- **Why better:** Services depend on an interface rather than a concrete hashing class, ensuring uniform BCrypt salting across registration, login, and admin seeding.

## 4. One Architectural Boundary: Payment Verification

- **Where core business logic stops:** `PaymentService.verifyAndConfirmPayment` and `PaymentService.verifySignature` (`.../services/PaymentService.java:129-178`).
- **Where external systems begin:** Razorpay Checkout in the browser and `RazorpayClient` order creation (`.../services/PaymentService.java:97-107`).
- **Dependencies isolated:**
  1. **Razorpay SDK/API:** Used only to create orders (`createPayment`); the core never trusts client-reported order completion without recomputing `HmacSHA256(orderId + "|" + paymentId)` using the server-held `app.razorpay.key-secret`.
  2. **Browser client:** `PaymentController.initiatePayment` (`.../controller/PaymentController.java:30-51`) enforces the server-side `CERTIFICATE_FEE_INR` (`50.0`) and returns `publicKeyId()` so the browser cannot pay a mismatched merchant account; `PaymentController.verifyPayment` (`57-74`) verifies ownership before delegating signature validation.
- **If Razorpay is unavailable or unconfigured:** `PaymentService.isConfigured()` returns `false`, `createPayment` throws `IllegalStateException` (mapped to `503 Service Unavailable` in `PaymentController`), and `CertificateService.issueCertificate` (`.../services/CertificateService.java:129-138`) skips the fee gate so Learners are not blocked when no payment gateway is configured on the server.

## 5. AI Use

- **Qoder (AI coding assistant):** Used during earlier repository development for code review, checking the initial five business rules against source files, and drafting the initial documentation set.
  - **Rejected suggestion (Qoder):** Suggested placing the Passing Threshold check in `CertificateController` alongside the owner/Admin authorization check. **Rejected** because the 80% Passing Threshold is a domain invariant that must hold for all callers (including internal/service callers), so it remains in `CertificateService.issueCertificate` (`.../services/CertificateService.java:116-123`) while `CertificateController` handles HTTP authorization only.
- **Antigravity (Gemini 4 Hydrogen):** Used for the comprehensive repository audit, repairing `CourseService.getCourseName` (replacing deprecated `getById`), fixing `Backend/src/test/resources/application.properties` so `@SpringBootTest` integration tests run against H2, expanding tests (`AuthControllerLoginTest`, `SecurityAuthorizationTest`, and fee-ledger tests in `PaymentServiceTest`), and synchronizing `UBIQUITOUS_LANGUAGE.md`, `DESIGN.md`, `TESTING.md`, `README.md`, and `DOCUMENTATION_AUDIT.md` against current source code. All changes and citations were verified directly against source files and executed test suites.
