# Final Documentation — Readora (Damanhur University Library Management System)

**Course:** Software Engineering — Final Project  
**Team (3 members):** Braa Mohamed, Hassan Mohamed, Moamen Mohamed

---

## 1. Project summary
**Readora** is a desktop Library Management System for **Damanhur University** built with **Java (Swing GUI + optional Console fallback)** and **Microsoft SQL Server (via JDBC)**.  
It enforces strict **Role-Based Access Control (RBAC)** for **two staff roles only (`Admin` and `Librarian`)**, features the **Damanhur University logo** and a **Navy & Gold Light/Dark Mode theme**, and provides a dedicated **Admin Console** (overview KPIs, live Java2D charts, staff provisioning, inventory, borrowing audit, CSV reports, system settings) plus a **Librarian Workspace** (catalog management, member directory, searchable issue/return desk, fines, and reports).

> For detailed RBAC, security, database migration, and running instructions, see [`docs/ADMIN_AND_RBAC_GUIDE.md`](ADMIN_AND_RBAC_GUIDE.md).

## 2. SDLC phases followed

| Phase | Deliverable | Where |
|---|---|---|
| Requirements | SRS with functional / non-functional requirements, use cases, business rules | `docs/SRS.md` |
| Design | Layered architecture, UML (use case, class, sequence, activity, state), ERD | `docs/UML.md`, `docs/ERD.md`, `docs/Done/*.png` |
| Implementation | Java Swing GUI, Admin Console, RBAC services, repositories, SQL migrations | `src/`, `database/schema.sql`, `database/migration_admin_rbac.sql` |
| Testing | 25 functional/security test cases + RBAC & GUI verification | Section 5 |
| Deployment & maintenance | Run scripts, `Config.java`, `SeedAdmin`, extension guide | `README.md`, `docs/ADMIN_AND_RBAC_GUIDE.md` |

## 3. Architecture

```
Swing GUI (AdminShell / AppShell) or ConsoleUI  ->  Services (RBAC & Rules)  ->  Repositories (SQL)  ->  Database (JDBC)  ->  SQL Server
```

| Layer | Files | Responsibility |
|---|---|---|
| Presentation | `ui/gui/*`, `ui/gui/admin/*`, `ui/gui/views/*`, `ui/ConsoleUI.java`, `ui/Utils.java` | Unified Login, Admin Console, Librarian Workspace, SearchPicker, charts, `Theme` (Light/Dark Mode + Navy/Gold palette), `AppLogo` (Damanhur University logo & window icons). No business rules, no SQL. |
| Business & Security | `services/AuthService.java`, `services/LibraryService.java`, `services/PasswordHasher.java`, `services/BusinessError.java`, `services/ValidationConstants.java`, `services/ValidationUtils.java`, `services/StaffAccountRequest.java` | Validation, loan rules, transactions, PBKDF2 hashing, session tokens, RBAC guards, DRY helpers, Parameter Object. |
| Patterns (OCP / Observer) | `services/fines/*`, `services/events/*` | `FinePolicy` strategies (`StandardFinePolicy`, `GracePeriodFinePolicy`, `DiscountedFinePolicy`) and `LibraryObserver` events (`LibraryEvent`, `ConsoleNotificationObserver`). |
| Abstractions (DIP) | `repositories/I*Repository.java`, `db/TransactionManager.java` | Decouples services from concrete JDBC/SQL Server classes so unit tests run with in-memory fakes. |
| Data access | `repositories/UserRepository.java`, `BookRepository.java`, `MemberRepository.java`, `LoanRepository.java`, `SettingsRepository.java` | All SQL statements, analytics queries, mapping rows to models. |
| Infrastructure | `db/Database.java`, `db/DatabaseTransactionManager.java` | JDBC connection, parameterized queries (`?`), typed binary params, transactions. |
| Models | `models/*.java` | `User`, `Book`, `Category`, `Member`, `Loan`, `Stats`, `SystemSettings`, analytics models. |
| Config, Tools & QA | `config/Config.java`, `tools/SeedAdmin.java`, `tests/InMemoryFakes.java`, `tests/TestRunner.java`, `checkstyle.xml`, `.pre-commit-config.yaml` | SQL Server URL/login, runtime rules, Admin CLI seeding, automated unit tests (`test.bat`), linting & pre-commit checks. |

### Design principles & patterns
- **Separation of concerns / layered architecture (SRP)** — each layer and class has a clear, single responsibility.
- **Dependency Inversion & Injection (DIP)** — services depend on repository interfaces (`I*Repository`) and `TransactionManager`, injected via constructors.
- **Open/Closed & Strategy Pattern (OCP)** — `FinePolicy` allows adding new fine rules without modifying `LibraryService`.
- **Observer Pattern** — `LibraryService` notifies subscribed `LibraryObserver` listeners on book/member/loan events.
- **Clean Code Refactoring (Lab 6)** — `ValidationConstants` removes magic numbers, `ValidationUtils` removes duplicate validation logic, `StaffAccountRequest` replaces long parameter lists.
- **Fail-fast validation & RBAC** — `BusinessError` exceptions carry user-readable messages; `requireAuthenticated()` and `requireAdmin()` enforce permissions in the service layer.

### Security
- Parameterized SQL everywhere via `PreparedStatement` (no string concatenation of user input).
- Passwords hashed with **PBKDF2-HMAC-SHA256** (65,536 iterations + 16-byte `SecureRandom` salt) with legacy SHA2-256 compatibility for pre-seeded rows.
- Cryptographic session token (`SecureRandom`) generated per login and cleared on logout.
- Public self-registration disabled; only `Admin` can create/manage `Librarian` and additional `Admin` accounts.

