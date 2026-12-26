#!/usr/bin/env bash
# Verification only. Runs the repository's own Docker files, unmodified.
set -u; cd new; F="docker compose -f docker/docker-compose.yml"; IP=$(hostname -I | awk '{print $1}'); FAILS=0
r() { echo "RESULT | $1 | $2 | $3"; [ "$1" = FAIL ] && FAILS=$((FAILS+1)); return 0; }
t() { if eval "$2"; then r PASS "$1" "${3:-}"; else r FAIL "$1" "${3:-}"; fi; }
open() { timeout 4 bash -c "</dev/tcp/$1/$2" 2>/dev/null; }
h() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
echo "== resolved ports"; $F config | grep -E "host_ip|published|^  [a-z]+:$|target:"
echo "== G1 full stack exactly as documented"; $F up -d --build >up.log 2>&1; X=$?; grep -iE "error|denied|not found|failed" up.log | tail -5; [ $X = 0 ] && r PASS "G1: docker compose up" "exit 0" || r FINDING "G1: docker compose up" "exit $X"
echo "== G2 image"; docker compose -f docker/docker-compose.yml build app >b.log 2>&1; t "G2: app image builds" "[ $? = 0 ]" ; IMG=$($F config --images | grep -v -E 'postgres|minio')
timeout 90 docker run --rm "$IMG" >bare.log 2>&1; X=$?; t "G3: image with no settings refuses to run" "[ $X -ne 0 ] && [ $X -ne 124 ] && grep -q 'WALLCRAFT_DB_PASSWORD) is missing' bare.log" "exit $X"
echo "== G4 postgres + app without the storage service"; $F up -d --wait postgres >/dev/null 2>&1; $F up -d --no-deps app >/dev/null 2>&1
for i in $(seq 90); do [ "$(h http://127.0.0.1:8080/actuator/health)" = 200 ] && break; sleep 1; done
t "G4: app container healthy in dev" "[ $(h http://127.0.0.1:8080/actuator/health) = 200 ]"
t "G5: dev sign-in works" "[ $(h -u admin:admin http://127.0.0.1:8080/api/security/me) = 200 ]"
t "G6: web page served" "[ $(h http://127.0.0.1:8080/) = 200 ]"
docker ps --format '{{.Names}} {{.Ports}}'; ss -ltnH | awk '{print $4}' | grep -E ':(5432|8080|9000|9001)$'
t "G7: database reachable from this computer" "open 127.0.0.1 5432"; t "G8: database NOT reachable on network address" "! open $IP 5432"
if open $IP 8080; then r FINDING "G9: app page on network address" "reachable; admin/admin answers $(h -u admin:admin http://$IP:8080/api/security/me)"; else r PASS "G9: app page on network address" "closed"; fi
ss -ltnH | grep -qE ':900[01] ' && r INFO "G10: storage ports" "listening" || r NOT_TESTED "G10: storage ports at run time" "storage container is not running"
S=$(docker exec "$($F ps -q app)" id -un); t "G11: container does not run as root" "[ $S != root ]" "$S"
P=$(docker image inspect "$IMG" --format '{{json .Config.Env}}'); t "G12: no password or profile baked into image" "! echo '$P' | grep -qiE 'password|secret|PROFILES'"
$F down -v >/dev/null 2>&1; [ $FAILS = 0 ]
