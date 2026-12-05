# Documentation Audit

Line-by-line verification of code citations across [UBIQUITOUS_LANGUAGE.md](UBIQUITOUS_LANGUAGE.md), [DESIGN.md](DESIGN.md), and [TESTING.md](TESTING.md) against the actual source files.

| Document | Reference | Status | Correction |
|---|---|---|---|
| `UBIQUITOUS_LANGUAGE.md` | `models/User.java:26,58` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/Course.java:12,18-23` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/Module.java:17,24,27-35` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/ExamQuestion.java:8,32-34` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/ExamAttempt.java:14,17-22,39` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `security/JwtService.java:28-31,133-152` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `services/ProctorSignal.java:9-100` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/ExamProctorEvent.java:15` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/ExamSnapshot.java:14` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `services/ExamDrawService.java:141-146` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `services/ExamSessionService.java:300,304` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/Certificate.java:6-13,26,31-32` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `services/CertificateService.java:22,92-166,142-151` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `repositories/CertificateRepository.java:17-22` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/Payment.java:7-24,16` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `services/PaymentService.java:24,107-118,129-178` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `controller/PaymentController.java:57-67` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/Connection.java:9-23` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `controller/AuthController.java:570-798` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/Message.java:11-28` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `controller/MessageController.java:86-215` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `models/Skill.java:13-23` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `services/OtpService.java:11-27` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `services/AssistantService.java:34` | VERIFIED | — |
| `UBIQUITOUS_LANGUAGE.md` | `controller/ConnectionController.java:1-161` | VERIFIED | — |
| `DESIGN.md` | `services/RegistrationService.java:30-41,96-104,134-175` | VERIFIED | — |
| `DESIGN.md` | `controller/AuthController.java:109,127-138,495,503-510` | VERIFIED | — |
| `DESIGN.md` | `security/SecurityConfig.java:42-45,48-124` | VERIFIED | — |
| `DESIGN.md` | `controller/ExamQuestionController.java:17` | VERIFIED | — |
| `DESIGN.md` | `controller/UserController.java:21` | VERIFIED | — |
| `DESIGN.md` | `controller/CertificateController.java:50-111` | VERIFIED | — |
| `DESIGN.md` | `controller/ExamAttemptController.java:36-47` | VERIFIED | — |
| `DESIGN.md` | `controller/PaymentController.java:30-94` | VERIFIED | — |
| `DESIGN.md` | `services/ExamSessionService.java:100-151,246-312` | VERIFIED | — |
| `DESIGN.md` | `services/ExamDrawService.java:63-79,111-147` | VERIFIED | — |
| `DESIGN.md` | `services/CertificateService.java:92-166,177-216,235-243` | VERIFIED | — |
| `DESIGN.md` | `services/PaymentService.java:65-89,97-107,129-197` | VERIFIED | — |
| `DESIGN.md` | `config/DataInitializer.java:113-116` | VERIFIED | — |
| `DESIGN.md` | `test/.../AuthControllerLoginTest.java:81-151` | CORRECTED | Updated from `:69-145` to `:81-151` after inspecting test method start lines. |
| `DESIGN.md` | `test/.../SecurityAuthorizationTest.java:66-143` | CORRECTED | Updated from `:59-115` to `:63-129` after inspecting test method start lines. |
| `TESTING.md` | `test/.../RegistrationServiceTest.java:52-180` | VERIFIED | — |
| `TESTING.md` | `test/.../AccountStatusTest.java:48-94` | VERIFIED | — |
| `TESTING.md` | `test/.../AuthControllerLoginTest.java:81-151` | CORRECTED | Updated from `:69-145` to `:81-151`. |
| `TESTING.md` | `test/.../SecurityAuthorizationTest.java:66-143` | CORRECTED | Updated from `:59-115` to `:63-129`. |
| `TESTING.md` | `test/.../CertificateControllerTest.java:79-232` | VERIFIED | — |
| `TESTING.md` | `test/.../PaymentControllerTest.java:45-109` | VERIFIED | — |
| `TESTING.md` | `test/.../ExamDrawServiceTest.java:166-260` | VERIFIED | — |
| `TESTING.md` | `test/.../ExamSessionServiceTest.java:181-585` | VERIFIED | — |
| `TESTING.md` | `test/.../CertificateServiceTest.java:62-279` | VERIFIED | — |
| `TESTING.md` | `test/.../PaymentServiceTest.java:50-155` | VERIFIED | — |
| `TESTING.md` | `test/.../WebhookControllerTest.java:57-121` | VERIFIED | — |
| `TESTING.md` | `test/.../PasswordSecurityTest.java:27-37` | VERIFIED | — |
| `TESTING.md` | `Frontend/src/App.test.js:23-27` | VERIFIED | — |
