# Library Management System (Java)

Desktop GUI application written in Java Swing with SQL Server via JDBC, implementing strict two-role Role-Based Access Control (**Admin** and **Librarian** only) and clean layered architecture:

    Swing GUI (Admin Console / Librarian Workspace)  ->  Services (RBAC & Rules)  ->  Repositories (SQL)  ->  Database  ->  SQL Server

> **Roles Supported:** `Admin` and `Librarian` only (no student portal or public registration).  
> For full RBAC, security, database migration, and architecture details, see [docs/ADMIN_AND_RBAC_GUIDE.md](docs/ADMIN_AND_RBAC_GUIDE.md).

## Folder structure

    LibraryManagementSystemJava/
    ├── database/
    │   ├── schema.sql               run ONCE for a fresh DB (creates LibraryDB + seed data + app login)
    │   └── migration_admin_rbac.sql non-destructive upgrade for an existing LibraryDB
    ├── lib/                         SQL Server JDBC driver (.jar)
    ├── src/
    │   ├── Main.java                entry point (launches Swing GUI by default, or --console)
    │   ├── config/Config.java       SQL Server connection + runtime circulation rules
    │   ├── db/Database.java         JDBC connection, parameterized queries, transactions
    │   ├── models/                  Book, Category, Loan, Member, Stats, User, SystemSettings, analytics
    │   ├── repositories/            User/Book/Member/Loan/Settings repositories (all SQL)
    │   ├── services/                AuthService (RBAC + sessions), LibraryService, PasswordHasher, BusinessError
    │   ├── tools/SeedAdmin.java     CLI utility to securely seed additional Admin accounts
    │   └── ui/
    │       ├── ConsoleUI.java       optional console interface (--console)
    │       └── gui/                 Swing GUI: Splash, Unified Login, Librarian Workspace & Admin Console
    ├── docs/                        ADMIN_AND_RBAC_GUIDE.md, SRS, UML, ERD, Final documentation
    ├── compile.bat / run.bat        Windows scripts (auto-detects JDK 25 / JAVA_HOME)
    └── compile.sh / run.sh          Linux / macOS scripts

## Requirements

1. JDK 11 or newer (project scripts target installed **JDK 25** or `%JAVA_HOME%`).
2. Microsoft SQL Server (Express or Developer/Standard) and SSMS.
3. Microsoft JDBC Driver for SQL Server in `lib/` (included: `lib/mssql-jdbc-13.6.3.jre11.jar`).

## How to run

### Step 1 - Database
1. Open SSMS and connect to your SQL Server instance.
2. **Fresh database:** Open and execute `database/schema.sql` (F5). It creates `LibraryDB`, tables, seed data, and the scoped `library_app` SQL login used in `Config.java`.
   *(If you already had an older `LibraryDB`, execute `database/migration_admin_rbac.sql` instead to preserve your existing data.)*

### Step 2 - Allow Java to connect
The JDBC driver connects over TCP/IP with SQL Authentication:
1. SQL Server Configuration Manager -> SQL Server Network Configuration -> enable **TCP/IP**, then restart the SQL Server service.
2. Ensure SQL Server security is set to **SQL Server and Windows Authentication mode**.
3. Verify `src/config/Config.java` (`CONNECTION_URL`, `DB_USER`, `DB_PASSWORD`) matches your instance (defaults to `localhost:1433` with `library_app`).

### Step 3 - Compile and run
Open a terminal in the project folder (or double-click `run.bat` after compiling):

Windows:

    compile.bat
    run.bat

Optional console fallback:

    run.bat --console

### Step 4 - Log in (Unified Login Screen)

Choose **Admin Login** or **Librarian Login** on the login screen (accepts Username or Email):

| Username  | Email                   | Password | Role      | Redirects To |
|-----------|-------------------------|----------|-----------|--------------|
| admin     | admin@library.local     | admin123 | Admin     | Admin Console (Analytics, Staff, Books, Borrowing, Reports, Settings) |
| librarian | librarian@library.local | lib123   | Librarian | Librarian Workspace (Dashboard, Books, Members, Searchable Loans, Reports) |

- Public registration is disabled; only an **Admin** can create or manage Librarian and additional Admin accounts.
- The application closes after 3 failed login attempts.

## Library rules (configurable by Admin in System Settings)
- Default loan period: 14 days
- Maximum active loans per member: 3
- Fine: 5.00 per late day
