# Library Management System — Admin & Librarian RBAC Documentation

This document describes the Role-Based Access Control (RBAC) architecture, Admin Console, Librarian Workspace, authentication flow, database schema, and operational procedures.

> **Role Scope:** This system supports **ONLY TWO ROLES**: **`Admin`** and **`Librarian`**. There is **no Student role**, no student registration, and no student login portal.

---

## A. Admin Registration

1. **Initial Admin Seeding:**
   - Public Admin registration is **never** available in the UI or service layer.
   - The initial Admin account (`admin` / `admin@library.local`) is created through:
     - **Fresh database setup:** [`database/schema.sql`](../database/schema.sql)
     - **Existing database migration:** [`database/migration_admin_rbac.sql`](../database/migration_admin_rbac.sql)
   - Alternatively, you can create an Admin from the command line using [`src/tools/SeedAdmin.java`](../src/tools/SeedAdmin.java):
     ```bat
     compile.bat
     "C:\Program Files\Java\jdk-25\bin\java.exe" -cp "out;lib/*" tools.SeedAdmin sysadmin2 admin2@library.local "StrongPass#2026" "Second Administrator"
     ```
2. **Additional Admin Accounts:**
   - Only an already authenticated `Admin` can create additional `Admin` accounts inside the **Admin Console → Librarians & Staff → `+ Add Admin`** (or via `AuthService.createAdmin(...)`, which enforces `auth.requireAdmin()`).
3. **Credential Management:**
   - Newly created or password-reset accounts use **PBKDF2-HMAC-SHA256** (65,536 iterations, 256-bit key) with a unique 16-byte `SecureRandom` per-user salt stored in `dbo.Users.PasswordSalt`.
   - Pre-existing legacy seeded rows (`PasswordSalt IS NULL`) authenticate using SHA2-256 and remain 100% compatible.
   - Admin accounts cannot deactivate themselves or deactivate the last remaining active Admin.

---

## B. Librarian Registration & Lifecycle

1. **Provisioning by Admin:**
   - Public self-registration has been removed. Only an `Admin` can create Librarian accounts via **Admin Console → Librarians & Staff → `+ Add Librarian`** (`AuthService.createLibrarian(...)`).
2. **Required & Optional Fields:**
   - **Full Name** *(required)*
   - **Username** *(required, 3–50 characters, no spaces, strictly unique)*
   - **Email** *(required for Librarians, valid email format, strictly unique)*
   - **Initial Password** *(required, minimum 6 characters — includes a 1-click strong password generator)*
   - **Phone Number** *(optional, 7–15 digits)*
   - **Account Status** *(Active / Inactive)*
3. **Receiving Credentials & Logging In:**
   - Upon creation, the Admin Console displays a credentials summary dialog (`Username`, `Email`, `Password`) for the Admin to deliver to the Librarian.
   - The Librarian logs in on the **Librarian Login** tab using either their **Username** or **Email** plus their password.
4. **Activation, Deactivation, Profile & Password Reset:**
   - Admin can edit Librarian details, toggle **Active / Inactive** status (inactive accounts are immediately blocked at authentication), reset passwords securely, and view each Librarian's **Profile & Activity** (loans issued, active loans, overdue issuances).

---

## C. Login Flow & Route Protection

1. **Unified Login Interface ([`AuthPanel.java`](../src/ui/gui/AuthPanel.java)):**
   - Provides two explicit login modes: **Librarian Login** and **Admin Login**.
   - Accepts **Username or Email** + **Password**.
2. **Authentication & Role Identification ([`AuthService.java`](../src/services/AuthService.java)):**
   - `AuthService.loginForRole(identifier, password, expectedRole)` calls `UserRepository.authenticate(...)` which verifies the salted PBKDF2-HMAC-SHA256 hash (or legacy SHA2-256), checks `IsActive = 1`, updates `LastLoginAt`, and verifies that the authenticated user's `Role` matches the chosen login mode.
   - Upon success, `AuthService` generates a 24-byte `SecureRandom` session token (`sessionToken`).
3. **Role-Based Dashboard Routing ([`LibraryGuiApp.java`](../src/ui/gui/LibraryGuiApp.java)):**
   - **`Admin`** → routed to [`AdminShell`](../src/ui/gui/admin/AdminShell.java) (dark-slate Admin Console).
   - **`Librarian`** → routed to [`AppShell`](../src/ui/gui/AppShell.java) (existing Librarian Workspace).
