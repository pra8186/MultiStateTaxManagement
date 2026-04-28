"""
Post review comments on a GitLab MR — both a summary note and inline line-level discussions.

Usage:
    python3 scripts/post_mr_comment.py review.json

The JSON file must have this structure:
{
  "summary": "Markdown summary comment posted as a top-level MR note",
  "inline": [
    {
      "path": "src/text_snippet.py",
      "new_line": 8,
      "old_line": null,
      "body": "Hardcoded credential — must be removed before merge."
    },
    ...
  ]
}

- "summary" is required (the overall review comment).
- "inline" is optional. Each entry posts a discussion anchored to a specific diff line.
  - "path": file path as it appears in the diff
  - "new_line": line in the new version (for added/context lines). null for removed lines.
  - "old_line": line in the old version (for removed/context lines). null for added lines.
  - "body": the inline comment text (Markdown)

Required env vars (in .env):
  GITLAB_TOKEN
  GITLAB_PROJECT_ID
  GITLAB_MR_IID

Optional:
  GITLAB_API_URL  (default: https://gitlab.com/api/v4)
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

import requests

from gitlab_config import GITLAB_API_URL, gitlab_headers, resolve_mr_iid, resolve_project_id


def get_diff_refs(project_id: str, mr_iid: str, headers: dict) -> dict:
    """Fetch fresh diff_refs from the MR — required for inline position comments."""
    url = f"{GITLAB_API_URL}/projects/{project_id}/merge_requests/{mr_iid}"
    resp = requests.get(url, headers=headers, timeout=60)
    resp.raise_for_status()
    return resp.json().get("diff_refs", {})


def post_summary_note(project_id: str, mr_iid: str, headers: dict, body: str) -> None:
    """Post a top-level MR note (the overall review summary)."""
    url = f"{GITLAB_API_URL}/projects/{project_id}/merge_requests/{mr_iid}/notes"
    resp = requests.post(url, headers=headers, json={"body": body}, timeout=60)
    resp.raise_for_status()
    note = resp.json()
    print(f"  Summary note posted (id={note['id']})")


def post_inline_discussion(
    project_id: str,
    mr_iid: str,
    headers: dict,
    diff_refs: dict,
    item: dict,
) -> None:
    """Post a single inline discussion anchored to a diff line."""
    position = {
        "position_type": "text",
        "base_sha": diff_refs["base_sha"],
        "head_sha": diff_refs["head_sha"],
        "start_sha": diff_refs["start_sha"],
        "new_path": item["path"],
        "old_path": item.get("old_path", item["path"]),
    }
    if item.get("new_line") is not None:
        position["new_line"] = item["new_line"]
    if item.get("old_line") is not None:
        position["old_line"] = item["old_line"]

    url = f"{GITLAB_API_URL}/projects/{project_id}/merge_requests/{mr_iid}/discussions"
    payload = {"body": item["body"], "position": position}
    resp = requests.post(url, headers=headers, json=payload, timeout=60)
    if resp.status_code == 400:
        # Line might not be in diff context — fall back to plain note mentioning file:line
        line_ref = item.get("new_line") or item.get("old_line")
        fallback_body = f"**`{item['path']}:{line_ref}`** — {item['body']}"
        note_url = f"{GITLAB_API_URL}/projects/{project_id}/merge_requests/{mr_iid}/notes"
        fb_resp = requests.post(note_url, headers=headers, json={"body": fallback_body}, timeout=60)
        fb_resp.raise_for_status()
        note = fb_resp.json()
        print(f"  Inline fallback note posted for {item['path']}:{line_ref} (id={note['id']})")
        return
    resp.raise_for_status()
    disc = resp.json()
    line_ref = item.get("new_line") or item.get("old_line")
    print(f"  Inline discussion posted for {item['path']}:{line_ref} (id={disc['id']})")


def main() -> None:
    if len(sys.argv) < 2:
        print("Usage: python3 scripts/post_mr_comment.py review.json", file=sys.stderr)
        sys.exit(1)

    review_path = Path(sys.argv[1])
    if not review_path.exists():
        print(f"File not found: {review_path}", file=sys.stderr)
        sys.exit(1)

    review = json.loads(review_path.read_text())
    summary = review.get("summary", "").strip()
    inline_comments = review.get("inline", [])

    if not summary and not inline_comments:
        print("Nothing to post — review.json has no summary or inline comments.", file=sys.stderr)
        sys.exit(1)

    project_id = resolve_project_id()
    mr_iid = resolve_mr_iid()
    headers = gitlab_headers()

    print(f"Posting review to MR !{mr_iid} in project {project_id}...")

    # Post summary note
    if summary:
        post_summary_note(project_id, mr_iid, headers, summary)

    # Post inline discussions
    if inline_comments:
        diff_refs = get_diff_refs(project_id, mr_iid, headers)
        if not diff_refs.get("base_sha"):
            print("WARNING: Could not fetch diff_refs — inline comments may fail.", file=sys.stderr)

        for i, item in enumerate(inline_comments, 1):
            try:
                post_inline_discussion(project_id, mr_iid, headers, diff_refs, item)
            except requests.HTTPError as e:
                print(f"  ERROR on inline #{i} ({item.get('path')}): "
                      f"{e.response.status_code} {e.response.text[:200]}", file=sys.stderr)

    total = (1 if summary else 0) + len(inline_comments)
    print(f"\nDone — {total} comment(s) posted.")


if __name__ == "__main__":
    try:
        main()
    except requests.HTTPError as e:
        print(f"HTTP error: {e.response.status_code} {e.response.text[:500]}", file=sys.stderr)
        sys.exit(1)
    except Exception as e:
        print(str(e), file=sys.stderr)
        sys.exit(1)