## 4. Coding conventions
- Files: `PascalCase.java`, one public class per file, organized by package (`config`, `db`, `models`, `repositories`, `services`, `tools`, `ui`, `ui.gui`, `ui.gui.views`, `ui.gui.admin`).
- Classes `PascalCase`, methods and fields `camelCase`, constants `UPPER_SNAKE_CASE`.
- 4-space indentation, UTF-8 source encoding.
- Comments explain *why*, not *what*.

## 5. Test plan & execution results (`US20`)

### 5.1 Automated unit tests (`test.bat`)
Executed in-memory using `tests/InMemoryFakes.java` and `tests/TestRunner.java` (no live SQL Server required), following **Arrange → Act → Assert**:
- **13 passed, 0 failed** covering `FinePolicy` strategies (normal, boundary, invalid), `LibraryService` (issue, unavailable book, transaction rollback, fine strategy return, invalid settings), `AuthService` (`StaffAccountRequest`, self/last-admin protection, RBAC guard), and `PasswordHasher` (PBKDF2 hash/verify).

### 5.2 SQL Server integration test cases
All 25 test cases below were executed against SQL Server (`LibraryDB`) using `VerifyAll25TestCases` on **2026-12-07**, plus the 13-scenario Admin & RBAC integration test suite:

| # | Scenario | Steps | Expected result | Result |
|---|---|---|---|---|
| T01 | Login success | `admin` / `admin123` on Admin Login | Admin authenticated with Admin role & routed to Admin Console | **PASS** |
| T02 | Login failure | Wrong password x3 | Rejected each attempt; GUI closes after 3 failed attempts | **PASS** |
| T03 | Librarian restrictions | Login as `librarian` | No Admin Console access; `deleteBook` & `listUsers` rejected | **PASS** |
| T04 | Add book | Valid book data | Book created with `Available = Total` copies | **PASS** |
| T05 | Duplicate ISBN | Add book with existing ISBN | Rejected: `"A book with this ISBN already exists."` | **PASS** |
| T06 | Invalid year/copies | `year = 5`, `copies = 0` | Rejected with validation error | **PASS** |
| T07 | Search | Keyword `"clean"` | Matching books only | **PASS** |
| T08 | Register member | Name only | Member created as active with automatic join date | **PASS** |
| T09 | Invalid phone / email | Phone `"abc"`, email without `@` | Rejected with validation error | **PASS** |
| T10 | Issue book | Active member, available book | Loan created, `available - 1`, due = `+14` days | **PASS** |
| T11 | No copies | Issue when `available = 0` | Rejected: `"No available copies of this book right now."` | **PASS** |
| T12 | Loan limit | Issue 4th book to same member | Rejected: `"Member reached the maximum of 3 active loans."` | **PASS** |
| T13 | Duplicate loan | Issue same book twice to same member | Rejected: `"Member already has a copy of this book."` | **PASS** |
| T14 | Inactive member | Deactivate member then issue | Rejected: `"Member account is inactive."` | **PASS** |
| T15 | Return on time | Return an active non-overdue loan | Fine `0.00`, `available + 1` | **PASS** |
| T16 | Return late | `DueDate` shifted `-3` days then return | Fine = `3 x 5.00 = 15.00` | **PASS** |
| T17 | Return twice | Return same loan again | Rejected: `"This loan was already returned."` | **PASS** |
| T18 | Overdue block | Member with overdue book tries a new loan | Rejected: `"Member has overdue books and must return them first."` | **PASS** |
| T19 | Overdue report | After T16 setup, before return | Loan listed with `daysLate = 3` | **PASS** |
| T20 | Delete book with history | Admin deletes borrowed book | Rejected: `"Cannot delete: this book has loan history."` | **PASS** |
| T21 | Deactivate with loans | Deactivate member holding a book | Rejected: `"still has unreturned books."` | **PASS** |
| T22 | Reduce copies below loaned | Edit `total < onLoan` | Rejected with on-loan count error | **PASS** |
| T23 | Atomicity | Simulated failure mid-transaction | `Database.rollback()` leaves zero half-saved records | **PASS** |
| T24 | Connection failure | Invalid host/login in `Database.connect` | Clear SQL Server connection error thrown | **PASS** |
| T25 | SQL injection attempt | Search `"' OR 1=1 --"` | Treated as plain text by `PreparedStatement`, 0 extra rows | **PASS** |

## 6. Team contribution

| Feature / Module | Owner | SQL | Repository | Service | UI | Tests |
|---|---|---|---|---|---|---|
| Database, Config, Auth & Security (`Users`, `SystemSettings`, `PBKDF2`, `SeedAdmin`) | Member 1 (Braa Mohamed) | x | x | x | x | x |
| Core Catalog, Members, Loans & Librarian Workspace (`Books`, `Members`, `Loans`, `SearchPicker`) | Member 2 (Hassan Mohamed) | x | x | x | x | x |
| Admin Console, Analytics Charts, Borrowing Monitor, CSV Reports & Documentation | Member 3 (Moamen Mohamed) | x | x | x | x | x |

## 7. Future work / scalability
- Unicode (Arabic) support: `NVARCHAR` columns and `sendStringParametersAsUnicode=true` in `Config.java`.
- Book reservations queue and automated email/SMS overdue reminders.
- Physical barcode scanner integration for instant ISBN/Member ID lookup.

## 8. How to run
See [`README.md`](../README.md) and [`docs/ADMIN_AND_RBAC_GUIDE.md`](ADMIN_AND_RBAC_GUIDE.md) for SQL Server setup, `compile.bat`, and `run.bat`.
