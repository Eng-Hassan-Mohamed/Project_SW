/* =====================================================================
   Non-destructive Migration: Admin & Librarian RBAC + System Settings
   Safe to run on an existing LibraryDB without losing any data.
   ===================================================================== */
USE LibraryDB;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* 1) Extend dbo.Users with Email, Phone, PasswordSalt, CreatedAt, LastLoginAt */
IF COL_LENGTH('dbo.Users', 'Email') IS NULL
    ALTER TABLE dbo.Users ADD Email VARCHAR(120) NULL;
GO

IF COL_LENGTH('dbo.Users', 'Phone') IS NULL
    ALTER TABLE dbo.Users ADD Phone VARCHAR(20) NOT NULL CONSTRAINT DF_Users_Phone DEFAULT '';
GO

IF COL_LENGTH('dbo.Users', 'PasswordSalt') IS NULL
    ALTER TABLE dbo.Users ADD PasswordSalt VARBINARY(16) NULL;
GO

IF COL_LENGTH('dbo.Users', 'CreatedAt') IS NULL
    ALTER TABLE dbo.Users ADD CreatedAt DATETIME2 NOT NULL CONSTRAINT DF_Users_CreatedAt DEFAULT GETDATE();
GO

IF COL_LENGTH('dbo.Users', 'LastLoginAt') IS NULL
    ALTER TABLE dbo.Users ADD LastLoginAt DATETIME2 NULL;
GO

/* Enforce unique non-empty emails while allowing legacy users with NULL/empty email */
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'UX_Users_Email' AND object_id = OBJECT_ID('dbo.Users')
)
BEGIN
    CREATE UNIQUE INDEX UX_Users_Email
    ON dbo.Users(Email)
    WHERE Email IS NOT NULL AND Email <> '';
END
GO

/* 2) Ensure initial Admin account exists (without overwriting existing passwords) */
IF NOT EXISTS (SELECT 1 FROM dbo.Users WHERE Username = 'admin')
BEGIN
    INSERT INTO dbo.Users (Username, Email, Phone, PasswordHash, FullName, Role, IsActive)
    VALUES (
        'admin',
        'admin@library.local',
        '',
        HASHBYTES('SHA2_256', CAST('admin123' AS VARCHAR(100))),
        'System Administrator',
        'Admin',
        1
    );
END
ELSE
BEGIN
    UPDATE dbo.Users
    SET Email = 'admin@library.local'
    WHERE Username = 'admin' AND (Email IS NULL OR Email = '');
END
GO

/* 3) SystemSettings table (persists circulation & library settings) */
IF OBJECT_ID('dbo.SystemSettings', 'U') IS NULL
BEGIN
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

    INSERT INTO dbo.SystemSettings
        (SettingId, LibraryName, LibraryEmail, LibraryPhone, LibraryAddress, DefaultLoanDays, MaxActiveLoans, FinePerDay)
    VALUES
        (1, 'University Library', 'library@campus.edu', '', 'Main Campus Building', 14, 3, 5.00);
END
GO

/* 4) Ensure scoped SQL login for Config.java exists */
IF SUSER_ID('library_app') IS NULL
    CREATE LOGIN library_app WITH PASSWORD = N'LibApp#2026!', DEFAULT_DATABASE = LibraryDB, CHECK_POLICY = OFF;
IF USER_ID('library_app') IS NULL
    CREATE USER library_app FOR LOGIN library_app;
ALTER ROLE db_owner ADD MEMBER library_app;
GO

PRINT 'Migration applied successfully.';
GO
