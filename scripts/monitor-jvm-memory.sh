#!/usr/bin/env bash

set -euo pipefail

APP_PATTERN="GameRecommendationServiceApplication"

if ! command -v jcmd >/dev/null 2>&1; then
  echo "Error: jcmd not found. Install JDK and ensure jcmd is in PATH." >&2
  exit 1
fi

PID="$(jcmd -l | grep -F "${APP_PATTERN}" | head -n1 | awk '{print $1}' || true)"

if [[ -z "${PID}" ]]; then
  echo "Process not found: ${APP_PATTERN}" >&2
  echo "Start the app profile and run script again." >&2
  echo "Current Java processes:" >&2
  jcmd -l >&2 || true
  exit 1
fi

echo "Timestamp: $(date '+%Y-%m-%d %H:%M:%S')"
echo "PID: ${PID}"
echo

echo "[OS process memory]"
ps -o pid,%cpu,%mem,rss,vsz,etime,command -p "${PID}"
echo

echo "[JVM heap limits]"
jcmd "${PID}" VM.flags | grep -E "InitialHeapSize|MaxHeapSize|MaxRAMPercentage" || true
echo

echo "[JVM heap current usage]"
jcmd "${PID}" GC.heap_info
