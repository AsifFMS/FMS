═══════════════════════════════════════════════════════════════════════════════
                    FINANCIAL MANAGEMENT SYSTEM (FMS)
                           Version 1.0 - 2025
═══════════════════════════════════════════════════════════════════════════════

WELCOME TO FMS!

This is a complete Financial Management System built with Java and Oracle Database.
Perfect for small to medium businesses to manage sales, purchases, inventory,
customers, and financial transactions.


QUICK START
═══════════════════════════════════════════════════════════════════════════════

1. Read: INSTALLATION_GUIDE.md (Complete step-by-step instructions)
2. Follow: QUICK_SETUP_CHECKLIST.txt (Quick reference)
3. Run: run_fms.bat (After installation)


WHAT'S INCLUDED
═══════════════════════════════════════════════════════════════════════════════

✓ Complete Java source code
✓ Oracle JDBC driver (ojdbc11.jar)
✓ Installation guide
✓ Quick setup checklist
✓ Sample database scripts
✓ User manual references


SYSTEM FEATURES
═══════════════════════════════════════════════════════════════════════════════

MASTER DATA MANAGEMENT
• Company Management
• Customer Management (with dynamic search)
• Supplier Management
• Product & Category Management
• User Management & Permissions
• Expense Head Management

TRANSACTION PROCESSING
• Sales Invoices (with searchable customer dropdown)
• Purchase Invoices
• Cash Receipts
• Supplier Payments
• Expense Recording
• Discount Vouchers
• Loan Management
• Sales Returns

REPORTS & ANALYTICS
• Voucher Filter (all transaction types)
• Customer Ledger
• Supplier Ledger
• Accounts Receivable
• Stock Reports
• Sales Reports
• Cash Balance Sheet
• Print Preview & Printing for all documents

SPECIAL FEATURES
• Dynamic customer search (alphabetical)
• Editable rate field in invoices
• Automatic GST calculation
• Credit limit checking
• Stock management
• Multi-company support
• Role-based access control
• Print preview for all vouchers


SYSTEM REQUIREMENTS
═══════════════════════════════════════════════════════════════════════════════

Operating System: Windows 10 or later (64-bit)
RAM:              4 GB minimum (8 GB recommended)
Storage:          10 GB free space
Display:          1366x768 minimum resolution


REQUIRED SOFTWARE
═══════════════════════════════════════════════════════════════════════════════

1. Java Development Kit (JDK) 17 or later
   Download: https://www.oracle.com/java/technologies/downloads/#java17

2. Oracle Database 21c Express Edition (XE)
   Download: https://www.oracle.com/database/technologies/xe-downloads.html

3. Oracle JDBC Driver (Included: ojdbc11.jar)


INSTALLATION TIME
═══════════════════════════════════════════════════════════════════════════════

Total Time: 45-70 minutes

Breakdown:
• JDK Installation:        5-10 minutes
• Oracle DB Installation:  15-20 minutes
• Database Setup:          10-15 minutes
• Application Setup:       5-10 minutes
• First Configuration:     10-15 minutes


DEFAULT LOGIN
═══════════════════════════════════════════════════════════════════════════════

After installation, login with:

Username: admin
Password: admin123
Company:  DEMO - Demo Company Ltd

⚠️ IMPORTANT: Change the admin password after first login!


QUICK SETUP STEPS
═══════════════════════════════════════════════════════════════════════════════

