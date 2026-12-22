# Software Requirements Specification (SRS)
## Readora — Damanhur University Library Management System
Version 2.0 (Java Swing + Console Edition)

---

## 1. Introduction

### 1.1 Purpose
This document specifies the requirements of **Readora**, a desktop Library Management System for **Damanhur University** that automates book cataloguing, member management, circulation (borrowing/returning), fine calculation, staff governance, and analytics.

### 1.2 Scope
The system lets library staff:
- manage the book catalogue and categories,
- register and manage library members,
- issue and return books with automatic due dates and pluggable fine calculation policies,
- view live analytics dashboards, overdue reports, and export CSV reports,
- manage staff accounts (`Admin` and `Librarian` only) with strict RBAC enforcement,
- configure system settings (library info, loan duration, max active loans, fine per day),
- switch between **Light Mode** and **Dark Mode** across the entire desktop GUI.

Out of scope (future work): online catalogue for students, book reservations queue, e-mail/SMS notifications, barcode scanners, full Arabic (Unicode) data storage.

### 1.3 Definitions
| Term | Meaning |
|---|---|
| Member | A student / staff person allowed to borrow books |
| Loan | One member borrowing one copy of one book |
| Fine | Money charged for each day a book is returned after its due date |
| Admin | Staff user with full governance, settings, analytics, and account-management permissions |
| Librarian | Staff user who runs daily catalog, member, and circulation operations |

### 1.4 Technology Stack
- **Language:** Java (compiled with JDK 25; source compatible with Java 11+)
- **Desktop UI:** Java Swing (`LibraryGuiApp`, `AdminShell`, `AppShell`, custom `Theme` & `AppLogo`) + optional Console fallback (`--console`)
- **Database:** Microsoft SQL Server (`LibraryDB`) via Microsoft JDBC Driver (`mssql-jdbc-13.6.3.jre11.jar`)
- **Security:** PBKDF2-HMAC-SHA256 password hashing (per-user 16-byte salt) + legacy SHA2-256 compatibility + `SecureRandom` session tokens
- **Quality & Testing:** `checkstyle.xml`, `.pre-commit-config.yaml`, automated unit test suite (`tests/TestRunner.java` with in-memory fakes via `test.bat`)

---

## 2. Overall Description

### 2.1 Product perspective
Standalone desktop application connected to a SQL Server database (`LibraryDB`), following a decoupled layered architecture:  
`UI (Swing / Console) -> Services (RBAC, Rules, Strategy, Observer) -> Repository Interfaces (DIP) -> JDBC Repositories -> SQL Server`.

### 2.2 User classes
| User | Description |
|---|---|
| Admin | Manages staff accounts, deletes books, renames categories, views analytics & CSV reports, edits system settings |
| Librarian | Manages books, categories (add), members, loans, and standard reports |

### 2.3 Operating environment
Windows / Linux / macOS with Java 11+ (tested on JDK 25), SQL Server 2017+ (Express supported), and Microsoft JDBC Driver for SQL Server.

### 2.4 Assumptions & constraints
- Default business rules: loan period 14 days, max 3 active loans per member, fine 5 currency units per late day (stored in `dbo.SystemSettings` and mirrored in `Config.java`).
- Text data in SQL Server is primarily ASCII/English (`VARCHAR` columns).
- Fine calculation supports interchangeable strategies (`StandardFinePolicy`, `GracePeriodFinePolicy`, `DiscountedFinePolicy`).

---

## 3. Functional Requirements

### 3.1 Authentication & users
| ID | Requirement | Priority |
|---|---|---|
| FR-01 | The system shall provide unified role-based login (**Admin Login** / **Librarian Login**) accepting username or email; the password is masked. | High |
| FR-02 | Passwords shall be hashed with PBKDF2-HMAC-SHA256 (65,536 iterations + per-user 16-byte salt), with legacy SHA2-256 verification compatibility. | High |
| FR-03 | After 3 failed attempts the application shall exit. | Medium |
| FR-04 | Public self-registration is disabled; only an Admin can create, edit, activate/deactivate, and reset passwords for staff accounts. | High |
| FR-05 | Only an Admin shall be able to delete books, rename categories, manage staff, and change system settings. | High |
| FR-06 | An Admin shall not be able to deactivate their own account or the last remaining active Admin account. | High |

