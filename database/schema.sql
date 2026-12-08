/* =====================================================================
   Library Management System - SQL Server schema + seed data
   Run this whole file ONCE in SQL Server Management Studio (SSMS).
   Default login after running:  admin / admin123   (change it later!)
   NOTE: text columns are VARCHAR on purpose (the Java JDBC layer is set to send
   ANSI text), so use English letters/digits for data.
   ===================================================================== */

IF DB_ID('LibraryDB') IS NULL
    CREATE DATABASE LibraryDB;
GO

USE LibraryDB;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* ---------- Drop old tables (safe re-run) ---------- */
IF OBJECT_ID('dbo.SystemSettings', 'U') IS NOT NULL DROP TABLE dbo.SystemSettings;
IF OBJECT_ID('dbo.Loans', 'U')          IS NOT NULL DROP TABLE dbo.Loans;
IF OBJECT_ID('dbo.Books', 'U')          IS NOT NULL DROP TABLE dbo.Books;
IF OBJECT_ID('dbo.Categories', 'U')     IS NOT NULL DROP TABLE dbo.Categories;
IF OBJECT_ID('dbo.Members', 'U')        IS NOT NULL DROP TABLE dbo.Members;
IF OBJECT_ID('dbo.Users', 'U')          IS NOT NULL DROP TABLE dbo.Users;
GO

/* ---------- Users (Admin & Librarian staff ONLY) ---------- */
CREATE TABLE dbo.Users (
    UserId       INT IDENTITY(1,1) PRIMARY KEY,
    Username     VARCHAR(50)  NOT NULL UNIQUE,
    Email        VARCHAR(120) NULL,
    Phone        VARCHAR(20)  NOT NULL DEFAULT '',
    PasswordHash VARBINARY(32) NOT NULL,              -- PBKDF2-HMAC-SHA256 (salted) or legacy SHA2-256
    PasswordSalt VARBINARY(16) NULL,                  -- NULL for legacy SHA2-256 seed rows
    FullName     VARCHAR(100) NOT NULL,
    Role         VARCHAR(20)  NOT NULL
                 CONSTRAINT CK_Users_Role CHECK (Role IN ('Admin', 'Librarian')),
    IsActive     BIT NOT NULL DEFAULT 1,
    CreatedAt    DATETIME2 NOT NULL DEFAULT GETDATE(),
    LastLoginAt  DATETIME2 NULL
);

CREATE UNIQUE INDEX UX_Users_Email
ON dbo.Users(Email)
WHERE Email IS NOT NULL AND Email <> '';

/* ---------- Categories ---------- */
CREATE TABLE dbo.Categories (
    CategoryId INT IDENTITY(1,1) PRIMARY KEY,
    Name       VARCHAR(80) NOT NULL UNIQUE
);

/* ---------- Books ---------- */
CREATE TABLE dbo.Books (
    BookId          INT IDENTITY(1,1) PRIMARY KEY,
    ISBN            VARCHAR(20)  NOT NULL UNIQUE,
    Title           VARCHAR(200) NOT NULL,
    Author          VARCHAR(120) NOT NULL,
    CategoryId      INT NOT NULL
                    CONSTRAINT FK_Books_Categories REFERENCES dbo.Categories(CategoryId),
    PublishYear     INT NOT NULL,
    TotalCopies     INT NOT NULL CONSTRAINT CK_Books_Total CHECK (TotalCopies >= 0),
    AvailableCopies INT NOT NULL,
    CONSTRAINT CK_Books_Available CHECK (AvailableCopies >= 0 AND AvailableCopies <= TotalCopies)
);

/* ---------- Members ---------- */
CREATE TABLE dbo.Members (
    MemberId INT IDENTITY(1,1) PRIMARY KEY,
    FullName VARCHAR(100) NOT NULL,
    Email    VARCHAR(100) NOT NULL DEFAULT '',
    Phone    VARCHAR(20)  NOT NULL DEFAULT '',
    JoinDate DATE NOT NULL DEFAULT CAST(GETDATE() AS DATE),
    IsActive BIT  NOT NULL DEFAULT 1
);

/* ---------- Loans ---------- */
CREATE TABLE dbo.Loans (
    LoanId     INT IDENTITY(1,1) PRIMARY KEY,
    BookId     INT NOT NULL CONSTRAINT FK_Loans_Books   REFERENCES dbo.Books(BookId),
    MemberId   INT NOT NULL CONSTRAINT FK_Loans_Members REFERENCES dbo.Members(MemberId),
    IssuedBy   INT NOT NULL CONSTRAINT FK_Loans_Users   REFERENCES dbo.Users(UserId),
    IssueDate  DATE NOT NULL DEFAULT CAST(GETDATE() AS DATE),
    DueDate    DATE NOT NULL,
    ReturnDate DATE NULL,
    FineAmount DECIMAL(10,2) NOT NULL DEFAULT 0
);

