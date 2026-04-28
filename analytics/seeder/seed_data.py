import psycopg2
import bcrypt
import logging
import random
import base64
from faker import Faker
from dotenv import load_dotenv
from datetime import date, timedelta
import os
from pathlib import Path

# ─── Load .env from repo root (two levels up from analytics/seeder/) ─
load_dotenv(dotenv_path=Path(__file__).resolve().parents[2] / ".env")

# ─── Logging Setup ───────────────────────────────────────────
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s"
)
logger = logging.getLogger(__name__)


class DataSeeder:
    """
    OOP-based data seeder for the Multi-State Tax application.
    Generates and inserts realistic test data into PostgreSQL.
    """

    STATES = ["CA", "NY", "MA", "NJ", "CT"]
    FILING_STATUSES = ["SINGLE", "MARRIED_FILING_JOINTLY"]
    WORK_TYPES = ["REMOTE", "ON_SITE", "HYBRID"]
    TAX_YEAR = 2024
    NUM_USERS = 10

    # ─── Init ─────────────────────────────────────────────────
    def __init__(self):
        self.conn = None
        self.cursor = None
        self.fake = Faker()
        self.user_count = 0
        self.profile_count = 0
        self.entry_count = 0
        logger.info("DataSeeder initialized")

    # ─── Connect ──────────────────────────────────────────────
    def connect(self):
        """Establish connection to PostgreSQL using .env credentials."""
        try:
            self.conn = psycopg2.connect(
                host=os.getenv("DB_HOST"),
                port=os.getenv("DB_PORT"),
                dbname=os.getenv("DB_NAME"),
                user=os.getenv("DB_USER"),
                password=os.getenv("DB_PASSWORD")
            )
            self.conn.autocommit = False
            self.cursor = self.conn.cursor()
            logger.info("Connected to PostgreSQL successfully")
        except Exception as e:
            logger.error(f"Database connection failed: {e}")
            raise

    # ─── Private: Generate User Data ──────────────────────────
    def _generate_user(self):
        """Generate a single fake user's data."""
        password = "Test@1234"
        hashed = bcrypt.hashpw(
            password.encode("utf-8"),
            bcrypt.gensalt()
        ).decode("utf-8")

        ssn_raw = self.fake.ssn()
        ssn_encrypted = base64.b64encode(
            ssn_raw.encode("utf-8")
        ).decode("utf-8")

        return {
            "email": self.fake.unique.email(),
            "password_hash": hashed,
            "first_name": self.fake.first_name(),
            "last_name": self.fake.last_name(),
            "ssn_encrypted": ssn_encrypted,
        }

    # ─── Private: Generate Work Entries ───────────────────────
    def _generate_work_entries(self, profile_id):
        """
        Generate non-overlapping work day entries for last 6 months.
        Splits the total date range into sequential chunks per state.
        """
        entries = []

        # Last 6 months date range
        end_date = date.today()
        start_date = end_date - timedelta(days=180)
        total_days = (end_date - start_date).days

        # Pick 3-5 random states
        num_states = random.randint(3, 5)
        chosen_states = random.sample(self.STATES, num_states)

        # Split total days equally across states
        days_per_state = total_days // num_states
        current_start = start_date

        for state in chosen_states:
            current_end = current_start + timedelta(days=days_per_state - 1)

            # Make sure we don't go past today
            if current_end > end_date:
                current_end = end_date

            entries.append({
                "profile_id": profile_id,
                "state_code": state,
                "start_date": current_start,
                "end_date": current_end,
                "income": round(random.uniform(50, 500), 2),
                "work_type": random.choice(self.WORK_TYPES)
            })

            # Next state starts day after current ends
            current_start = current_end + timedelta(days=1)

            # Safety check
            if current_start > end_date:
                break

        return entries

    # ─── Seed Users ───────────────────────────────────────────
    def seed_users(self):
        """Insert fake users and their tax profiles into DB."""
        logger.info(f"Seeding {self.NUM_USERS} users...")

        for _ in range(self.NUM_USERS):
            user = self._generate_user()

            # INSERT into users
            self.cursor.execute("""
                INSERT INTO users (
                    email, password_hash, first_name,
                    last_name, ssn_encrypted
                )
                VALUES (%s, %s, %s, %s, %s)
                RETURNING user_id
            """, (
                user["email"],
                user["password_hash"],
                user["first_name"],
                user["last_name"],
                user["ssn_encrypted"]
            ))

            user_id = self.cursor.fetchone()[0]
            self.user_count += 1

            # INSERT into tax_profiles
            self.cursor.execute("""
                INSERT INTO tax_profiles (
                    user_id, home_state_code, tax_year,
                    dependent_count, filing_status
                )
                VALUES (%s, %s, %s, %s, %s)
                RETURNING profile_id
            """, (
                user_id,
                random.choice(self.STATES),
                self.TAX_YEAR,
                random.randint(0, 3),
                random.choice(self.FILING_STATUSES)
            ))

            profile_id = self.cursor.fetchone()[0]
            self.profile_count += 1

            # Now seed work entries for this profile
            self.seed_work_entries(profile_id)

        logger.info(f"Users seeded: {self.user_count}")
        logger.info(f"Tax profiles seeded: {self.profile_count}")

    # ─── Seed Work Entries ────────────────────────────────────
    def seed_work_entries(self, profile_id):
        """Insert work day entries for a given profile."""
        entries = self._generate_work_entries(profile_id)

        for entry in entries:
            self.cursor.execute("""
                INSERT INTO work_day_entries (
                    profile_id, state_code, start_date,
                    end_date, income, work_type
                )
                VALUES (%s, %s, %s, %s, %s, %s)
            """, (
                entry["profile_id"],
                entry["state_code"],
                entry["start_date"],
                entry["end_date"],
                entry["income"],
                entry["work_type"]
            ))
            self.entry_count += 1

    # ─── Log Summary ──────────────────────────────────────────
    def log_summary(self):
        """Print final insertion counts."""
        logger.info("=" * 45)
        logger.info("SEEDING COMPLETE — SUMMARY")
        logger.info("=" * 45)
        logger.info(f"Users inserted        : {self.user_count}")
        logger.info(f"Tax profiles inserted : {self.profile_count}")
        logger.info(f"Work entries inserted : {self.entry_count}")
        logger.info("=" * 45)

    # ─── Run ──────────────────────────────────────────────────
    def run(self):
        """Main orchestrator — connects, seeds, commits or rolls back."""
        try:
            self.connect()
            self.seed_users()
            self.conn.commit()
            logger.info("Transaction committed successfully ✅")
            self.log_summary()

        except Exception as e:
            if self.conn:
                self.conn.rollback()
                logger.error(f"Transaction rolled back due to: {e}")
            raise

        finally:
            if self.cursor:
                self.cursor.close()
            if self.conn:
                self.conn.close()
                logger.info("Database connection closed")


# ─── Entry Point ──────────────────────────────────────────────
if __name__ == "__main__":
    seeder = DataSeeder()
    seeder.run()