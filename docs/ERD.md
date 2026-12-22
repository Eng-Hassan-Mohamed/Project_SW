# Entity Relationship Diagram (ERD) — Readora

Database: Microsoft SQL Server (`LibraryDB`).  
Render the diagram in VS Code (Markdown Preview Mermaid Support), GitHub, or paste it into https://mermaid.live and export as PNG for the final report.

```mermaid
erDiagram
    USERS ||--o{ LOANS : "issues"
    USERS ||--o{ SYSTEMSETTINGS : "updates"
    MEMBERS ||--o{ LOANS : "borrows"
    BOOKS ||--o{ LOANS : "is borrowed in"
    CATEGORIES ||--o{ BOOKS : "classifies"

    USERS {
        int UserId PK
        varchar Username UK
        varchar Email "Filtered UK"
        varchar Phone
        varbinary PasswordHash
        varbinary PasswordSalt "NULL for legacy SHA2-256"
        varchar FullName
        varchar Role "Admin | Librarian"
        bit IsActive
        datetime2 CreatedAt
        datetime2 LastLoginAt
    }
    CATEGORIES {
        int CategoryId PK
        varchar Name UK
    }
    BOOKS {
        int BookId PK
        varchar ISBN UK
        varchar Title
        varchar Author
        int CategoryId FK
        int PublishYear
        int TotalCopies
        int AvailableCopies
    }
    MEMBERS {
        int MemberId PK
        varchar FullName
        varchar Email
        varchar Phone
        date JoinDate
        bit IsActive
    }
    LOANS {
        int LoanId PK
        int BookId FK
        int MemberId FK
        int IssuedBy FK
        date IssueDate
        date DueDate
        date ReturnDate "NULL = not returned"
        decimal FineAmount
    }
    SYSTEMSETTINGS {
        int SettingId PK "Always 1"
        varchar LibraryName
        varchar LibraryEmail
        varchar LibraryPhone
        varchar LibraryAddress
        int DefaultLoanDays
        int MaxActiveLoans
        decimal FinePerDay
        datetime2 UpdatedAt
        int UpdatedBy FK
    }
```

## Relationships
| Relationship | Cardinality | Notes |
|---|---|---|
| Category → Books | 1 : N | Each book has exactly one category |
| Book → Loans | 1 : N | A book can be loaned many times |
| Member → Loans | 1 : N | A member can have many loans |
| User → Loans | 1 : N | Records which staff member issued the loan |
| User → SystemSettings | 1 : 0..1 | Tracks the Admin who last updated system settings |

## Constraints
- `Books.ISBN`, `Users.Username`, `Categories.Name` are UNIQUE.
- `UX_Users_Email` is a filtered UNIQUE index (`WHERE Email IS NOT NULL AND Email <> ''`).
- `CHECK (AvailableCopies BETWEEN 0 AND TotalCopies)`.
- `CHECK (Role IN ('Admin','Librarian'))`.
- All foreign keys are enforced (no deleting a book/member that has loans).
- Indexes: `IX_Loans_Member`, `IX_Loans_Book`, `IX_Books_Title`.

## Normalization
All tables are in 3NF: every non-key attribute depends only on the primary key; categories were separated from books to avoid repeating category names; the fine is stored on the loan because it is a historical value fixed at return time; system configuration is isolated in the single-row `SystemSettings` table.
