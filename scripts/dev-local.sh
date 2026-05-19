#!/usr/bin/env bash
# Start local dev: PostgreSQL must already be running; uses repo-root .env.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

if [[ ! -f .env ]]; then
  echo "Missing .env — run: cp .env.example .env && edit values"
  exit 1
fi

echo "Backend:  cd backend && ./gradlew bootRun"
echo "Frontend: cd frontend && npm run dev"
echo "UI:       http://localhost:5173  (Vite proxies /api → APP_PORT from .env)"
echo ""
echo "Start each in its own terminal."
