#!/usr/bin/env bash

set -euo pipefail

URL="${URL:-http://localhost:8080/api/v1/games/recommendations?userId=u-cb-fail}"
REQUESTS="${REQUESTS:-8}"
SLEEP_SEC="${SLEEP_SEC:-0.05}"
APP_PATTERN="${APP_PATTERN:-GameRecommendationServiceApplication}"
EXPECTED_PROFILES="${EXPECTED_PROFILES:-dev-mode,circuit-breaker-test}"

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
  echo "Current Java processes:" >&2
  jcmd -l >&2 || true
  exit 1
fi

ACTIVE_PROFILES="$(ps eww -p "${APP_PID}" | rg -o "SPRING_PROFILES_ACTIVE=[^[:space:]]+" | head -n1 || true)"
if [[ -z "${ACTIVE_PROFILES}" ]]; then
  ACTIVE_PROFILES="SPRING_PROFILES_ACTIVE=<not-found>"
fi

echo "Circuit Breaker probe"
echo "URL: ${URL}"
echo "Requests: ${REQUESTS}"
echo "Sleep between requests: ${SLEEP_SEC}s"
echo "App PID: ${APP_PID}"
echo "Active: ${ACTIVE_PROFILES}"
echo

TMP_RESULT_FILE="$(mktemp)"

for i in $(seq 1 "${REQUESTS}"); do
  RESPONSE="$(curl -sS -o /dev/null -w "%{http_code} %{time_total}" "${URL}")"
  STATUS_CODE="$(echo "${RESPONSE}" | awk '{print $1}')"
  TIME_TOTAL_SEC="$(echo "${RESPONSE}" | awk '{print $2}')"
  printf "request=%02d status=%s time_total_sec=%s\n" "${i}" "${STATUS_CODE}" "${TIME_TOTAL_SEC}"
  echo "${STATUS_CODE} ${TIME_TOTAL_SEC}" >> "${TMP_RESULT_FILE}"
  sleep "${SLEEP_SEC}"
done

echo
echo "Summary"
TOTAL_REQUESTS="$(wc -l < "${TMP_RESULT_FILE}" | tr -d ' ')"
if [[ "${TOTAL_REQUESTS}" == "0" ]]; then
  echo "No requests executed."
else
  echo "total_requests=${TOTAL_REQUESTS}"
  cut -d' ' -f1 "${TMP_RESULT_FILE}" \
    | sort \
    | uniq -c \
    | awk '{printf "status_%s=%d\n", $2, $1}'
fi

rm -f "${TMP_RESULT_FILE}"
