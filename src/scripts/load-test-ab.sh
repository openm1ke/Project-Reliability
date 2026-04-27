#!/usr/bin/env bash

set -euo pipefail

URL="${URL:-http://localhost:8080/api/v1/games/recommendations?userId=load-test}"
REQUESTS="${REQUESTS:-5000}"
CONCURRENCY="${CONCURRENCY:-120}"
TIMEOUT_SEC="${TIMEOUT_SEC:-15}"
APP_PATTERN="${APP_PATTERN:-GameRecommendationServiceApplication}"
EXPECTED_MAX_THREADS="${EXPECTED_MAX_THREADS:-20}"
SAMPLE_INTERVAL_SEC="${SAMPLE_INTERVAL_SEC:-0.05}"

if ! command -v ab >/dev/null 2>&1; then
  echo "Error: ab is not installed. Install ApacheBench first." >&2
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
  echo "Start app with profiles dev-mode,load-test and run again." >&2
  echo "Current Java processes:" >&2
  jcmd -l >&2 || true
  exit 1
fi

ACTIVE_PROFILES="$(ps eww -p "${APP_PID}" | rg -o "SPRING_PROFILES_ACTIVE=[^[:space:]]+" | head -n1 || true)"
if [[ -z "${ACTIVE_PROFILES}" ]]; then
  ACTIVE_PROFILES="SPRING_PROFILES_ACTIVE=<not-found>"
fi

echo "Running ApacheBench load test"
echo "URL:         ${URL}"
echo "Requests:    ${REQUESTS}"
echo "Concurrency: ${CONCURRENCY}"
echo "Timeout:     ${TIMEOUT_SEC}s"
echo "App PID:     ${APP_PID}"
echo "Active:      ${ACTIVE_PROFILES}"
echo "Thread limit expected (Tomcat max): ${EXPECTED_MAX_THREADS}"
echo

AB_OUT_FILE="$(mktemp)"

ab -n "${REQUESTS}" -c "${CONCURRENCY}" -s "${TIMEOUT_SEC}" "${URL}" > "${AB_OUT_FILE}" 2>&1 &
AB_PID=$!

MAX_HTTP_THREADS_OBSERVED=0
SAMPLES_TAKEN=0

while kill -0 "${AB_PID}" 2>/dev/null; do
  CURRENT_THREADS="$(
    jcmd "${APP_PID}" Thread.print 2>/dev/null \
      | rg -o "http-nio-8080-exec-[0-9]+" \
      | sort -u \
      | wc -l \
      | tr -d ' '
  )"
  CURRENT_THREADS="${CURRENT_THREADS:-0}"
  if [[ "${CURRENT_THREADS}" -gt "${MAX_HTTP_THREADS_OBSERVED}" ]]; then
    MAX_HTTP_THREADS_OBSERVED="${CURRENT_THREADS}"
  fi
  SAMPLES_TAKEN=$((SAMPLES_TAKEN + 1))
  sleep "${SAMPLE_INTERVAL_SEC}"
done

wait "${AB_PID}" || true

cat "${AB_OUT_FILE}"

echo
echo "----- Thread Pool Check -----"
echo "Samples taken: ${SAMPLES_TAKEN}"
echo "MAX_HTTP_THREADS_OBSERVED: ${MAX_HTTP_THREADS_OBSERVED}"
echo "EXPECTED_MAX_THREADS:      ${EXPECTED_MAX_THREADS}"
if [[ "${MAX_HTTP_THREADS_OBSERVED}" -le "${EXPECTED_MAX_THREADS}" ]]; then
  echo "THREAD_LIMIT_CHECK: PASS"
else
  echo "THREAD_LIMIT_CHECK: FAIL"
fi
if [[ "${SAMPLES_TAKEN}" -lt 10 ]]; then
  echo "THREAD_LIMIT_SAMPLING_NOTE: too few samples, increase REQUESTS or decrease SAMPLE_INTERVAL_SEC."
fi

echo
echo "----- AB Quick Summary -----"
rg -n "Complete requests|Failed requests|Requests per second|Time per request|Percentage of the requests served" "${AB_OUT_FILE}" || true

rm -f "${AB_OUT_FILE}"
