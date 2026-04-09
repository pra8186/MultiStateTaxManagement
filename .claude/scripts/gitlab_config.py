"""Shared GitLab configuration — headers, project ID, MR IID, and base URL."""
from __future__ import annotations

import os
from pathlib import Path

try:
    from dotenv import load_dotenv
    load_dotenv(Path(__file__).resolve().parent.parent.parent / ".env")
except ImportError:
    pass

GITLAB_API_URL = os.getenv("GITLAB_API_URL", "https://gitlab.com/api/v4").rstrip("/")


def gitlab_headers() -> dict:
    pat = os.getenv("GITLAB_TOKEN")
    if not pat:
        raise RuntimeError("Set GITLAB_TOKEN in .env")
    return {"PRIVATE-TOKEN": pat}


def resolve_project_id() -> str:
    val = os.getenv("GITLAB_PROJECT_ID")
    if not val:
        raise RuntimeError("Set GITLAB_PROJECT_ID in .env")
    return val


def resolve_mr_iid() -> str:
    val = os.getenv("GITLAB_MR_IID")
    if not val:
        raise RuntimeError("Set GITLAB_MR_IID in .env")
    return val