4. **Protected Routes & Service-Layer Enforcement:**
   - Frontend navigation methods in both `AdminShell` (`ensureAdminAccess()`) and `AppShell` (`selectNav()` / `goStaffUsers()`) verify authentication and role before switching panels.
   - Backend service methods in `AuthService` (`requireAuthenticated()`, `requireAdmin()`) and `LibraryService` (`requireAuth()`, `requireAdmin()`) enforce permissions on every call — hiding UI buttons alone is never relied upon.
   - Logout (`auth.logout()`) clears both `currentUser` and `sessionToken`, rejecting all subsequent service calls until re-authenticated.

---

## D. Permissions Comparison Table

| Feature / Operation | Admin | Librarian |
|---|---|---|
| Log in via Admin Login (Admin Console) | ✅ Yes | ❌ Rejected |
| Log in via Librarian Login (Librarian Workspace) | ❌ Rejected (uses Admin Console) | ✅ Yes |
| Admin Overview Dashboard & Live Charts | ✅ Yes | ❌ No |
| Create / Edit / Activate / Deactivate Librarians | ✅ Yes | ❌ Rejected |
| Reset Staff Passwords & View Librarian Activity | ✅ Yes | ❌ Rejected |
| Create Additional Admin Accounts | ✅ Yes | ❌ Rejected |
| View, Search, Add & Edit Books | ✅ Yes | ✅ Yes |
| Delete Books (when no loan history exists) | ✅ Yes | ❌ Rejected |
| Add Categories | ✅ Yes | ✅ Yes |
| Rename Categories | ✅ Yes | ❌ Rejected |
| Manage Members (Register, Edit, Toggle, History) | ✅ (via service/reports) | ✅ Yes |
| Issue Books & Process Returns (with SearchPicker) | ✅ (via service) | ✅ Yes |
| View All Borrowing Records (All/Active/Returned/Overdue) | ✅ Yes | ❌ Active/Overdue/Member History only |
| Admin Analytics Reports & CSV Export | ✅ Yes (5 reports) | ❌ Standard Reports view |
| Manage System Settings (Duration, Max Loans, Fines, Info) | ✅ Yes | ❌ Rejected |

---

## E. Database Architecture & Migration

1. **Reused Existing Tables:**
   - `dbo.Users`, `dbo.Categories`, `dbo.Books`, `dbo.Members`, `dbo.Loans` are all preserved with their existing foreign keys and data.
2. **Columns Added to `dbo.Users`:**
   - `Email VARCHAR(120) NULL` with filtered unique index `UX_Users_Email` (`WHERE Email IS NOT NULL AND Email <> ''`)
   - `Phone VARCHAR(20) NOT NULL DEFAULT ''`
   - `PasswordSalt VARBINARY(16) NULL`
   - `CreatedAt DATETIME2 NOT NULL DEFAULT GETDATE()`
   - `LastLoginAt DATETIME2 NULL`
3. **New Table Added:**
   - `dbo.SystemSettings` (single-row configuration table `SettingId = 1` storing `LibraryName`, `LibraryEmail`, `LibraryPhone`, `LibraryAddress`, `DefaultLoanDays`, `MaxActiveLoans`, `FinePerDay`, `UpdatedAt`, `UpdatedBy` FK → `dbo.Users(UserId)`).
4. **Relationships:**
   - `dbo.Loans.IssuedBy` → `dbo.Users(UserId)` powers Librarian activity metrics and audit logs.
   - `dbo.SystemSettings.UpdatedBy` → `dbo.Users(UserId)` tracks the Admin who last modified circulation rules.
5. **Migration Script:**
   - [`database/migration_admin_rbac.sql`](../database/migration_admin_rbac.sql) upgrades an existing `LibraryDB` non-destructively without losing any existing users, books, members, or loans.

---

## F. Changed & Created Files

### Database & Tools
- `database/migration_admin_rbac.sql` *(new)* — Non-destructive SQL Server migration for `Users` extensions and `SystemSettings`.
- `database/schema.sql` *(modified)* — Full schema updated for fresh installs with `Users` extensions and `SystemSettings`.
- `src/tools/SeedAdmin.java` *(new)* — CLI tool to securely seed an Admin account using PBKDF2-HMAC-SHA256.

