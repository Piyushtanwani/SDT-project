# Ubiquitous Language

These are the only domain words used across [DESIGN.md](DESIGN.md), [TESTING.md](TESTING.md), and [README.md](README.md). Code identifiers are quoted only where they differ from the product term.

In every citation below, `.../` abbreviates `Backend/src/main/java/com/elearning/`.

## Terms

| Term | Definition | Aliases to avoid | Named in code at |
|---|---|---|---|
| Learner | A person who registers, browses Courses, sits exams, earns Certificates, and connects with peers. | user, student, customer | `.../models/User.java:26`; `.../services/RegistrationService.java:96` |
| Admin | A Learner whose Role is `ADMIN`; manages Courses, Modules, Exam Questions, Skills, Learner accounts, and Exam Attempt integrity reviews. | superuser, staff, moderator | `.../models/User.java:58`; `.../security/SecurityConfig.java:90-105` |
| Role | The authorization level of a `User` account: `USER` or `ADMIN`. | permission, group, type | `.../models/User.java:58`; `.../controller/UserController.java:50-53` |
| Course | A learning unit with a name, description, duration, thumbnail URL, Rating, and URL slug. | class, training, product, subject | `.../models/Course.java:12`; fields at `.../models/Course.java:18-23` |
| Module | An ordered section of one Course holding text content and image URLs. | lesson, chapter, unit, section | `.../models/Module.java:17`; content at `.../models/Module.java:27-35` |
| Module Number | The Learner-visible ordinal position of a Module inside its Course (distinct from `Module.id`). | module index, order, position | `.../models/Module.java:24`; `.../controller/ModuleController.java:56-61` |
| Exam Question | A four-option, single-answer question belonging to one Course (`optionA`–`optionD`, write-only `correctOption`). | quiz, item, problem, question bank entry | `.../models/ExamQuestion.java:8`; answer key at `.../models/ExamQuestion.java:32-34` |
| Exam Attempt | One server-owned sitting for a Learner and Course, tracking status (`IN_PROGRESS`, `SUBMITTED`, `EXPIRED`, `VOIDED`), deadline, served question IDs, option orders, answers, Score, and integrity verdict. | result, try, submission, sitting | `.../models/ExamAttempt.java:14`; statuses at `.../models/ExamAttempt.java:17-22` |
| Exam Draw Token | A short-lived signed JWT (`typ = exam-draw`) binding one Exam Attempt to its exact served Exam Question IDs and `jti`. | draw token, session token | `.../security/JwtService.java:28-31`; `.../security/JwtService.java:133-152` |
| Proctor Signal | A catalogued invigilation event (`ProctorSignal`) recorded with server-assigned severity, point weight, and timestamp (`ExamProctorEvent`), optionally accompanied by webcam frames (`ExamSnapshot`). | violation, cheat flag, log event | `.../services/ProctorSignal.java:9-100`; `.../models/ExamProctorEvent.java:15`; `.../models/ExamSnapshot.java:14` |
| Score | The percentage of correct answers over the Exam Questions served in an Exam Attempt, rounded to 0–100. | marks, grade, points, rating | `.../models/ExamAttempt.java:39`; `.../services/ExamDrawService.java:141-146`; `.../services/ExamSessionService.java:300` |
| Passing Threshold | The minimum Score of `80.0` required for an Exam Attempt to pass and qualify for a Certificate. | cutoff, minimum marks, pass mark | `.../services/CertificateService.java:22`; `.../services/ExamSessionService.java:304` |
| Certificate | Proof that a Learner earned at least the Passing Threshold on a certifiable Exam Attempt for a Course; one row per Learner per Course, with status `ISSUED` or `REVOKED`. | badge, diploma, award | `.../models/Certificate.java:6-13`; `.../services/CertificateService.java:92-166` |
| Credential ID | The public unique code on a Certificate (`BC` plus 8 uppercase hex characters from a UUID). | certificate number, serial, verification code | `.../models/Certificate.java:31-32`; `.../services/CertificateService.java:142-151` |
| Leaderboard | The public list of Certificates ordered by Score descending. | ranking, scoreboard, top achievers | `.../repositories/CertificateRepository.java:17-22`; `.../controller/CertificateController.java:44-48` |
| Payment | A purchase record for the fixed `50.0` INR certificate fee, storing amount, method, status (`PENDING`, `SUCCESS`, `FAILED_VERIFICATION`), and optional `certificateId` once spent. | order, transaction, invoice, receipt | `.../models/Payment.java:7-24`; fee at `.../services/PaymentService.java:24` |
| Order ID | The Razorpay order identifier created by `PaymentService.createPayment` and stored in the legacy field `Payment.transactionId`. | transaction ID, transaction reference | `.../services/PaymentService.java:107-118`; `.../models/Payment.java:16` |
| Payment ID | The Razorpay payment identifier returned after checkout and passed to `/payments/verify`; used in HMAC verification and not persisted on `Payment`. | payment reference, razorpay_payment_id | `.../controller/PaymentController.java:57-67`; `.../services/PaymentService.java:129-158` |
| Payment Signature | The Razorpay HMAC-SHA256 hex digest over `orderId|paymentId`, recomputed server-side before marking a Payment `SUCCESS`. | checksum, token, hash | `.../services/PaymentService.java:153-178` |
| Connection | A directed peer request between two Learners (`sender`, `receiver`) with status `PENDING`, `ACCEPTED`, or `REJECTED`. | friend, follow, contact | `.../models/Connection.java:9-23`; `.../controller/AuthController.java:570-620` |
| Message | A text message sent between two `ACCEPTED` Connections over REST or WebSocket/STOMP. | chat, DM, note | `.../models/Message.java:11-28`; `.../controller/MessageController.java:86-215` |
| Skill | A named capability with a unique name attached to Learners via `user_skills`. | tag, topic, technology | `.../models/Skill.java:13-23`; `.../controller/SkillController.java:16` |
| OTP | A 6-digit numeric one-time code emailed on registration, valid for 5 minutes, required to enable a Learner account before login. | password, PIN, verification code | `.../services/OtpService.java:11-27`; `.../services/RegistrationService.java:134-175` |
| AI Assistant | The self-hosted deterministic study assistant (`AssistantService`) answering catalog, exam-rule, credential, and CS queries without external AI dependencies. | chatbot, LLM, GPT | `.../services/AssistantService.java:34`; `.../controller/AssistantController.java:13` |

