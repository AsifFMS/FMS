# Financial Management System (FMS) - Installation Guide

Complete guide to install and run FMS on a fresh Windows PC.

---

## 📋 Table of Contents
1. [System Requirements](#system-requirements)
2. [Required Software](#required-software)
3. [Installation Steps](#installation-steps)
4. [Database Setup](#database-setup)
5. [Application Setup](#application-setup)
6. [First Time Configuration](#first-time-configuration)
7. [Troubleshooting](#troubleshooting)

---

## 💻 System Requirements

### Minimum Requirements
- **OS:** Windows 10 or later (64-bit)
- **RAM:** 4 GB minimum (8 GB recommended)
- **Storage:** 10 GB free space
- **Processor:** Intel Core i3 or equivalent
- **Display:** 1366x768 resolution minimum

---

## 📦 Required Software

### 1. Java Development Kit (JDK) 17 or Later
**Purpose:** Run the Java application

**Download Link:** https://www.oracle.com/java/technologies/downloads/#java17

**Alternative (OpenJDK):** https://adoptium.net/temurin/releases/

**File to Download:**
- Windows x64 Installer (`.msi` file)
- Example: `jdk-17_windows-x64_bin.msi`

---

### 2. Oracle Database 21c Express Edition (XE)
**Purpose:** Database for storing all FMS data

**Download Link:** https://www.oracle.com/database/technologies/xe-downloads.html

**File to Download:**
- Oracle Database 21c Express Edition for Windows x64
- File: `OracleXE213_Win64.zip` (approximately 2.3 GB)

**Alternative (Oracle Database 18c XE):** https://www.oracle.com/database/technologies/xe-prior-release-downloads.html

---

### 3. Oracle JDBC Driver (ojdbc11.jar)
**Purpose:** Java database connectivity

**Download Link:** https://www.oracle.com/database/technologies/appdev/jdbc-downloads.html

**File to Download:**
- ojdbc11.jar (for JDK 11 and above)
- **Direct Link:** https://download.oracle.com/otn-pub/otn_software/jdbc/233/ojdbc11.jar

**Note:** This file is already included in your FMS folder, but keep link for updates.

---

### 4. Text Editor (Optional but Recommended)
**Purpose:** View and edit configuration files

**Options:**
- **Notepad++:** https://notepad-plus-plus.org/downloads/
- **VS Code:** https://code.visualstudio.com/download
- **Sublime Text:** https://www.sublimetext.com/download

---

## 🔧 Installation Steps

### STEP 1: Install Java Development Kit (JDK)

1. **Download JDK 17** from the link above
2. **Run the installer** (`jdk-17_windows-x64_bin.msi`)
3. **Follow the installation wizard:**
   - Click "Next"
   - Choose installation directory (default: `C:\Program Files\Java\jdk-17`)
   - Click "Next" and "Install"
   - Wait for installation to complete
   - Click "Close"

4. **Verify Installation:**
   - Open Command Prompt (Press `Win + R`, type `cmd`, press Enter)
   - Type: `java -version`
   - You should see output like:
     ```
     java version "17.0.x" 2024-xx-xx LTS
     Java(TM) SE Runtime Environment (build 17.0.x+xx-LTS-xxx)
     Java HotSpot(TM) 64-Bit Server VM (build 17.0.x+xx-LTS-xxx, mixed mode, sharing)
     ```

5. **Set JAVA_HOME Environment Variable:**
   - Right-click "This PC" → Properties
   - Click "Advanced system settings"
   - Click "Environment Variables"
   - Under "System Variables", click "New"
   - Variable name: `JAVA_HOME`
   - Variable value: `C:\Program Files\Java\jdk-17` (your JDK installation path)
   - Click "OK"
   - Find "Path" variable, click "Edit"
   - Click "New" and add: `%JAVA_HOME%\bin`
   - Click "OK" on all windows

---

### STEP 2: Install Oracle Database 21c XE

1. **Download Oracle Database 21c XE** (OracleXE213_Win64.zip)

2. **Extract the ZIP file:**
   - Right-click the downloaded ZIP
   - Select "Extract All"
   - Choose extraction location (e.g., `C:\Temp\OracleXE`)

3. **Run the Installer:**
   - Navigate to extracted folder
   - Double-click `setup.exe`
   - If prompted by User Account Control, click "Yes"

4. **Installation Wizard:**
   - Click "Next" on welcome screen
   - Accept license agreement, click "Next"
   - Choose installation location (default: `C:\app\your-username\product\21c\dbhomeXE`)
   - Click "Next"

5. **Set Database Password:**
   - Enter a strong password (e.g., `Oracle123` - remember this!)
   - Re-enter password to confirm
   - **IMPORTANT:** Write down this password - you'll need it!
   - Click "Next"

6. **Install:**
   - Click "Install"
   - Wait for installation (10-15 minutes)
   - Click "Finish" when complete

7. **Verify Database Installation:**
   - Open Command Prompt as Administrator
   - Type: `sqlplus / as sysdba`
   - If you see `SQL>` prompt, database is installed correctly
   - Type `exit` to quit

---

### STEP 3: Create FMS Database Schema

1. **Open SQL*Plus as SYSDBA:**
   - Press `Win + R`
   - Type: `cmd` and press `Ctrl + Shift + Enter` (Run as Administrator)
   - Type: `sqlplus / as sysdba`

2. **Create FMS User:**
   ```sql
   -- Create the FMS database user
   CREATE USER C##FMS_OWNER IDENTIFIED BY user
   DEFAULT TABLESPACE USERS
   TEMPORARY TABLESPACE TEMP
   QUOTA UNLIMITED ON USERS;

   -- Grant necessary privileges
   GRANT CONNECT, RESOURCE TO C##FMS_OWNER;
   GRANT CREATE SESSION TO C##FMS_OWNER;
   GRANT CREATE TABLE TO C##FMS_OWNER;
   GRANT CREATE VIEW TO C##FMS_OWNER;
   GRANT CREATE SEQUENCE TO C##FMS_OWNER;
   GRANT CREATE PROCEDURE TO C##FMS_OWNER;

   -- Verify user creation
   SELECT username FROM dba_users WHERE username = 'C##FMS_OWNER';

   -- Exit
   EXIT;
   ```

3. **Connect as FMS User:**
   ```sql
   sqlplus C##FMS_OWNER/user@localhost:1521/XE
   ```

4. **Create Database Tables:**

   Copy and paste each table creation script:

   ```sql
   -- ========================================
   -- COMPANIES TABLE
   -- ========================================
   CREATE TABLE companies (
       comp_code VARCHAR2(20) PRIMARY KEY,
       comp_name VARCHAR2(100) NOT NULL,
       address VARCHAR2(200),
       phone VARCHAR2(20),
       email VARCHAR2(100),
       is_active CHAR(1) DEFAULT 'Y' CHECK (is_active IN ('Y', 'N')),
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE
   );

   -- ========================================
   -- USERS TABLE
   -- ========================================
   CREATE TABLE users (
       user_id NUMBER PRIMARY KEY,
       username VARCHAR2(50) UNIQUE NOT NULL,
       password VARCHAR2(100) NOT NULL,
       full_name VARCHAR2(100),
       email VARCHAR2(100),
       role VARCHAR2(20) DEFAULT 'USER',
       is_active CHAR(1) DEFAULT 'Y' CHECK (is_active IN ('Y', 'N')),
       created_date DATE DEFAULT SYSDATE
   );

   CREATE SEQUENCE seq_users START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- USER PERMISSIONS TABLE
   -- ========================================
   CREATE TABLE user_permissions (
       permission_id NUMBER PRIMARY KEY,
       username VARCHAR2(50) NOT NULL,
       permission_name VARCHAR2(100) NOT NULL,
       granted_by VARCHAR2(50),
       granted_date DATE DEFAULT SYSDATE,
       CONSTRAINT fk_user_perm FOREIGN KEY (username) REFERENCES users(username)
   );

   CREATE SEQUENCE seq_user_permissions START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- CUSTOMERS TABLE
   -- ========================================
   CREATE TABLE customers (
       cust_id NUMBER PRIMARY KEY,
       cust_code VARCHAR2(20) NOT NULL,
       cust_name VARCHAR2(100) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       address VARCHAR2(200),
       city VARCHAR2(50),
       phone VARCHAR2(20),
       route VARCHAR2(50),
       outstanding_balance NUMBER(15,2) DEFAULT 0,
       credit_limit NUMBER(15,2) DEFAULT 0,
       tax_percentage NUMBER(5,2) DEFAULT 0,
       is_active CHAR(1) DEFAULT 'Y' CHECK (is_active IN ('Y', 'N')),
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_cust_code UNIQUE (cust_code, comp_code),
       CONSTRAINT fk_cust_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_customers START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- SUPPLIERS TABLE
   -- ========================================
   CREATE TABLE suppliers (
       supplier_id NUMBER PRIMARY KEY,
       supplier_code VARCHAR2(20) NOT NULL,
       supplier_name VARCHAR2(100) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       address VARCHAR2(200),
       city VARCHAR2(50),
       phone VARCHAR2(20),
       contact_person VARCHAR2(100),
       outstanding_balance NUMBER(15,2) DEFAULT 0,
       is_active CHAR(1) DEFAULT 'Y' CHECK (is_active IN ('Y', 'N')),
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_supplier_code UNIQUE (supplier_code, comp_code),
       CONSTRAINT fk_supplier_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_suppliers START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- CATEGORIES TABLE
   -- ========================================
   CREATE TABLE categories (
       category_id NUMBER PRIMARY KEY,
       category_code VARCHAR2(20) NOT NULL,
       category_name VARCHAR2(100) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       description VARCHAR2(200),
       is_active CHAR(1) DEFAULT 'Y' CHECK (is_active IN ('Y', 'N')),
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_category_code UNIQUE (category_code, comp_code),
       CONSTRAINT fk_category_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_categories START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- PRODUCTS TABLE
   -- ========================================
   CREATE TABLE products (
       prod_id NUMBER PRIMARY KEY,
       prod_code VARCHAR2(20) NOT NULL,
       prod_name VARCHAR2(100) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       category_code VARCHAR2(20),
       unit_price NUMBER(15,2) DEFAULT 0,
       current_stock NUMBER(15,2) DEFAULT 0,
       min_stock_level NUMBER(15,2) DEFAULT 0,
       is_active CHAR(1) DEFAULT 'Y' CHECK (is_active IN ('Y', 'N')),
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_prod_code UNIQUE (prod_code, comp_code),
       CONSTRAINT fk_prod_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_products START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- EXPENSE HEADS TABLE
   -- ========================================
   CREATE TABLE expense_heads (
       head_id NUMBER PRIMARY KEY,
       head_code VARCHAR2(20) NOT NULL,
       head_name VARCHAR2(100) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       description VARCHAR2(200),
       is_active CHAR(1) DEFAULT 'Y' CHECK (is_active IN ('Y', 'N')),
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_head_code UNIQUE (head_code, comp_code),
       CONSTRAINT fk_head_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_expense_heads START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- SALES INVOICES TABLE
   -- ========================================
   CREATE TABLE sales_invoices (
       inv_id NUMBER PRIMARY KEY,
       inv_number VARCHAR2(50) NOT NULL,
       inv_date DATE NOT NULL,
       cust_code VARCHAR2(20) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       sub_total NUMBER(15,2) DEFAULT 0,
       discount_amount NUMBER(15,2) DEFAULT 0,
       tax_amount NUMBER(15,2) DEFAULT 0,
       total_amount NUMBER(15,2) DEFAULT 0,
       balance_due NUMBER(15,2) DEFAULT 0,
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_inv_number UNIQUE (inv_number, comp_code),
       CONSTRAINT fk_inv_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_sales_invoices START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- SALES INVOICE ITEMS TABLE
   -- ========================================
   CREATE TABLE sales_invoice_items (
       item_id NUMBER PRIMARY KEY,
       inv_id NUMBER NOT NULL,
       prod_code VARCHAR2(20) NOT NULL,
       quantity NUMBER(15,2) NOT NULL,
       unit_price NUMBER(15,2) NOT NULL,
       discount_percent NUMBER(15,2) DEFAULT 0,
       line_total NUMBER(15,2) NOT NULL,
       CONSTRAINT fk_item_inv FOREIGN KEY (inv_id) REFERENCES sales_invoices(inv_id)
   );

   CREATE SEQUENCE seq_sales_invoice_items START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- PURCHASE INVOICES TABLE
   -- ========================================
   CREATE TABLE purchase_invoices (
       inv_id NUMBER PRIMARY KEY,
       inv_number VARCHAR2(50) NOT NULL,
       supplier_inv_number VARCHAR2(50),
       inv_date DATE NOT NULL,
       supplier_code VARCHAR2(20) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       sub_total NUMBER(15,2) DEFAULT 0,
       discount_amount NUMBER(15,2) DEFAULT 0,
       tax_amount NUMBER(15,2) DEFAULT 0,
       total_amount NUMBER(15,2) DEFAULT 0,
       balance_due NUMBER(15,2) DEFAULT 0,
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_purchase_inv UNIQUE (inv_number, comp_code),
       CONSTRAINT fk_purchase_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_purchase_invoices START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- PURCHASE INVOICE ITEMS TABLE
   -- ========================================
   CREATE TABLE purchase_invoice_items (
       item_id NUMBER PRIMARY KEY,
       inv_id NUMBER NOT NULL,
       prod_code VARCHAR2(20) NOT NULL,
       quantity NUMBER(15,2) NOT NULL,
       unit_price NUMBER(15,2) NOT NULL,
       discount_percent NUMBER(15,2) DEFAULT 0,
       line_total NUMBER(15,2) NOT NULL,
       CONSTRAINT fk_purchase_item_inv FOREIGN KEY (inv_id) REFERENCES purchase_invoices(inv_id)
   );

   CREATE SEQUENCE seq_purchase_invoice_items START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- PAYMENT RECEIPTS TABLE
   -- ========================================
   CREATE TABLE payment_receipts (
       receipt_id NUMBER PRIMARY KEY,
       receipt_number VARCHAR2(50) NOT NULL,
       receipt_date DATE NOT NULL,
       cust_code VARCHAR2(20) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       total_amount NUMBER(15,2) NOT NULL,
       payment_mode VARCHAR2(20) DEFAULT 'CASH',
       reference_no VARCHAR2(50),
       bank_name VARCHAR2(100),
       description VARCHAR2(200),
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_receipt UNIQUE (receipt_number, comp_code),
       CONSTRAINT fk_receipt_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_payment_receipts START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- EXPENSES TABLE
   -- ========================================
   CREATE TABLE expenses (
       expense_id NUMBER PRIMARY KEY,
       head_code VARCHAR2(20) NOT NULL,
       amount NUMBER(15,2) NOT NULL,
       remarks VARCHAR2(200),
       expense_date DATE NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT fk_expense_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_expenses START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- DISCOUNT VOUCHERS TABLE
   -- ========================================
   CREATE TABLE discount_vouchers (
       discount_id NUMBER PRIMARY KEY,
       voucher_number VARCHAR2(50) NOT NULL,
       voucher_date DATE NOT NULL,
       cust_code VARCHAR2(20) NOT NULL,
       comp_code VARCHAR2(20) NOT NULL,
       discount_amount NUMBER(15,2) NOT NULL,
       reason VARCHAR2(200),
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT uk_discount UNIQUE (voucher_number, comp_code),
       CONSTRAINT fk_discount_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_discount_vouchers START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- LOAN TAKEN TABLE
   -- ========================================
   CREATE TABLE loan_taken (
       loan_id NUMBER PRIMARY KEY,
       party_name VARCHAR2(100) NOT NULL,
       amount NUMBER(15,2) NOT NULL,
       loan_date DATE NOT NULL,
       remarks VARCHAR2(200),
       comp_code VARCHAR2(20) NOT NULL,
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT fk_loan_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_loan_taken START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- LOAN RETURN TABLE
   -- ========================================
   CREATE TABLE loan_return (
       return_id NUMBER PRIMARY KEY,
       party_name VARCHAR2(100) NOT NULL,
       amount NUMBER(15,2) NOT NULL,
       return_date DATE NOT NULL,
       remarks VARCHAR2(200),
       comp_code VARCHAR2(20) NOT NULL,
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT fk_return_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_loan_return START WITH 1 INCREMENT BY 1;

   -- ========================================
   -- OPENING CASH BALANCE TABLE
   -- ========================================
   CREATE TABLE opening_cash_balance (
       balance_id NUMBER PRIMARY KEY,
       comp_code VARCHAR2(20) NOT NULL,
       balance_date DATE NOT NULL,
       opening_balance NUMBER(15,2) DEFAULT 0,
       created_by VARCHAR2(50),
       created_date DATE DEFAULT SYSDATE,
       CONSTRAINT fk_balance_comp FOREIGN KEY (comp_code) REFERENCES companies(comp_code)
   );

   CREATE SEQUENCE seq_opening_balance START WITH 1 INCREMENT BY 1;

   -- Commit all changes
   COMMIT;
   ```

5. **Insert Sample Data:**

   ```sql
   -- Insert default admin user
   INSERT INTO users (user_id, username, password, full_name, role, is_active)
   VALUES (seq_users.NEXTVAL, 'admin', 'admin123', 'System Administrator', 'ADMIN', 'Y');

   -- Insert demo company
   INSERT INTO companies (comp_code, comp_name, address, phone, is_active, created_by)
   VALUES ('DEMO', 'Demo Company Ltd', '123 Main Street, City', '0300-1234567', 'Y', 'admin');

   -- Grant all permissions to admin user
   INSERT INTO user_permissions (permission_id, username, permission_name, granted_by)
   SELECT seq_user_permissions.NEXTVAL, 'admin', permission, 'SYSTEM'
   FROM (
       SELECT 'access_customer' AS permission FROM DUAL UNION ALL
       SELECT 'access_supplier' FROM DUAL UNION ALL
       SELECT 'access_company' FROM DUAL UNION ALL
       SELECT 'access_category' FROM DUAL UNION ALL
       SELECT 'access_product' FROM DUAL UNION ALL
       SELECT 'access_expense_head' FROM DUAL UNION ALL
       SELECT 'access_user_management' FROM DUAL UNION ALL
       SELECT 'access_sales_invoice' FROM DUAL UNION ALL
       SELECT 'access_purchase_invoice' FROM DUAL UNION ALL
       SELECT 'access_sales_return' FROM DUAL UNION ALL
       SELECT 'access_cash_receipts' FROM DUAL UNION ALL
       SELECT 'access_supplier_payment' FROM DUAL UNION ALL
       SELECT 'access_expense' FROM DUAL UNION ALL
       SELECT 'access_opening_cash_balance' FROM DUAL UNION ALL
       SELECT 'access_loan_entry' FROM DUAL UNION ALL
       SELECT 'access_discount_vouchers' FROM DUAL UNION ALL
       SELECT 'access_supplier_ledger' FROM DUAL UNION ALL
       SELECT 'access_sales_report' FROM DUAL
   );

   -- Sample customers
   INSERT INTO customers (cust_id, cust_code, cust_name, comp_code, city, phone, route, credit_limit, tax_percentage, is_active, created_by)
   VALUES (seq_customers.NEXTVAL, 'CUST001', 'ABC Trading Company', 'DEMO', 'Karachi', '0321-1234567', 'Route A', 100000, 17, 'Y', 'admin');

   INSERT INTO customers (cust_id, cust_code, cust_name, comp_code, city, phone, route, credit_limit, tax_percentage, is_active, created_by)
   VALUES (seq_customers.NEXTVAL, 'CUST002', 'XYZ Corporation', 'DEMO', 'Lahore', '0322-7654321', 'Route B', 150000, 17, 'Y', 'admin');

   -- Sample category
   INSERT INTO categories (category_id, category_code, category_name, comp_code, is_active, created_by)
   VALUES (seq_categories.NEXTVAL, 'CAT001', 'General Products', 'DEMO', 'Y', 'admin');

   -- Sample products
   INSERT INTO products (prod_id, prod_code, prod_name, comp_code, category_code, unit_price, current_stock, is_active, created_by)
   VALUES (seq_products.NEXTVAL, 'PROD001', 'Product A', 'DEMO', 'CAT001', 500.00, 100, 'Y', 'admin');

   INSERT INTO products (prod_id, prod_code, prod_name, comp_code, category_code, unit_price, current_stock, is_active, created_by)
   VALUES (seq_products.NEXTVAL, 'PROD002', 'Product B', 'DEMO', 'CAT001', 750.00, 50, 'Y', 'admin');

   -- Sample expense head
   INSERT INTO expense_heads (head_id, head_code, head_name, comp_code, is_active, created_by)
   VALUES (seq_expense_heads.NEXTVAL, 'EXP001', 'Office Supplies', 'DEMO', 'Y', 'admin');

   -- Commit all sample data
   COMMIT;

   -- Verify data
   SELECT 'Users' AS table_name, COUNT(*) AS record_count FROM users
   UNION ALL
   SELECT 'Companies', COUNT(*) FROM companies
   UNION ALL
   SELECT 'Customers', COUNT(*) FROM customers
   UNION ALL
   SELECT 'Products', COUNT(*) FROM products;

   EXIT;
   ```

---

## 🚀 Application Setup

### STEP 4: Prepare FMS Application Files

1. **Create FMS Directory:**
   - Create folder: `C:\FMS`
   - Copy all `.java` files from `C:\Users\hp\Downloads\fms_\` to `C:\FMS\`
   - Copy `ojdbc11.jar` to `C:\FMS\`

2. **Verify Files Present:**
   ```
   C:\FMS\
   ├── ojdbc11.jar
   ├── MainWindow.java
   ├── SalesInvoiceForm.java
   ├── PurchaseInvoiceForm.java
   ├── CashReceiptsForm.java
   ├── CustomerForm.java
   ├── ProductForm.java
   ├── CompanyForm.java
   ├── CategoryForm.java
   ├── ExpenseHeadForm.java
   ├── ExpenseForm.java
   ├── DiscountVoucherForm.java
   ├── LoanEntryForm.java
   ├── SupplierForm.java
   ├── UserManagementForm.java
   ├── PermissionManager.java
   ├── StartupDialog.java
   ├── VoucherFilterForm.java
   └── ... (all other .java files)
   ```

3. **Compile All Java Files:**

   Open Command Prompt:
   ```batch
   cd C:\FMS
   javac -cp ojdbc11.jar *.java
   ```

   **If successful:** You'll see `.class` files created for each `.java` file

   **If errors:** Check that JDK is properly installed and JAVA_HOME is set

---

### STEP 5: Create Batch File to Run Application

1. **Create `run_fms.bat` file:**

   Open Notepad and paste:
   ```batch
   @echo off
   title Financial Management System
   cls
   echo ========================================
   echo   Starting Financial Management System
   echo ========================================
   echo.
   cd /d %~dp0
   java -cp ".;ojdbc11.jar" MainWindow
   pause
   ```

   Save as: `C:\FMS\run_fms.bat`

2. **Create Desktop Shortcut (Optional):**
   - Right-click `run_fms.bat`
   - Select "Send to" → "Desktop (create shortcut)"
   - Rename shortcut to "FMS - Financial Management System"
   - Right-click shortcut → Properties
   - Click "Change Icon" (choose an icon)
   - Click "OK"

---

## 🎯 First Time Configuration

### STEP 6: Launch and Configure FMS

1. **Run the Application:**
   - Double-click `run_fms.bat` (or desktop shortcut)
   - Application window should appear

2. **Login with Default Credentials:**
   - **Username:** `admin`
   - **Password:** `admin123`
   - **Company:** Select "DEMO - Demo Company Ltd"
   - Click "Login"

3. **First-Time Setup Checklist:**

   **A. Create Your Company:**
   - Go to: Master Data → Create Company
   - Fill in your company details:
     - Company Code: (e.g., MYCOMP)
     - Company Name: Your Company Name
     - Address, Phone, Email
   - Click Save

   **B. Create Additional Users (Optional):**
   - Go to: Master Data → Manage Users
   - Create users for your staff
   - Assign permissions as needed

   **C. Add Customers:**
   - Go to: Master Data → Create Customer
   - Add your customer details
   - Set credit limits, GST percentages

   **D. Add Products:**
   - Go to: Master Data → Add Category (create categories first)
   - Go to: Master Data → Add Product
   - Add product details with prices

   **E. Set Opening Balances:**
   - Go to: Transactions → Opening Cash Balance
   - Set your starting cash balance

4. **Change Default Admin Password:**
   - Go to: Master Data → Manage Users
   - Select "admin" user
   - Click Edit
   - Change password
   - Save

---

## 🔍 Verify Installation

### Quick Test Checklist

✅ **Database Connection:**
- Open SQL*Plus: `sqlplus C##FMS_OWNER/user@localhost:1521/XE`
- Should connect without errors

✅ **Application Launch:**
- Run `run_fms.bat`
- Login screen appears
- Can login with admin credentials

✅ **Create Test Invoice:**
- Login to FMS
- Go to: Transactions → Sales Invoice
- Select a customer
- Add a product
- Save invoice
- Check if saved successfully

✅ **View Reports:**
- Go to: Reports → Voucher Filter
- Search for the invoice you created
- Click VIEW button
- Print preview should open

---

## 🛠️ Troubleshooting

### Common Issues and Solutions

#### Issue 1: "java is not recognized"
**Solution:**
- JDK not installed or not in PATH
- Reinstall JDK
- Set JAVA_HOME and add to PATH
- Restart computer

#### Issue 2: "ORA-12541: TNS:no listener"
**Solution:**
- Oracle Database service not running
- Press `Win + R`, type `services.msc`
- Find "OracleServiceXE" and "OracleOraDB21Home1TNSListener"
- Right-click → Start
- Set to "Automatic" startup

#### Issue 3: "ORA-01017: invalid username/password"
**Solution:**
- Incorrect database credentials
- Verify: `sqlplus C##FMS_OWNER/user@localhost:1521/XE`
- Reset password if needed:
  ```sql
  sqlplus / as sysdba
  ALTER USER C##FMS_OWNER IDENTIFIED BY user;
  EXIT;
  ```

#### Issue 4: "ClassNotFoundException: oracle.jdbc.OracleDriver"
**Solution:**
- `ojdbc11.jar` not in classpath
- Copy `ojdbc11.jar` to `C:\FMS\`
- Verify compile command includes: `-cp ojdbc11.jar`

#### Issue 5: "Table or view does not exist"
**Solution:**
- Database tables not created
- Re-run table creation scripts from STEP 3
- Verify: `SELECT table_name FROM user_tables;`

#### Issue 6: Application opens then closes immediately
**Solution:**
- Check for compilation errors
- Run from Command Prompt to see error messages
- Ensure all `.java` files are compiled
- Check database connection in MainWindow.java (line 62-64)

---

## 📞 Support and Contact

### Database Connection Settings

If you need to modify database connection:

**File:** `MainWindow.java` (around line 62)
```java
String url = "jdbc:oracle:thin:@localhost:1521:XE";
String username = "C##FMS_OWNER";
String password = "user";
```

### Oracle Database Connection Format
```
jdbc:oracle:thin:@[HOST]:[PORT]:[SID]
```

**Default XE Settings:**
- **Host:** localhost
- **Port:** 1521
- **SID:** XE
- **Username:** C##FMS_OWNER
- **Password:** user

---

## 📚 Additional Resources

### Oracle Documentation
- **Oracle Database XE:** https://docs.oracle.com/en/database/oracle/oracle-database/21/xeinw/
- **SQL*Plus User Guide:** https://docs.oracle.com/en/database/oracle/oracle-database/21/sqpug/
- **JDBC Developer Guide:** https://docs.oracle.com/en/database/oracle/oracle-database/21/jjdbc/

### Java Documentation
- **Java SE Documentation:** https://docs.oracle.com/en/java/javase/17/
- **Java Swing Tutorial:** https://docs.oracle.com/javase/tutorial/uiswing/

---

## 🔄 Backup and Restore

### Backup Database
```batch
:: Create backup directory
mkdir C:\FMS_Backups

:: Export database
exp C##FMS_OWNER/user@localhost:1521/XE file=C:\FMS_Backups\fms_backup_%date:~-4,4%%date:~-10,2%%date:~-7,2%.dmp log=C:\FMS_Backups\export.log
```

### Restore Database
```batch
:: Import database
imp C##FMS_OWNER/user@localhost:1521/XE file=C:\FMS_Backups\fms_backup.dmp log=C:\FMS_Backups\import.log full=y
```

---

## ✅ Installation Complete!

Your FMS system is now ready to use.

**Default Login:**
- Username: `admin`
- Password: `admin123`

**Next Steps:**
1. Change admin password
2. Create your company
3. Add your data (customers, products, etc.)
4. Start processing transactions

---

**Document Version:** 1.0
**Last Updated:** 2025
**For:** Financial Management System (FMS)