### Config, Infrastructure, Models & Repositories
- `src/config/Config.java` *(modified)* — Runtime-updatable circulation policy and library name synced with `SystemSettings`.
- `src/db/Database.java` *(modified)* — Added `queryRaw`, `queryObj`, `executeObj` for `byte[]` password hashes/salts and typed parameters.
- `src/models/User.java` *(modified)* — Added `email`, `phone`, `createdAt`, `lastLoginAt`.
- `src/models/Stats.java` *(modified)* — Added `borrowedCopies`, `categoriesCount`, `activeLibrarians`, `totalLoans`.
- `src/models/Loan.java` *(modified)* — Added `issuedBy`, `issuedByName`.
- `src/models/SystemSettings.java` *(new)* — Settings data model.
- `src/models/MonthlyStat.java`, `src/models/BookBorrowStat.java`, `src/models/CategoryStat.java`, `src/models/LibrarianActivity.java` *(new)* — Analytics models.
- `src/repositories/UserRepository.java` *(modified)* — Email/username auth, PBKDF2 + legacy SHA-256 verification, `LastLoginAt` update, search/filter, edit, password reset.
- `src/repositories/BookRepository.java` *(modified)* — Added category rename & uniqueness check.
- `src/repositories/LoanRepository.java` *(modified)* — Added `IssuedByName`, `getAllFiltered`, `getByIssuedBy`, `getMonthlyActivity`, `getMostBorrowedBooks`, `getCategoryStats`, `getLibrarianActivities`, and extended `getStats`.
- `src/repositories/SettingsRepository.java` *(new)* — Persistence for `dbo.SystemSettings`.

### Services (RBAC & Security)
- `src/services/PasswordHasher.java` *(new)* — PBKDF2-HMAC-SHA256 hashing + legacy SHA2-256 verification + temp password generator.
- `src/services/AuthService.java` *(modified)* — Role-checked login, session token management, RBAC guards, Admin-only Librarian/Admin provisioning; public sign-up removed.
- `src/services/LibraryService.java` *(modified)* — RBAC enforcement (`requireAuth`/`requireAdmin`), runtime settings sync, analytics and category management methods.

### Presentation Layer (Swing UI)
- `src/ui/gui/AuthPanel.java` *(modified)* — Unified Login with **Librarian Login** / **Admin Login** modes; public Sign Up removed.
- `src/ui/gui/LibraryGuiApp.java` *(modified)* — Role-based routing (`Admin` → `AdminShell`, `Librarian` → `AppShell`).
- `src/ui/gui/AppShell.java` *(modified)* — Preserved existing Librarian Workspace with added session route guard.
- `src/ui/gui/admin/AdminShell.java` *(new)* — Separate dark-slate Admin Console shell with RBAC route guard.
- `src/ui/gui/admin/AdminCharts.java` *(new)* — Custom Java2D charts (Monthly Activity, Most Borrowed Books, Category Distribution, Inventory Gauge).
- `src/ui/gui/admin/AdminOverviewView.java` *(new)* — 8 live KPIs + 4 real-data charts.
- `src/ui/gui/admin/AdminLibrariansView.java` *(new)* — Full Librarian & Staff CRUD, search/filter, password reset, profile & activity modal, `+ Add Admin`.
- `src/ui/gui/admin/AdminBooksView.java` *(new)* — Books & Inventory management + Category manager modal.
- `src/ui/gui/admin/AdminBorrowingView.java` *(new)* — All/Active/Overdue/Returned borrowing monitor.
- `src/ui/gui/admin/AdminReportsView.java` *(new)* — 5 analytics reports with UTF-8 CSV export.
- `src/ui/gui/admin/AdminSettingsView.java` *(new)* — Persistent Library Info & Circulation Policy settings.
- `src/Main.java` *(modified)* — Wired `SettingsRepository` and `AuthService` into `LibraryService`.

---

## G. Running the System

1. **Database Setup:**
   - **Existing DB:** Execute [`database/migration_admin_rbac.sql`](../database/migration_admin_rbac.sql) on SQL Server (`LibraryDB`).
   - **Fresh DB:** Execute [`database/schema.sql`](../database/schema.sql) in SSMS or `sqlcmd`.
2. **Configuration:**
   - Verify SQL Server connection settings in [`src/config/Config.java`](../src/config/Config.java).
3. **Compile & Run (Windows):**
   ```bat
   compile.bat
   run.bat
   ```
   - Initial Admin login: **`admin`** (or **`admin@library.local`**) / **`admin123`**
   - Sample Librarian login: **`librarian`** / **`lib123`**
4. **Seed an Additional Initial Admin via CLI (optional):**
   ```bat
   "C:\Program Files\Java\jdk-25\bin\java.exe" -cp "out;lib/*" tools.SeedAdmin <username> <email> <password> "<fullName>"
   ```