## Flagged Ambiguities

### 1. "Exam" means both the question bank and the sitting
- **Conflicting terms:** "Exam" vs **Exam Question** / **Exam Attempt**.
- **Actual meaning:** `ExamQuestion` (`.../models/ExamQuestion.java:8`) is a question-bank entry; `ExamAttempt` (`.../models/ExamAttempt.java:14`) is one timed, proctored sitting.
- **Which term wins:** Never use "exam" alone in specifications—always say **Exam Question** or **Exam Attempt**.
- **Code change required:** No (existing entity names are clear; route names `/api/exams` and `/api/questions` are preserved for API compatibility).

### 2. "Score" vs "Rating"
- **Conflicting terms:** "Score" vs **Rating**.
- **Actual meaning:** `ExamAttempt.score` (`.../models/ExamAttempt.java:39`) and `Certificate.score` (`.../models/Certificate.java:26`) are 0–100 exam percentages; `Course.rating` (`.../models/Course.java:22`) is a catalog quality rating.
- **Which term wins:** **Score** is exclusively the exam percentage; **Rating** is exclusively Course quality.
- **Code change required:** No.

### 3. "Transaction ID" stores an Order ID, not a Payment ID
- **Conflicting terms:** `Payment.transactionId` vs **Order ID** vs **Payment ID**.
- **Actual meaning:** `Payment.transactionId` (`.../models/Payment.java:16`) stores the Razorpay **Order ID** created before checkout (`.../services/PaymentService.java:114`). The Razorpay **Payment ID** (`razorpay_payment_id`) is only passed to `/payments/verify` (`.../controller/PaymentController.java:59`) to recompute the **Payment Signature**.
- **Which term wins:** Documentation uses **Order ID** for the stored identifier and **Payment ID** for the checkout payment identifier; `transactionId` is referenced only when naming the legacy database field.
- **Code change required:** No (renaming `transactionId` would require a DB column migration and break existing API JSON payloads).

### 4. "User" is the code entity; "Learner" and "Admin" are the domain roles
- **Conflicting terms:** `User` vs **Learner** / **Admin**.
- **Actual meaning:** `User` (`.../models/User.java:26`) represents both Learners (`role = "USER"`) and Admins (`role = "ADMIN"`).
- **Which term wins:** **Learner** for regular platform members; **Admin** for administrators; `User` only when naming the JPA entity/table.
- **Code change required:** No.

### 5. "Module Number" vs "Module ID"
- **Conflicting terms:** `Module.id` vs `Module.moduleNumber`.
- **Actual meaning:** `Module.id` (`.../models/Module.java:21`) is the primary key used by `GET /module/{moduleId}`, `PUT /module/update/{moduleId}`, and `DELETE /module/delete/{moduleId}`; `Module.moduleNumber` (`.../models/Module.java:24`) is the per-course sequence number used by `GET /module/course/{courseId}/module/{moduleNumber}` and frontend routes.
- **Which term wins:** **Module Number** for the Learner-visible order; **Module ID** for the database primary key.
- **Code change required:** No.

### 6. Legacy `ConnectionController.java` vs active connection endpoints in `AuthController.java`
- **Conflicting terms:** `ConnectionController` vs `AuthController` connection endpoints.
- **Actual meaning:** `.../controller/ConnectionController.java:1-161` is completely commented out; all active connection endpoints (`/api/auth/connect`, `/api/auth/pending/{userId}`, `/api/auth/connect/{id}`, `/api/auth/connections/{userId}`, `/api/auth/connection-status/{userId}`) live in `.../controller/AuthController.java:570-798`.
- **Which term wins:** `AuthController` owns the active **Connection** API.
- **Code change required:** Optional cleanup (leave or delete `ConnectionController.java` only with explicit user approval).
