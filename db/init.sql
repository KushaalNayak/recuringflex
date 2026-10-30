-- RecurringFlex Systems - MySQL Database Initialization
-- Run this once on your MySQL server to create the required schemas.
-- Services use createDatabaseIfNotExist=true, so this is optional
-- but recommended for a clean setup.

CREATE DATABASE IF NOT EXISTS RecurringFlex
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

GRANT ALL PRIVILEGES ON RecurringFlex.* TO 'root'@'localhost';

FLUSH PRIVILEGES;