/* ---------- System Settings (single-row config managed by Admin) ---------- */
CREATE TABLE dbo.SystemSettings (
    SettingId       INT PRIMARY KEY CONSTRAINT CK_SystemSettings_SingleRow CHECK (SettingId = 1),
    LibraryName     VARCHAR(120) NOT NULL,
    LibraryEmail    VARCHAR(120) NOT NULL DEFAULT '',
    LibraryPhone    VARCHAR(30)  NOT NULL DEFAULT '',
    LibraryAddress  VARCHAR(200) NOT NULL DEFAULT '',
    DefaultLoanDays INT NOT NULL CONSTRAINT CK_Settings_LoanDays CHECK (DefaultLoanDays BETWEEN 1 AND 365),
    MaxActiveLoans  INT NOT NULL CONSTRAINT CK_Settings_MaxLoans CHECK (MaxActiveLoans BETWEEN 1 AND 50),
    FinePerDay      DECIMAL(10,2) NOT NULL CONSTRAINT CK_Settings_Fine CHECK (FinePerDay >= 0),
    UpdatedAt       DATETIME2 NOT NULL DEFAULT GETDATE(),
    UpdatedBy       INT NULL CONSTRAINT FK_Settings_Users REFERENCES dbo.Users(UserId)
);

CREATE INDEX IX_Loans_Member ON dbo.Loans(MemberId, ReturnDate);
CREATE INDEX IX_Loans_Book   ON dbo.Loans(BookId, ReturnDate);
CREATE INDEX IX_Books_Title  ON dbo.Books(Title);
GO

/* ---------- Seed data ---------- */
INSERT INTO dbo.Users (Username, Email, PasswordHash, FullName, Role) VALUES
 ('admin',     'admin@library.local',     HASHBYTES('SHA2_256', CAST('admin123' AS VARCHAR(100))), 'System Administrator', 'Admin'),
 ('librarian', 'librarian@library.local', HASHBYTES('SHA2_256', CAST('lib123'   AS VARCHAR(100))), 'Main Librarian',      'Librarian');

INSERT INTO dbo.SystemSettings
    (SettingId, LibraryName, LibraryEmail, LibraryPhone, LibraryAddress, DefaultLoanDays, MaxActiveLoans, FinePerDay)
VALUES
    (1, 'University Library', 'library@campus.edu', '', 'Main Campus Building', 14, 3, 5.00);

INSERT INTO dbo.Categories (Name) VALUES
 ('Computer Science'), ('Medicine'), ('Engineering'), ('Literature'), ('History');

INSERT INTO dbo.Books (ISBN, Title, Author, CategoryId, PublishYear, TotalCopies, AvailableCopies) VALUES
 ('9780132350884', 'Clean Code',                         'Robert C. Martin', 1, 2008, 3, 3),
 ('9780201633610', 'Design Patterns',                    'Erich Gamma',      1, 1994, 2, 2),
 ('9780134494166', 'Clean Architecture',                 'Robert C. Martin', 1, 2017, 2, 2),
 ('9781259644030', 'Software Engineering',               'Roger Pressman',   1, 2019, 4, 4),
 ('9780323529570', 'Gray Anatomy for Students',          'Richard Drake',    2, 2019, 2, 2),
 ('9781260116595', 'Harrison Internal Medicine',         'J. Larry Jameson', 2, 2018, 1, 1),
 ('9780136042594', 'Engineering Mechanics',              'R. C. Hibbeler',   3, 2010, 3, 3),
 ('9780140449136', 'The Histories',                      'Herodotus',        5, 2003, 2, 2);

INSERT INTO dbo.Members (FullName, Email, Phone) VALUES
 ('Ahmed Hassan', 'ahmed@example.com', '01000000001'),
 ('Sara Mostafa', 'sara@example.com',  '01000000002'),
 ('Omar Khaled',  'omar@example.com',  '01000000003');
GO

/* ---------- Scoped SQL Login for Config.java (safe re-run) ---------- */
IF SUSER_ID('library_app') IS NULL
    CREATE LOGIN library_app WITH PASSWORD = N'LibApp#2026!', DEFAULT_DATABASE = LibraryDB, CHECK_POLICY = OFF;
IF USER_ID('library_app') IS NULL
    CREATE USER library_app FOR LOGIN library_app;
ALTER ROLE db_owner ADD MEMBER library_app;
GO

PRINT 'LibraryDB created successfully.';
GO
