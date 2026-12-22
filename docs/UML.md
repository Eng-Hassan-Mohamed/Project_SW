# UML Diagrams — Readora (Damanhur University Library)

All diagrams use Mermaid and reflect the **Java** implementation (Swing GUI + optional Console fallback, SQL Server via JDBC, SOLID principles, Strategy & Observer patterns).  
Render in VS Code, GitHub or https://mermaid.live and export images for the final report.

## 1. Use Case Diagram

```mermaid
flowchart LR
    Lib([Librarian])
    Adm([Admin])
    Adm -. inherits .-> Lib

    subgraph LMS[Readora — Library Management System]
        UC1(Login by Role)
        UC2(Manage books & categories)
        UC3(Manage members)
        UC4(Issue book)
        UC5(Return book & calculate fine)
        UC6(View overdue report)
        UC7(View statistics & CSV reports)
        UC8(Manage staff accounts)
        UC9(Delete book)
        UC10(Manage system settings)
        UC11(Switch Light / Dark theme)
    end

    Lib --> UC1
    Lib --> UC2
    Lib --> UC3
    Lib --> UC4
    Lib --> UC5
    Lib --> UC6
    Lib --> UC7
    Lib --> UC11
    Adm --> UC8
    Adm --> UC9
    Adm --> UC10
```

## 2. Layered Architecture (Component View)

```mermaid
flowchart TB
    UI["Presentation layer (Java Swing + Console)<br/>LibraryGuiApp, AuthPanel, AdminShell, AppShell,<br/>Theme (Light/Dark), AppLogo, ConsoleUI"]
    SV["Business & Security layer<br/>AuthService, LibraryService, PasswordHasher,<br/>FinePolicy (Strategy), LibraryObserver (Observer),<br/>ValidationConstants, ValidationUtils, StaffAccountRequest"]
    IF["Abstractions (DIP)<br/>IBookRepository, IMemberRepository, ILoanRepository,<br/>IUserRepository, ISettingsRepository, TransactionManager"]
    RP["Data access layer (JDBC)<br/>BookRepository, MemberRepository, LoanRepository,<br/>UserRepository, SettingsRepository"]
    DB["Infrastructure<br/>Database, DatabaseTransactionManager"]
    SQL[("SQL Server<br/>LibraryDB")]
    MD["Models<br/>User, Book, Category, Member, Loan,<br/>Stats, SystemSettings, Analytics models"]

    UI --> SV --> IF
    RP -.implements.-> IF
    RP --> DB --> SQL
    SV -.uses.-> MD
    RP -.uses.-> MD
    UI -.uses.-> MD
```

## 3. Class Diagram (Java)

```mermaid
classDiagram
    class AuthService {
        -IUserRepository users
        -User currentUser
        -String sessionToken
        +login(identifier, password) boolean
        +loginForRole(identifier, password, expectedRole) boolean
        +logout() void
        +isAdmin() boolean
        +isLibrarian() boolean
        +requireAuthenticated() void
        +requireAdmin() void
        +createStaffAccount(StaffAccountRequest) int
        +updateStaffAccount(userId, StaffAccountRequest) void
        +resetUserPassword(userId, newPassword) void
        +setUserActive(userId, active) void
    }

    class StaffAccountRequest {
        +String username
        +String email
        +String phone
        +String password
        +String fullName
        +String role
        +boolean active
    }

    class LibraryService {
        -IBookRepository books
        -IMemberRepository members
        -ILoanRepository loans
        -AuthService auth
        -ISettingsRepository settingsRepo
        -TransactionManager transactions
        -FinePolicy finePolicy
        -List~LibraryObserver~ observers
        +setFinePolicy(FinePolicy) void
        +subscribe(LibraryObserver) void
        +unsubscribe(LibraryObserver) void
        +addBook(Book) int
        +updateBook(Book) void
        +deleteBook(bookId) void
        +registerMember(Member) int
        +issueBook(bookId, memberId, staffUserId) int
        +calculateFine(daysLate) double
        +returnBook(loanId) Loan
        +overdueLoans() List~Loan~
        +statistics() Stats
        +getSystemSettings() SystemSettings
        +saveSystemSettings(SystemSettings) void
    }

    class FinePolicy {
        <<interface>>
        +calculateFine(daysLate, finePerDay) double
    }
    class StandardFinePolicy {
        +calculateFine(daysLate, finePerDay) double
    }
    class GracePeriodFinePolicy {
        -int graceDays
        +calculateFine(daysLate, finePerDay) double
    }
    class DiscountedFinePolicy {
        -double multiplier
        +calculateFine(daysLate, finePerDay) double
    }

    class LibraryObserver {
        <<interface>>
        +onEvent(LibraryEvent) void
    }
    class ConsoleNotificationObserver {
        +onEvent(LibraryEvent) void
    }
    class LibraryEvent {
        +Type type
        +String message
        +int entityId
    }

    class TransactionManager {
        <<interface>>
        +isConnected() boolean
        +beginTransaction() void
        +commit() void
        +rollback() void
    }
    class DatabaseTransactionManager

    class IBookRepository { <<interface>> }
    class IMemberRepository { <<interface>> }
    class ILoanRepository { <<interface>> }
    class IUserRepository { <<interface>> }
    class ISettingsRepository { <<interface>> }

    class BookRepository
    class MemberRepository
    class LoanRepository
    class UserRepository
    class SettingsRepository

    class Database {
        <<static JDBC helper>>
        +connect(url, user, password) void
        +disconnect() void
        +query(sql, params) List~Map~
        +execute(sql, params) int
        +beginTransaction() void
        +commit() void
        +rollback() void
    }

    class BusinessError

    AuthService --> IUserRepository
    AuthService ..> StaffAccountRequest
    LibraryService --> IBookRepository
    LibraryService --> IMemberRepository
    LibraryService --> ILoanRepository
    LibraryService --> ISettingsRepository
    LibraryService --> TransactionManager
    LibraryService --> FinePolicy
    LibraryService --> LibraryObserver
    LibraryService ..> LibraryEvent
    LibraryService ..> BusinessError

    StandardFinePolicy ..|> FinePolicy
    GracePeriodFinePolicy ..|> FinePolicy
    DiscountedFinePolicy ..|> FinePolicy
    ConsoleNotificationObserver ..|> LibraryObserver
    DatabaseTransactionManager ..|> TransactionManager
    DatabaseTransactionManager --> Database

    BookRepository ..|> IBookRepository
    MemberRepository ..|> IMemberRepository
    LoanRepository ..|> ILoanRepository
    UserRepository ..|> IUserRepository
    SettingsRepository ..|> ISettingsRepository

    BookRepository --> Database
    MemberRepository --> Database
    LoanRepository --> Database
    UserRepository --> Database
    SettingsRepository --> Database
```

