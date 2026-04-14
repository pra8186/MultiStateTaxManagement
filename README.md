# 🧾 Multi-State Tax — Data Seeder

> **SCRUM-167** | Sprint 1 | AI Native Team 4  
> **Category:** Python / Database Integration  
> **Points:** Python /5 + DB /3 = /8

---

## 📋 Overview

This script is an OOP-based data seeder for the **Multi-State Tax Calculator** application.  
It generates realistic test data and inserts it into a PostgreSQL database — so the entire team has meaningful data to build and test features against.

---

## 🛠️ Tech Stack

| Tool | Purpose |
|---|---|
| Python 3.11 | Core language |
| psycopg2-binary | PostgreSQL connection |
| Faker | Realistic name/email/SSN generation |
| bcrypt | Password hashing |
| python-dotenv | Secure credential loading from `.env` |
| PostgreSQL 16 | Database |

---

## 📁 Project Structure

```
multistate-tax-seeder/
  │
  ├── seeder/
  │     └── seed_data.py       ← DataSeeder class (main script)
  │
  ├── .env                     ← DB credentials (never commit!)
  ├── .gitignore               ← ignores .env, venv, __pycache__
  ├── requirements.txt         ← Python dependencies
  └── README.md                ← this file
```

---

## ⚙️ Setup & Installation

### 1. Clone / open the project
```bash
cd ~/Desktop/multistate-tax-seeder
```

### 2. Create virtual environment (Python 3.11)
```bash
python3.11 -m venv venv
source venv/bin/activate
```

### 3. Install dependencies
```bash
pip install -r requirements.txt
```

### 4. Configure `.env`
```env
DB_HOST=localhost
DB_PORT=5432
DB_NAME=multistate_tax
DB_USER=tax_admin
DB_PASSWORD=tax@1234
```