### 3.2 Book management
| ID | Requirement | Priority |
|---|---|---|
| FR-10 | The system shall add a book (ISBN, title, author, category, year, copies). | High |
| FR-11 | The ISBN shall be unique. | High |
| FR-12 | The system shall edit a book; reducing total copies below the number currently on loan shall be rejected. | High |
| FR-13 | The system shall delete a book only if it has no loan history. | Medium |
| FR-14 | The system shall list all books and search by title, author, ISBN or category. | High |
| FR-15 | The system shall add new categories (and allow Admin to rename them). | Low |

### 3.3 Member management
| ID | Requirement | Priority |
|---|---|---|
| FR-20 | The system shall register a member (name required; email/phone optional and validated). | High |
| FR-21 | The system shall edit member data and search members by name, email or phone. | High |
| FR-22 | The system shall activate/deactivate a member; a member with unreturned books cannot be deactivated. | Medium |

### 3.4 Loan management & notifications
| ID | Requirement | Priority |
|---|---|---|
| FR-30 | The system shall issue a book to a member and set the due date = today + configured loan days (default 14). | High |
| FR-31 | Issuing shall be rejected if: member inactive, no available copy, member reached max active loans, member has an overdue book, or member already holds the same book. | High |
| FR-32 | Issuing and returning shall update stock atomically via `TransactionManager` (commit / rollback). | High |
| FR-33 | The system shall register a return and compute the fine using the active `FinePolicy` strategy. | High |
| FR-34 | The system shall list active loans and a member's loan history. | Medium |
| FR-35 | Notable events (`BOOK_ADDED`, `MEMBER_REGISTERED`, `BOOK_ISSUED`, `BOOK_RETURNED`) shall be published to subscribed `LibraryObserver` listeners. | Low |

### 3.5 Reports & settings
| ID | Requirement | Priority |
|---|---|---|
| FR-40 | The system shall list overdue loans with days late. | High |
| FR-41 | The system shall show statistics, monthly borrowing charts, most borrowed books, category breakdown, and librarian activity. | Medium |
| FR-42 | The Admin Console shall export reports as CSV and allow editing `SystemSettings`. | Medium |

---

## 4. Non-Functional Requirements
| ID | Category | Requirement |
|---|---|---|
| NFR-01 | Security | All SQL uses parameterized `PreparedStatement` queries; passwords use salted PBKDF2-HMAC-SHA256; RBAC enforced in service layer. |
| NFR-02 | Reliability | Multi-step operations use transactions with automatic rollback. |
| NFR-03 | Maintainability | Layered architecture with SOLID principles (DIP interfaces, Strategy, Observer) and extracted validation constants/helpers. |
| NFR-04 | Usability | Modern Swing desktop GUI with Readora branding, Damanhur University logo, live Light/Dark Mode toggle, focus rings, and readable errors. |
| NFR-05 | Testability | Service layer depends only on interfaces so automated unit tests run in-memory without a live SQL Server instance. |
| NFR-06 | Portability | Windows, Linux, macOS via Java; configuration isolated in `Config.java` and `dbo.SystemSettings`. |
| NFR-07 | Integrity | Foreign keys, filtered unique indexes, and CHECK constraints enforce valid data at database level. |

---

## 5. Use Cases (summary)

| UC | Name | Actor | Main flow |
|---|---|---|---|
| UC-01 | Login | Admin, Librarian | Choose role tab → enter credentials → verify hash & role → route to Admin Console or Librarian Workspace |
| UC-02 | Add book | Librarian / Admin | Enter details → validate → insert → notify observers |
| UC-03 | Register member | Librarian | Enter details → validate → insert → notify observers |
| UC-04 | Issue book | Librarian | Select member & book → check rules → transaction (loan + stock−1) → notify observers |
| UC-05 | Return book | Librarian | Select loan → compute fine via `FinePolicy` → transaction (close loan + stock+1) → show fine |
| UC-06 | View overdue & analytics reports | Librarian / Admin | Display overdue loans, KPI charts, and export CSV (Admin) |
| UC-07 | Manage staff & settings | Admin | Create/edit/deactivate staff, reset passwords, update `SystemSettings` |

**UC-04 alternative flows:** member not found; member inactive; book not found; no copies; limit reached; overdue exists; duplicate loan → `BusinessError`, nothing saved.

---

## 6. Business Rules
| ID | Rule |
|---|---|
| BR-01 | Default loan period is 14 days (configurable in System Settings). |
| BR-02 | Default max active loans per member is 3 (configurable in System Settings). |
| BR-03 | Default fine = 5 × overdue days, calculated via `FinePolicy` strategy. |
| BR-04 | Available copies always satisfy 0 ≤ available ≤ total. |
| BR-05 | Books with loan history are never deleted (audit trail). |