## 4. Sequence Diagram — Issue a Book

```mermaid
sequenceDiagram
    actor L as Librarian
    participant UI as LoansView (Swing GUI)
    participant S as LibraryService
    participant M as IMemberRepository
    participant B as IBookRepository
    participant LR as ILoanRepository
    participant TX as TransactionManager
    participant O as LibraryObserver

    L->>UI: Select Member & Book, click Issue
    UI->>S: issueBook(bookId, memberId, staffUserId)
    S->>M: getById(memberId)
    S->>B: getById(bookId)
    S->>LR: countActiveByMember / countOverdueByMember
    Note over S: validateLoanEligibility() passed
    S->>TX: beginTransaction()
    S->>LR: issue(bookId, memberId, loanDays, staffUserId)
    S->>B: changeAvailable(bookId, -1)
    S->>TX: commit()
    S->>O: onEvent(BOOK_ISSUED)
    S-->>UI: loanId
    UI-->>L: Confirmation message with loan ID
```

## 5. Sequence Diagram — Return a Book

```mermaid
sequenceDiagram
    actor L as Librarian
    participant UI as LoansView (Swing GUI)
    participant S as LibraryService
    participant LR as ILoanRepository
    participant FP as FinePolicy (Strategy)
    participant B as IBookRepository
    participant TX as TransactionManager
    participant O as LibraryObserver

    L->>UI: Click Return (loanId)
    UI->>S: returnBook(loanId)
    S->>LR: getById(loanId)
    LR-->>S: Loan (with daysLate)
    S->>FP: calculateFine(daysLate, finePerDay)
    FP-->>S: fine
    S->>TX: beginTransaction()
    S->>LR: markReturned(loanId, fine)
    S->>B: changeAvailable(bookId, +1)
    S->>TX: commit()
    S->>O: onEvent(BOOK_RETURNED)
    S-->>UI: Loan (with calculated fine)
    UI-->>L: Show return summary & fine amount
```

## 6. Activity Diagram — Issue Book Rules

```mermaid
flowchart TD
    A([Start]) --> B{Member exists and active?}
    B -- No --> X1[Throw BusinessError]
    B -- Yes --> C{Book exists and available > 0?}
    C -- No --> X1
    C -- Yes --> D{Active loans < maxActiveLoans?}
    D -- No --> X1
    D -- Yes --> E{Any overdue book?}
    E -- Yes --> X1
    E -- No --> F{Already holds this book?}
    F -- Yes --> X1
    F -- No --> G[TransactionManager.beginTransaction]
    G --> H[Insert loan, due = today + loanDays]
    H --> I[Available copies - 1]
    I --> J[TransactionManager.commit]
    J --> K[Notify LibraryObserver: BOOK_ISSUED]
    K --> L([Done: return loanId])
    X1 --> Z([End])
```

## 7. State Diagram — Loan Lifecycle

```mermaid
stateDiagram-v2
    [*] --> Active : issueBook
    Active --> Overdue : due date passes
    Active --> Returned : returnBook (fine = 0)
    Overdue --> Returned : returnBook (FinePolicy.calculateFine)
    Returned --> [*]
```