### 5. Create PostgreSQL database & tables
```bash
psql postgres
```
```sql
CREATE DATABASE multistate_tax;
CREATE USER tax_admin WITH PASSWORD 'tax@1234';
GRANT ALL PRIVILEGES ON DATABASE multistate_tax TO tax_admin;
\q
```
```bash
psql -d multistate_tax
```
```sql
GRANT ALL ON SCHEMA public TO tax_admin;
\q
```
```bash
psql -U tax_admin -d multistate_tax
```
```sql
CREATE TABLE users (
    user_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    ssn_encrypted VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE tax_profiles (
    profile_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(user_id),
    home_state_code CHAR(2) NOT NULL,
    tax_year INT NOT NULL,
    dependent_count INT DEFAULT 0,
    filing_status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id, tax_year)
);

CREATE TABLE work_day_entries (
    entry_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id UUID NOT NULL REFERENCES tax_profiles(profile_id),
    state_code CHAR(2) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    income DECIMAL(10,2) NOT NULL,
    work_type VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

---

## 🚀 Running the Seeder

```bash
python seeder/seed_data.py
```

---

## ✅ Sample Output Log

```
2026-04-14 11:45:11,657 [INFO] DataSeeder initialized
2026-04-14 11:45:11,694 [INFO] Connected to PostgreSQL successfully
2026-04-14 11:45:11,694 [INFO] Seeding 10 users...
2026-04-14 11:45:13,405 [INFO] Users seeded: 10
2026-04-14 11:45:13,405 [INFO] Tax profiles seeded: 10
2026-04-14 11:45:13,407 [INFO] Transaction committed successfully ✅
2026-04-14 11:45:13,407 [INFO] =============================================
2026-04-14 11:45:13,407 [INFO] SEEDING COMPLETE — SUMMARY
2026-04-14 11:45:13,407 [INFO] =============================================
2026-04-14 11:45:13,407 [INFO] Users inserted        : 10
2026-04-14 11:45:13,407 [INFO] Tax profiles inserted : 10
2026-04-14 11:45:13,407 [INFO] Work entries inserted : 39
2026-04-14 11:45:13,407 [INFO] =============================================
2026-04-14 11:45:13,407 [INFO] Database connection closed
```

---

## 🗄️ Database Tables & Sample Data

### Table 1 — `users`
> Stores basic identity information for each registered user.

| user_id | first_name | last_name | email |
|---|---|---|---|
| f4bb7130-99be-4640-a115-7d165ed2acc8 | Johnny | Smith | ssloan@example.org |
| 83e8dc66-fdf3-4d1b-85b2-7f199d3edf4d | Amanda | Myers | erinleonard@example.org |
| 712fdf0d-7817-4fc3-9db7-d11a161fee47 | Cody | Williams | kmiranda@example.org |
| 617405b3-e128-4753-9d41-d29d85e0643b | Matthew | Estrada | johnbrown@example.net |
| 62bf6642-e4ca-4935-be5a-c6fcef782502 | Brittany | Costa | amyfarrell@example.net |
| 146d695b-f0f9-4f29-9443-beccb4be3a75 | Joseph | Mcfarland | williamthompson@example.com |
| b2a025eb-5e77-4ec5-938c-268c7a07b300 | Paul | Li | brittanytran@example.org |
| 7d022d4b-1e8f-46ae-96e7-e2c62088147d | Roy | Chavez | jesus67@example.org |
| c6fb4000-7fac-41a1-bbe0-24d08bd814c9 | Traci | Reyes | jenkinstammy@example.com |
| 86202065-c1d0-4ed1-9403-a36f05fb5c16 | Linda | Perkins | cindysmith@example.net |

> 🔐 `password_hash` — bcrypt hashed (not shown)  
> 🔐 `ssn_encrypted` — base64 encoded (not shown)

---

### Table 2 — `tax_profiles`
> Stores each user's tax configuration for the year — home state, filing status, and dependents.

| profile_id (short) | first_name | home_state | filing_status | dependents |
|---|---|---|---|---|
| 3435c704... | Johnny Smith | MA | MARRIED_FILING_JOINTLY | 1 |
| 461d85fd... | Amanda Myers | MA | SINGLE | 1 |
| 284e1405... | Cody Williams | NY | MARRIED_FILING_JOINTLY | 0 |
| 0cc6d8c0... | Matthew Estrada | CA | MARRIED_FILING_JOINTLY | 0 |
| 5ff5648b... | Brittany Costa | NJ | SINGLE | 1 |
| 44c20f11... | Joseph Mcfarland | NJ | SINGLE | 1 |
| 3944c986... | Paul Li | NY | SINGLE | 0 |
| 2e6580e6... | Roy Chavez | NY | SINGLE | 1 |
| d4427d75... | Traci Reyes | NJ | MARRIED_FILING_JOINTLY | 2 |
| 2d7c23b7... | Linda Perkins | MA | MARRIED_FILING_JOINTLY | 1 |

---

### Table 3 — `work_day_entries`
> Stores non-overlapping work periods per user across multiple states. This is the core input for tax calculation.

| profile_id (short) | state | start_date | end_date | income/day | work_type |
|---|---|---|---|---|---|
| 3435c704... | MA | 2025-10-16 | 2025-12-14 | $71.61 | ON_SITE |
| 3435c704... | NJ | 2025-12-15 | 2026-02-12 | $450.97 | HYBRID |
| 3435c704... | CT | 2026-02-13 | 2026-04-13 | $74.20 | REMOTE |
| 461d85fd... | NJ | 2025-10-16 | 2025-11-29 | $358.11 | HYBRID |
| 461d85fd... | MA | 2025-11-30 | 2026-01-13 | $341.85 | REMOTE |
| 461d85fd... | CA | 2026-01-14 | 2026-02-27 | $167.45 | ON_SITE |
| 461d85fd... | NY | 2026-02-28 | 2026-04-13 | $229.18 | ON_SITE |
| 284e1405... | NY | 2025-10-16 | 2025-12-14 | $129.15 | ON_SITE |
| 284e1405... | MA | 2025-12-15 | 2026-02-12 | $447.34 | HYBRID |
| 284e1405... | CA | 2026-02-13 | 2026-04-13 | $472.58 | REMOTE |
| 0cc6d8c0... | CA | 2025-10-16 | 2025-11-29 | $268.90 | REMOTE |
| 0cc6d8c0... | CT | 2025-11-30 | 2026-01-13 | $71.67 | ON_SITE |
| 0cc6d8c0... | NJ | 2026-01-14 | 2026-02-27 | $442.69 | HYBRID |
| 0cc6d8c0... | NY | 2026-02-28 | 2026-04-13 | $211.92 | HYBRID |
| 5ff5648b... | MA | 2025-10-16 | 2025-11-20 | $243.24 | HYBRID |
| 5ff5648b... | CA | 2025-11-21 | 2025-12-26 | $314.71 | HYBRID |
| 5ff5648b... | NY | 2025-12-27 | 2026-01-31 | $259.73 | REMOTE |
| 5ff5648b... | NJ | 2026-02-01 | 2026-03-08 | $190.48 | HYBRID |
| 5ff5648b... | CT | 2026-03-09 | 2026-04-13 | $227.08 | REMOTE |
| 44c20f11... | NJ | 2025-10-16 | 2025-11-29 | $156.79 | ON_SITE |
| 44c20f11... | MA | 2025-11-30 | 2026-01-13 | $285.05 | REMOTE |
| 44c20f11... | CA | 2026-01-14 | 2026-02-27 | $177.07 | ON_SITE |
| 44c20f11... | CT | 2026-02-28 | 2026-04-13 | $281.93 | ON_SITE |
| 3944c986... | MA | 2025-10-16 | 2025-11-29 | $103.57 | REMOTE |
| 3944c986... | NJ | 2025-11-30 | 2026-01-13 | $354.66 | ON_SITE |
| 3944c986... | CA | 2026-01-14 | 2026-02-27 | $318.24 | ON_SITE |
| 3944c986... | CT | 2026-02-28 | 2026-04-13 | $425.12 | HYBRID |
| 2e6580e6... | MA | 2025-10-16 | 2025-11-29 | $53.60 | ON_SITE |
| 2e6580e6... | NY | 2025-11-30 | 2026-01-13 | $400.46 | REMOTE |
| 2e6580e6... | CT | 2026-01-14 | 2026-02-27 | $75.12 | HYBRID |
| 2e6580e6... | CA | 2026-02-28 | 2026-04-13 | $113.87 | ON_SITE |
| d4427d75... | NY | 2025-10-16 | 2025-11-20 | $380.17 | REMOTE |
| d4427d75... | CA | 2025-11-21 | 2025-12-26 | $256.27 | HYBRID |
| d4427d75... | MA | 2025-12-27 | 2026-01-31 | $231.02 | ON_SITE |
| d4427d75... | NJ | 2026-02-01 | 2026-03-08 | $96.72 | HYBRID |
| d4427d75... | CT | 2026-03-09 | 2026-04-13 | $153.53 | ON_SITE |
| 2d7c23b7... | MA | 2025-10-16 | 2025-12-14 | $155.98 | HYBRID |
| 2d7c23b7... | CT | 2025-12-15 | 2026-02-12 | $418.30 | REMOTE |
| 2d7c23b7... | NY | 2026-02-13 | 2026-04-13 | $450.98 | HYBRID |

---

## 📊 Final Count Summary

| Table | Records Inserted |
|---|---|
| `users` | 10 |
| `tax_profiles` | 10 |
| `work_day_entries` | 39 |
| **Total** | **59** |

---

## 🏗️ DataSeeder Class Structure

```
DataSeeder
  │
  ├── __init__()                  → setup counters, Faker, connection vars
  ├── connect()                   → psycopg2 connect via .env
  ├── _generate_user()            → private: Faker name/email/SSN + bcrypt
  ├── _generate_work_entries()    → private: non-overlapping date chunks
  ├── seed_users()                → INSERT into users + tax_profiles
  ├── seed_work_entries()         → INSERT into work_day_entries
  ├── log_summary()               → print insertion counts
  └── run()                       → orchestrate with try/commit/rollback
```

---

## 🔐 Security Decisions

| Field | How Stored | Why |
|---|---|---|
| Password | bcrypt hash | Industry standard — never plain text |
| SSN | base64 encoded | Simulates encryption for test data |
| DB credentials | `.env` file | Never hardcoded in source code |

---

## 📌 Definition of Done

- [x] Script connects to PostgreSQL
- [x] Data inserted in `users` table
- [x] Data inserted in `tax_profiles` table
- [x] Data inserted in `work_day_entries` table
- [x] Realistic data generated (Faker names, valid states, sequential dates)
- [x] No errors on run
- [x] Log shows insertion counts
- [x] Transaction handling (commit on success, rollback on failure)
- [x] OOP class structure used

---

*Generated as part of SCRUM-167 | AI Native Team 4 — Multi State Tax Capstone Project*