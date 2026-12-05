# Testing

All domain terms follow [UBIQUITOUS_LANGUAGE.md](UBIQUITOUS_LANGUAGE.md), and the five rules are defined in [DESIGN.md](DESIGN.md).

| Rule | Test file:line | If untested — what stops you |
|---|---|---|
| 1. A Learner cannot sign in before verifying their OTP. | `Backend/src/test/java/com/elearning/RegistrationServiceTest.java:52-180`; `Backend/src/test/java/com/elearning/AccountStatusTest.java:48-94`; `Backend/src/test/java/com/elearning/AuthControllerLoginTest.java:81-151` | Covered for registration/OTP verification, expired/reused/locked OTPs, disabled-account JWT rejection, and login gate (`403` before activation, `401` on bad password, `200` with JWT after activation). Full SMTP delivery is mocked (`JavaMailSender` mock with `app.mail.log-fallback=true`). |
| 2. Only an Admin can manage Courses, Modules, Exam Questions, Skills, and Learner accounts; Learners can only access or modify their own private resources. | `Backend/src/test/java/com/elearning/SecurityAuthorizationTest.java:66-143`; `Backend/src/test/java/com/elearning/CertificateControllerTest.java:79-198`; `Backend/src/test/java/com/elearning/PaymentControllerTest.java:45-109`; `Backend/src/test/java/com/elearning/MessageControllerTest.java`; `Backend/src/test/java/com/elearning/SkillControllerTest.java` | Covered end-to-end through Spring Security `MockMvc` (`SecurityAuthorizationTest`) for anonymous (`401`), Learner-to-Admin (`403`), Admin (`200`), cross-Learner private reads (`403`), and public endpoints. |
| 3. Exam Attempts are server-owned; Score is computed server-side over the served Exam Question set (up to 25 questions per sitting). | `Backend/src/test/java/com/elearning/ExamDrawServiceTest.java:166-260`; `Backend/src/test/java/com/elearning/ExamSessionServiceTest.java:181-585`; `Backend/src/test/java/com/elearning/ExamProctorServiceTest.java`; `Backend/src/test/java/com/elearning/ExamIntegrityServiceTest.java` | Covered for draw sizing, per-sitting option re-lettering, denominator integrity, unanswered/`E`/nonsense answers, token replay, too-fast submit flagging, late/expired submission grading, and proctor scoring. |
| 4. A Certificate requires a clean/certifiable Exam Attempt with Score >= 80, is issued at most once per Learner per Course, and is revoked if its underlying Exam Attempt is flagged or voided. | `Backend/src/test/java/com/elearning/CertificateServiceTest.java:62-279`; `Backend/src/test/java/com/elearning/CertificateControllerTest.java:200-232`; `Backend/src/test/java/com/elearning/ExamIntegrityServiceTest.java` | Threshold, best clean attempt selection, flagged/voided/in-progress exclusion, idempotency, revocation/restoration, and public verification are covered. DB-level concurrent insert race on `uq_certificate_learner_course` is enforced by schema constraint rather than a concurrent thread test. |
| 5. A Payment becomes `SUCCESS` only after server-side Razorpay HMAC-SHA256 signature verification, and each verified fee can buy at most one Certificate. | `Backend/src/test/java/com/elearning/PaymentServiceTest.java:50-155`; `Backend/src/test/java/com/elearning/PaymentControllerTest.java:45-109`; `Backend/src/test/java/com/elearning/WebhookControllerTest.java:57-121` | Valid/forged/missing signatures, unconfigured server rejection, `updatePaymentStatus` guards, and single-spend fee ledger (`hasUnspentCertificateFee` / `spendCertificateFee`) are covered. Live Razorpay order creation (`RazorpayClient`) is not called in unit tests. |

## Summary

1. **Rules tested:** 5 of 5 rules have direct automated tests.
2. **Rules partially tested:** 0 (though external integrations—live Razorpay API, live SMTP server, live Google OAuth, and live Cloudinary—are verified with mocks/test doubles rather than live external accounts).
3. **Rules untested:** 0.
4. **One weak test:** `Backend/src/test/java/com/elearning/PasswordSecurityTest.java:27-37` (`testBCrypt_SaltUnique`) only verifies Spring Security's `BCryptPasswordEncoder` generates distinct salted hashes for the same input; by itself it does not prove `RegistrationService` hashes passwords (though `RegistrationServiceTest` and `AuthControllerLoginTest` cover `RegistrationService` and `AuthController`). Similarly, `Frontend/src/App.test.js:23-27` (`SEC-01: API_BASE_URL is defined`) only checks that `API_BASE_URL` is a non-empty string.

## Test Execution Commands

### Backend
```powershell
cd Backend
mvn test
```
*(In restricted sandboxes where Java 21 blocks dynamic ByteBuddy agent attach, pass `-DargLine="-javaagent:<path-to-byte-buddy-agent-1.14.18.jar>"`.)*

### Frontend
```powershell
cd Frontend
$env:CI="true"; npm test -- --watchAll=false
npm run build
```

## Actual Execution Results (2026-12-05)

- **Backend (`mvn test`):** **199 tests executed, 199 passed, 0 failed, 0 skipped** across 24 test classes (`AccountStatusTest`, `AssistantServiceTest`, `AuthControllerLoginTest`, `CertificateControllerTest`, `CertificateServiceTest`, `CourseServiceTest`, `ExamDrawServiceTest`, `ExamIntegrityServiceTest`, `ExamProctorServiceTest`, `ExamSessionServiceTest`, `GoogleAuthConfigTest`, `JwtServiceTest`, `MessageControllerTest`, `MessagingServiceTest`, `ModuleControllerTest`, `PasswordSecurityTest`, `PaymentControllerTest`, `PaymentServiceTest`, `RegistrationServiceTest`, `RequestThrottleTest`, `SecurityAuthorizationTest`, `SkillControllerTest`, `WebhookControllerTest`, and `SeedContentQualityTest`).
- **Frontend (`npm test -- --watchAll=false`):** **78 tests executed, 78 passed, 0 failed, 0 skipped** across 6 test suites (`App.test.js`, `fullscreenGuard.test.js`, `proctorDom.test.js`, `proctoringEvents.test.js`, `reportDocument.test.js`, `reportFormat.test.js`).

## Coverage Limitations

- External third-party services (Razorpay HTTP API, Gmail SMTP, Cloudinary, Google OAuth token endpoint, Telegram/WhatsApp APIs, external AI service) were not called live; tests use mocks/local doubles.
- React UI components beyond `config/api.js` and `utils/*` (such as `TakeExam.js`, `AdminExamIntegrity.js`, `ShowCertificates.js`) do not have Jest/React Testing Library component tests.
