#!/usr/bin/env bash
#
# Development mode — starts both servers with live reload:
#   1. Micronaut backend  (Gradle continuous build — auto-restarts on .groovy changes)
#   2. Svelte frontend    (Vite dev server — HMR on .svelte/.js/.css changes)
#
# Usage: ./dev.sh
# Stop:  Ctrl+C (kills both)

set -e
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

cleanup() {
  echo ""
  echo "🛑 Shutting down dev servers..."
  kill $BACKEND_PID $FRONTEND_PID 2>/dev/null
  wait $BACKEND_PID $FRONTEND_PID 2>/dev/null
  echo "✅ Done."
}
trap cleanup EXIT INT TERM

echo "🚀 Starting Micronaut backend (continuous build)..."
cd "$SCRIPT_DIR"
./gradlew run -t --quiet &
BACKEND_PID=$!

echo "🚀 Starting Svelte frontend (Vite dev server)..."
cd "$SCRIPT_DIR/frontend"
npm run dev &
FRONTEND_PID=$!

echo ""
echo "═══════════════════════════════════════════════════"
echo "  🔀 Dev servers running:"
echo "     Frontend (Vite):    http://localhost:5173"
echo "     Backend (Micronaut): http://localhost:8080"
echo ""
echo "  📝 Live reload:"
echo "     • Edit .svelte/.js/.css → instant HMR via Vite"
echo "     • Edit .groovy          → Gradle recompiles & restarts Micronaut"
echo ""
echo "  🌐 Open http://localhost:5173 for development"
echo "     (API calls are proxied to Micronaut on :8080)"
echo "═══════════════════════════════════════════════════"
echo ""

wait

