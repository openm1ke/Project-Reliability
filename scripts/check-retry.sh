#!/usr/bin/env bash

set -euo pipefail

URL="${URL:-http://localhost:8080/api/v1/games/recommendations?userId=u-retry}"
APP_PATTERN="${APP_PATTERN:-GameRecommendationServiceApplication}"
EXPECTED_PROFILES="${EXPECTED_PROFILES:-dev-mode,retry-test}"

if ! command -v curl >/dev/null 2>&1; then
  echo "Error: curl not found." >&2
  exit 1
fi

if ! command -v jcmd >/dev/null 2>&1; then
  echo "Error: jcmd not found. Install JDK and ensure jcmd is in PATH." >&2
  exit 1
fi

if ! command -v rg >/dev/null 2>&1; then
  echo "Error: rg (ripgrep) not found." >&2
  exit 1
fi

APP_PID="$(jcmd -l | rg "${APP_PATTERN}" | awk '{print $1}' | head -n1 || true)"
if [[ -z "${APP_PID}" ]]; then
  echo "Error: app process not found by pattern '${APP_PATTERN}'." >&2
  echo "Start app with profiles ${EXPECTED_PROFILES} and run script again." >&2
  jcmd -l >&2 || true
  exit 1
fi

echo "Retry probe"
echo "URL: ${URL}"
echo

TMP_BODY_FILE="$(mktemp)"
METRICS="$(curl -sS -o "${TMP_BODY_FILE}" -w "%{http_code} %{time_total}" "${URL}")"
STATUS_CODE="$(echo "${METRICS}" | awk '{print $1}')"
TIME_TOTAL_SEC="$(echo "${METRICS}" | awk '{print $2}')"

echo "status=${STATUS_CODE}"
echo "time_total_sec=${TIME_TOTAL_SEC}"
echo "response_body:"
cat "${TMP_BODY_FILE}"
echo

rm -f "${TMP_BODY_FILE}"
