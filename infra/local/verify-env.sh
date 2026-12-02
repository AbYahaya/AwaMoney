#!/usr/bin/env bash
# Checks required local development tools (Git, Java 21, Node.js, Docker) for AwaMoney.
set -euo pipefail

echo "== AwaMoney Local Environment Check =="

check_cmd() {
  local name="$1"
  local cmd="$2"
  if command -v "$cmd" >/dev/null 2>&1; then
    printf "  [OK]   %-14s %s\n" "$name" "$("$cmd" --version 2>&1 | head -n 1)"
  else
    printf "  [MISS] %-14s not found\n" "$name"
    return 1
  fi
}

missing=0
check_cmd "git" git || missing=1
check_cmd "node" node || missing=1
check_cmd "npm" npm || missing=1
check_cmd "docker" docker || missing=1

if command -v java >/dev/null 2>&1; then
  printf "  [OK]   %-14s %s\n" "java" "$(java -version 2>&1 | head -n 1)"
else
  printf "  [MISS] %-14s not found (Java 21 required for Phase 1)\n" "java"
  missing=1
fi

if docker compose version >/dev/null 2>&1; then
  printf "  [OK]   %-14s %s\n" "docker compose" "$(docker compose version 2>&1 | head -n 1)"
else
  printf "  [MISS] %-14s not found\n" "docker compose"
  missing=1
fi

if [ "$missing" -ne 0 ]; then
  echo ""
  echo "Some prerequisites are missing. See README.md for Ubuntu/Linux Mint install commands."
  exit 1
fi