1. Install JDK 17
2. Install Oracle Database 21c XE
3. Create database user (C##FMS_OWNER)
4. Run table creation scripts
5. Copy FMS files to C:\FMS
6. Compile Java files
7. Run the application


DATABASE CONNECTION
═══════════════════════════════════════════════════════════════════════════════

Host:     localhost
Port:     1521
SID:      XE
Username: C##FMS_OWNER
Password: user

Connection String:
jdbc:oracle:thin:@localhost:1521:XE


FILE STRUCTURE
═══════════════════════════════════════════════════════════════════════════════

Recommended setup:

C:\FMS\
├── ojdbc11.jar                    (JDBC Driver)
├── run_fms.bat                    (Launch script)
├── MainWindow.java/.class         (Main application)
├── StartupDialog.java/.class      (Login screen)
├── SalesInvoiceForm.java/.class   (Sales invoices)
├── PurchaseInvoiceForm.java/.class (Purchase invoices)
├── CustomerForm.java/.class       (Customer management)
├── ProductForm.java/.class        (Product management)
├── VoucherFilterForm.java/.class  (Transaction filter)
└── ... (all other Java files)


GETTING STARTED
═══════════════════════════════════════════════════════════════════════════════

STEP 1: Install Software
→ See: INSTALLATION_GUIDE.md (STEP 1 & 2)

STEP 2: Setup Database
→ See: INSTALLATION_GUIDE.md (STEP 3)

STEP 3: Setup Application
→ See: INSTALLATION_GUIDE.md (STEP 4 & 5)

STEP 4: First Run
→ Double-click run_fms.bat
→ Login with default credentials
→ Start using the system!


COMMON TASKS
═══════════════════════════════════════════════════════════════════════════════

Create a Sales Invoice:
1. Transactions → Sales Invoice
2. Search and select customer (type to filter)
3. Add products
4. Adjust rate if needed
5. Save invoice

View All Transactions:
1. Reports → Voucher Filter
2. Select date range
3. Choose voucher type (or "All")
4. Click SEARCH
5. Click VIEW to see details

Create a Customer:
1. Master Data → Create Customer
2. Fill customer details
3. Set credit limit and GST%
4. Save

Manage Users:
1. Master Data → Manage Users
2. Create new user
3. Assign permissions
4. Save


KEYBOARD SHORTCUTS
═══════════════════════════════════════════════════════════════════════════════

Sales Invoice:
• Alt+S - Save Invoice
• Alt+C - Clear Form
• Alt+P - Print Invoice
• Alt+V - Print Preview
• Alt+L - Load Invoice
• Alt+X - Close

General Navigation:
• Enter - Move to next field / Select item
• Esc - Close dialog
• Tab - Navigate forward
• Shift+Tab - Navigate backward


BACKUP & RESTORE
═══════════════════════════════════════════════════════════════════════════════

Backup Database:
> exp C##FMS_OWNER/user@localhost:1521/XE file=C:\backup\fms.dmp

Restore Database:
> imp C##FMS_OWNER/user@localhost:1521/XE file=C:\backup\fms.dmp full=y

⚠️ Create regular backups to prevent data loss!


TROUBLESHOOTING
═══════════════════════════════════════════════════════════════════════════════

Problem: Application won't start
Solution:
• Check Oracle services are running (services.msc)
• Verify Java is installed (java -version)
• Check database connection in MainWindow.java

Problem: "Table not found" errors
Solution:
• Run table creation scripts from INSTALLATION_GUIDE.md
• Verify in SQL*Plus: SELECT table_name FROM user_tables;

Problem: Login fails
Solution:
• Verify default credentials (admin/admin123)
• Check DEMO company exists
• Verify database connection

For more solutions, see INSTALLATION_GUIDE.md - Troubleshooting section


SECURITY BEST PRACTICES
═══════════════════════════════════════════════════════════════════════════════

✓ Change default admin password immediately
✓ Use strong passwords for all users
✓ Regularly backup database
✓ Create user accounts with minimal required permissions
✓ Don't share database passwords
✓ Keep software updated
✓ Restrict physical access to server


SUPPORT & DOCUMENTATION
═══════════════════════════════════════════════════════════════════════════════

Installation Guide:  INSTALLATION_GUIDE.md
Quick Checklist:     QUICK_SETUP_CHECKLIST.txt
This File:           README.txt


SAMPLE DATA
═══════════════════════════════════════════════════════════════════════════════

The installation includes sample data:

• 1 Admin User (admin/admin123)
• 1 Demo Company (DEMO)
• 2 Sample Customers
• 1 Product Category
• 2 Sample Products
• 1 Expense Head

You can use this to test the system before adding your own data.


VERSION HISTORY
═══════════════════════════════════════════════════════════════════════════════

Version 1.0 (2025)
• Initial release
• Complete financial management features
• Dynamic customer search
• Editable rate fields
• Voucher filter with print preview
• Multi-company support
• User permission management


SYSTEM ARCHITECTURE
═══════════════════════════════════════════════════════════════════════════════

Frontend:  Java Swing (Desktop GUI)
Backend:   Oracle Database 21c XE
Language:  Java 17
Database:  Oracle SQL
Driver:    JDBC (ojdbc11.jar)


DATABASE TABLES
═══════════════════════════════════════════════════════════════════════════════

Master Data:
• companies
• users
• user_permissions
• customers
• suppliers
• categories
• products
• expense_heads

Transactions:
• sales_invoices
• sales_invoice_items
• purchase_invoices
• purchase_invoice_items
• payment_receipts
• expenses
• discount_vouchers
• loan_taken
• loan_return
• opening_cash_balance


FEATURES BY MODULE
═══════════════════════════════════════════════════════════════════════════════

SALES MODULE
✓ Create sales invoices
✓ Dynamic customer search (type to filter)
✓ Automatic GST calculation
✓ Credit limit checking
✓ Stock deduction
✓ Print invoices
✓ Sales returns

PURCHASE MODULE
✓ Create purchase invoices
✓ Supplier management
✓ Stock addition
✓ Print invoices
✓ Supplier payments

INVENTORY MODULE
✓ Product management
✓ Category management
✓ Stock tracking
✓ Stock reports
✓ Low stock alerts

FINANCIAL MODULE
✓ Cash receipts
✓ Expense tracking
✓ Discount vouchers
✓ Loan management
✓ Opening balances
✓ Cash balance sheet

REPORTS MODULE
✓ Customer ledger
✓ Supplier ledger
✓ Accounts receivable
✓ Sales reports
✓ Stock reports
✓ Voucher filter (all types)
✓ Print preview for all


IMPORTANT NOTES
═══════════════════════════════════════════════════════════════════════════════

⚠️ Always backup before major changes
⚠️ Test on sample data first
⚠️ Keep Oracle Database service running
⚠️ Don't modify core database tables directly
⚠️ Use the application interfaces for all transactions
⚠️ Regular maintenance: Review logs, clear old data, optimize


NEXT STEPS AFTER INSTALLATION
═══════════════════════════════════════════════════════════════════════════════

1. Login with admin credentials
2. Change admin password
3. Create your company
4. Add users for your staff
5. Create categories
6. Add your products
7. Add your customers
8. Set opening balances
9. Start processing transactions
10. Generate reports


MAINTENANCE SCHEDULE
═══════════════════════════════════════════════════════════════════════════════

Daily:
• Backup database (recommended)
• Verify transactions

Weekly:
• Review user access logs
• Check stock levels
• Review pending payments

Monthly:
• Generate financial reports
• Reconcile accounts
• Archive old data
• Update passwords


PERFORMANCE TIPS
═══════════════════════════════════════════════════════════════════════════════

✓ Keep database service running
✓ Regular database maintenance
✓ Archive old transactions
✓ Optimize Oracle Database periodically
✓ Close unused windows in application
✓ Use voucher filter for specific searches


LICENSE & COPYRIGHT
═══════════════════════════════════════════════════════════════════════════════

Financial Management System (FMS)
Copyright © 2025

All rights reserved.


DISCLAIMER
═══════════════════════════════════════════════════════════════════════════════

This software is provided "as is" without warranty of any kind.
Always backup your data regularly.
Test thoroughly before using in production.


═══════════════════════════════════════════════════════════════════════════════
                          THANK YOU FOR USING FMS!
═══════════════════════════════════════════════════════════════════════════════

For installation help:    See INSTALLATION_GUIDE.md
For quick reference:      See QUICK_SETUP_CHECKLIST.txt
For support:              Refer to documentation

Version: 1.0
Last Updated: 2025
