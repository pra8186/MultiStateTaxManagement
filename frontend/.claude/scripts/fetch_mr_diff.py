"""
Fetch GitLab MR diff with full metadata for inline code review.

Outputs structured text that includes:
  - MR metadata (title, description, author, state, URL)
  - diff_refs (base_sha, head_sha, start_sha) — required for inline comments
  - Per-file diffs with old/new paths and line-number mappings

Required env vars (in .env):
  GITLAB_TOKEN
  GITLAB_PROJECT_ID
  GITLAB_MR_IID

Optional:
  GITLAB_API_URL  (default: https://gitlab.com/api/v4)
"""
from __future__ import annotations

import re
import sys

import requests

from gitlab_config import GITLAB_API_URL, gitlab_headers, resolve_mr_iid, resolve_project_id


def annotate_diff_lines(diff_text: str) -> str:
    """Annotate each diff line with its old/new file line number."""
    if not diff_text:
        return ""
    lines = diff_text.splitlines()
    annotated = []
    old_line = 0
    new_line = 0
    hunk_re = re.compile(r"^@@ -(\d+)(?:,\d+)? \+(\d+)(?:,\d+)? @@")

    for line in lines:
        m = hunk_re.match(line)
        if m:
            old_line = int(m.group(1))
            new_line = int(m.group(2))
            annotated.append(line)
        elif line.startswith("-"):
            annotated.append(f"[old:{old_line}]  {line}")
            old_line += 1
        elif line.startswith("+"):
            annotated.append(f"[new:{new_line}]  {line}")
            new_line += 1
        else:
            annotated.append(f"[old:{old_line},new:{new_line}]  {line}")
            old_line += 1
            new_line += 1

    return "\n".join(annotated)


def main() -> None:
    project_id = resolve_project_id()
    mr_iid = resolve_mr_iid()
    headers = gitlab_headers()

    # Fetch MR metadata (includes diff_refs)
    mr_url = f"{GITLAB_API_URL}/projects/{project_id}/merge_requests/{mr_iid}"
    mr_resp = requests.get(mr_url, headers=headers, timeout=60)
    mr_resp.raise_for_status()
    mr = mr_resp.json()

    # Fetch MR changes/diff
    changes_url = f"{GITLAB_API_URL}/projects/{project_id}/merge_requests/{mr_iid}/changes"
    changes_resp = requests.get(changes_url, headers=headers, timeout=60)
    changes_resp.raise_for_status()
    changes = changes_resp.json()

    # --- Print MR metadata ---
    print(f"MR TITLE: {mr.get('title', '')}")
    print(f"MR DESCRIPTION: {mr.get('description', '') or '(none)'}")
    print(f"SOURCE BRANCH: {mr.get('source_branch', '')} -> {mr.get('target_branch', '')}")
    print(f"AUTHOR: {mr.get('author', {}).get('name', '')}")
    print(f"STATE: {mr.get('state', '')}")
    print(f"URL: {mr.get('web_url', '')}")

    # --- Print diff_refs (needed for inline comments) ---
    diff_refs = mr.get("diff_refs", {})
    print()
    print("DIFF_REFS:")
    print(f"  base_sha: {diff_refs.get('base_sha', 'N/A')}")
    print(f"  head_sha: {diff_refs.get('head_sha', 'N/A')}")
    print(f"  start_sha: {diff_refs.get('start_sha', 'N/A')}")

    # --- Print commit messages ---
    commits_url = f"{GITLAB_API_URL}/projects/{project_id}/merge_requests/{mr_iid}/commits"
    commits_resp = requests.get(commits_url, headers=headers, timeout=60)
    commits_resp.raise_for_status()
    commits = commits_resp.json()

    print()
    print("COMMITS:")
    for c in commits:
        print(f"  {c.get('short_id', c.get('id','')[:8])} {c.get('title', '')}")
        msg = c.get("message", "")
        if msg and msg != c.get("title", ""):
            for line in msg.strip().splitlines()[1:]:
                if line.strip():
                    print(f"           {line.strip()}")

    # --- Print diffs with annotated line numbers ---
    print()
    print("=" * 60)
    print("DIFF (line-annotated):")
    print("=" * 60)

    for change in changes.get("changes", []):
        old_path = change.get("old_path", "")
        new_path = change.get("new_path", "")
        diff = change.get("diff", "")
        renamed = change.get("renamed_file", False)
        deleted = change.get("deleted_file", False)
        new_file = change.get("new_file", False)

        label = new_path or old_path
        tags = []
        if new_file:
            tags.append("NEW FILE")
        elif deleted:
            tags.append("DELETED")
        elif renamed:
            tags.append(f"RENAMED from {old_path}")

        tag_str = f" [{', '.join(tags)}]" if tags else ""
        print(f"\nFILE: {label}{tag_str}")
        print(f"  old_path: {old_path}")
        print(f"  new_path: {new_path}")
        print(annotate_diff_lines(diff))


if __name__ == "__main__":
    try:
        main()
    except requests.HTTPError as e:
        print(f"HTTP error: {e.response.status_code} {e.response.text[:500]}", file=sys.stderr)
        sys.exit(1)
    except Exception as e:
        print(str(e), file=sys.stderr)
        sys.exit(1)
