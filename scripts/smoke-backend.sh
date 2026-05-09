#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$ROOT_DIR/docker-compose.test.yml"
BASE_URL="${BASE_URL:-http://127.0.0.1:5088}"

cd "$ROOT_DIR"

if ! command -v docker >/dev/null 2>&1; then
  echo "docker is required for the backend test environment" >&2
  exit 127
fi

compose() {
  docker compose -f "$COMPOSE_FILE" "$@"
}

cleanup() {
  compose down --remove-orphans >/dev/null 2>&1 || true
}
trap cleanup EXIT

echo "==> Restoring and building backend inside .NET 8 SDK container"
compose run --rm backend-test bash -lc \
  'dotnet restore backend/SoftwareEdu.Api/SoftwareEdu.Api.csproj && dotnet build --no-restore backend/SoftwareEdu.Api/SoftwareEdu.Api.csproj'

echo "==> Starting backend API test container on $BASE_URL"
compose up -d backend-api >/dev/null

echo "==> Waiting for API readiness"
for _ in $(seq 1 60); do
  if curl -fsS "$BASE_URL/api/learning-paths" >/tmp/software-edu-learning-paths.json 2>/dev/null; then
    break
  fi
  sleep 1
done

if ! curl -fsS "$BASE_URL/api/learning-paths" >/tmp/software-edu-learning-paths.json; then
  echo "API did not become ready. Container logs:" >&2
  compose logs backend-api >&2 || true
  exit 1
fi

PATH_ID="$(python3 - <<'PY'
import json
with open('/tmp/software-edu-learning-paths.json') as f:
    data=json.load(f)
paths=data.get('paths') or []
if not paths:
    raise SystemExit('No learning paths returned')
print(paths[0]['pathId'])
PY
)"

CLIENT_ID="$(python3 - <<'PY'
import uuid
print(uuid.uuid4())
PY
)"

echo "==> Selecting path: $PATH_ID"
curl -fsS -X POST "$BASE_URL/api/learners/me/path-selection" \
  -H 'content-type: application/json' \
  -d "{\"pathId\":\"$PATH_ID\",\"clientRequestId\":\"$CLIENT_ID\",\"selectionSource\":\"smoke_test\",\"skillLevel\":\"beginner\"}" \
  >/tmp/software-edu-select-path.json

MISSION_ID="$(python3 - <<'PY'
import json
with open('/tmp/software-edu-select-path.json') as f:
    data=json.load(f)
missions=data.get('assignedMissions') or data.get('activeMissions') or []
if not missions:
    raise SystemExit('No mission assigned after path selection')
print(missions[0]['missionId'])
PY
)"

START_CLIENT_ID="$(python3 - <<'PY'
import uuid
print(uuid.uuid4())
PY
)"

echo "==> Starting mission: $MISSION_ID"
curl -fsS -X POST "$BASE_URL/api/learners/me/missions/$MISSION_ID/start" \
  -H 'content-type: application/json' \
  -d "{\"clientRequestId\":\"$START_CLIENT_ID\",\"source\":\"smoke_test\"}" \
  >/tmp/software-edu-start-mission.json

DUP_START_CLIENT_ID="$(python3 - <<'PY'
import uuid
print(uuid.uuid4())
PY
)"

echo "==> Verifying duplicate start does not emit duplicate start_mission analytics"
curl -fsS -X POST "$BASE_URL/api/learners/me/missions/$MISSION_ID/start" \
  -H 'content-type: application/json' \
  -d "{\"clientRequestId\":\"$DUP_START_CLIENT_ID\",\"source\":\"smoke_test\"}" \
  >/tmp/software-edu-duplicate-start.json
python3 - <<'PY'
import json
with open('/tmp/software-edu-duplicate-start.json') as f:
    data=json.load(f)
assert (data.get('emittedEvents') or []) == [], 'Expected duplicate start with new clientRequestId to emit no events'
assert data.get('idempotency', {}).get('behavior') == 'already_started_noop', 'Expected already_started_noop behavior'
PY

BAD_COMPLETE_CLIENT_ID="$(python3 - <<'PY'
import uuid
print(uuid.uuid4())
PY
)"

echo "==> Verifying template-bound verification rejects wrong checkId"
BAD_STATUS="$(curl -sS -o /tmp/software-edu-bad-complete.json -w '%{http_code}' -X POST "$BASE_URL/api/learners/me/missions/$MISSION_ID/complete" \
  -H 'content-type: application/json' \
  -d "{\"clientRequestId\":\"$BAD_COMPLETE_CLIENT_ID\",\"verificationMethod\":\"manual_dev_seed\",\"verificationPayload\":{\"manualConfirmation\":true,\"checkId\":\"wrong-check\"}}")"
if [ "$BAD_STATUS" != "422" ]; then
  echo "Expected wrong checkId completion to return 422, got $BAD_STATUS" >&2
  cat /tmp/software-edu-bad-complete.json >&2
  exit 1
fi

COMPLETE_CLIENT_ID="$(python3 - <<'PY'
import uuid
print(uuid.uuid4())
PY
)"

echo "==> Completing mission with demo verification"
curl -fsS -X POST "$BASE_URL/api/learners/me/missions/$MISSION_ID/complete" \
  -H 'content-type: application/json' \
  -d "{\"clientRequestId\":\"$COMPLETE_CLIENT_ID\",\"verificationMethod\":\"manual_dev_seed\",\"verificationPayload\":{\"manualConfirmation\":true,\"checkId\":\"manual-dev-seed-stack-map\"},\"timeSpentSeconds\":120}" \
  >/tmp/software-edu-complete-mission.json

DUP_COMPLETE_CLIENT_ID="$(python3 - <<'PY'
import uuid
print(uuid.uuid4())
PY
)"

echo "==> Verifying duplicate completion with different clientRequestId is rejected"
DUP_STATUS="$(curl -sS -o /tmp/software-edu-duplicate-complete.json -w '%{http_code}' -X POST "$BASE_URL/api/learners/me/missions/$MISSION_ID/complete" \
  -H 'content-type: application/json' \
  -d "{\"clientRequestId\":\"$DUP_COMPLETE_CLIENT_ID\",\"verificationMethod\":\"manual_dev_seed\",\"verificationPayload\":{\"manualConfirmation\":true,\"checkId\":\"manual-dev-seed-stack-map\"},\"timeSpentSeconds\":120}")"
if [ "$DUP_STATUS" != "409" ]; then
  echo "Expected duplicate completion with different clientRequestId to return 409, got $DUP_STATUS" >&2
  cat /tmp/software-edu-duplicate-complete.json >&2
  exit 1
fi

python3 - <<'PY'
import json
with open('/tmp/software-edu-complete-mission.json') as f:
    data=json.load(f)
after=data.get('progressionAfter') or {}
events=data.get('emittedEvents') or []
assert after.get('totalXp', 0) > 0, 'Expected total XP to increase after completion'
assert any(e.get('eventName') == 'complete_mission' for e in events), 'Expected complete_mission event'
print('Smoke OK: completed mission, XP after =', after.get('totalXp'), 'events =', ', '.join(e.get('eventName','?') for e in events))
PY

echo "==> Backend test environment smoke pass"
