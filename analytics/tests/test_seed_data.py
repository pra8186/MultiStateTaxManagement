import pytest
from unittest.mock import MagicMock, patch
from datetime import date
from seeder.seed_data import DataSeeder


@pytest.fixture
def seeder():
    return DataSeeder()


class TestInit:
    def test_initial_counts_are_zero(self, seeder):
        assert seeder.user_count == 0
        assert seeder.profile_count == 0
        assert seeder.entry_count == 0

    def test_connection_is_none_at_start(self, seeder):
        assert seeder.conn is None
        assert seeder.cursor is None

    def test_states_list_is_correct(self, seeder):
        assert set(seeder.STATES) == {"CA", "NY", "MA", "NJ", "CT"}

    def test_faker_is_initialized(self, seeder):
        assert seeder.fake is not None


class TestGenerateUser:
    def test_user_has_all_required_fields(self, seeder):
        user = seeder._generate_user()
        assert "email" in user
        assert "password_hash" in user
        assert "first_name" in user
        assert "last_name" in user
        assert "ssn_encrypted" in user

    def test_email_is_valid_format(self, seeder):
        user = seeder._generate_user()
        assert "@" in user["email"]

    def test_password_is_hashed(self, seeder):
        user = seeder._generate_user()
        assert user["password_hash"].startswith("$2b$")

    def test_password_is_not_plain_text(self, seeder):
        user = seeder._generate_user()
        assert user["password_hash"] != "Test@1234"

    def test_ssn_is_base64_encoded(self, seeder):
        import base64
        user = seeder._generate_user()
        try:
            decoded = base64.b64decode(user["ssn_encrypted"])
            assert len(decoded) > 0
        except Exception:
            pytest.fail("SSN is not valid base64!")

    def test_two_users_have_unique_emails(self, seeder):
        user1 = seeder._generate_user()
        user2 = seeder._generate_user()
        assert user1["email"] != user2["email"]


class TestGenerateWorkEntries:
    def test_returns_list(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        assert isinstance(entries, list)

    def test_entry_count_between_3_and_5(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        assert 3 <= len(entries) <= 5

    def test_each_entry_has_required_fields(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        for entry in entries:
            assert "profile_id" in entry
            assert "state_code" in entry
            assert "start_date" in entry
            assert "end_date" in entry
            assert "income" in entry
            assert "work_type" in entry

    def test_state_codes_are_valid(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        for entry in entries:
            assert entry["state_code"] in seeder.STATES

    def test_income_within_range(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        for entry in entries:
            assert 50 <= entry["income"] <= 500

    def test_work_type_is_valid(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        for entry in entries:
            assert entry["work_type"] in ["REMOTE", "ON_SITE", "HYBRID"]

    def test_dates_are_not_overlapping(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        for i in range(len(entries) - 1):
            assert entries[i]["end_date"] < entries[i + 1]["start_date"]

    def test_start_date_before_end_date(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        for entry in entries:
            assert entry["start_date"] < entry["end_date"]

    def test_no_duplicate_states(self, seeder):
        entries = seeder._generate_work_entries("fake-profile-id")
        states = [e["state_code"] for e in entries]
        assert len(states) == len(set(states))


class TestConnection:
    @patch("seeder.seed_data.psycopg2.connect")
    def test_connect_sets_conn_and_cursor(self, mock_connect, seeder):
        mock_conn = MagicMock()
        mock_connect.return_value = mock_conn
        seeder.connect()
        assert seeder.conn is not None
        assert seeder.cursor is not None

    @patch("seeder.seed_data.psycopg2.connect")
    def test_connect_called_with_env_params(self, mock_connect, seeder):
        mock_connect.return_value = MagicMock()
        seeder.connect()
        mock_connect.assert_called_once()

    @patch("seeder.seed_data.psycopg2.connect", side_effect=Exception("DB down"))
    def test_connect_raises_on_failure(self, mock_connect, seeder):
        with pytest.raises(Exception):
            seeder.connect()


class TestLogSummary:
    def test_log_summary_runs_without_error(self, seeder):
        seeder.user_count = 10
        seeder.profile_count = 10
        seeder.entry_count = 39
        seeder.log_summary()

    def test_counts_increment_correctly(self, seeder):
        seeder.user_count += 5
        seeder.profile_count += 5
        seeder.entry_count += 15
        assert seeder.user_count == 5
        assert seeder.profile_count == 5
        assert seeder.entry_count == 15
