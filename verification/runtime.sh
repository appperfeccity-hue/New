#!/usr/bin/env bash
# Verification only. Starts the real jars (OLD = default branch, NEW = security branch) against real PostgreSQL.
set -u
OLD=$PWD/old/backend/target/wallcraft.jar; NEW=$PWD/new/backend/target/wallcraft.jar
STRONG='x7-Quartz-Lantern-29'; USERPW='m4-Copper-Willow-81'; BASE=http://127.0.0.1:8080; FAILS=0; APP=
W=$(mktemp -d); mkdir -p logs
r() { echo "RESULT | $1 | $2 | $3" | tee -a logs/results.txt; [ "$1" = FAIL ] && FAILS=$((FAILS+1)); return 0; }
t() { if eval "$2"; then r PASS "$1" "${3:-}"; else r FAIL "$1" "${3:-}"; fi; }
db() { docker rm -f pg >/dev/null 2>&1; docker run -d --name pg -p 127.0.0.1:5432:5432 -e POSTGRES_DB=wallcraft -e POSTGRES_USER=wallcraft -e POSTGRES_PASSWORD="$1" postgres:16-alpine >/dev/null
  for i in $(seq 60); do docker exec pg psql -h 127.0.0.1 -U wallcraft -c 'select 1' >/dev/null 2>&1 && return; sleep 1; done; }
q() { docker exec pg psql -U wallcraft -At -c "$1"; }
dump() { docker exec pg pg_dump -U wallcraft "$@" wallcraft | grep -vE '^\\(un)?restrict'; }
launch() { local n=$1 jar=$2; shift 2; LOG=logs/$n.log
  env -i PATH="$PATH" JAVA_HOME="${JAVA_HOME:-}" HOME="$HOME" WALLCRAFT_STORAGE_ROOT="$W/storage" "$@" java -jar "$jar" >"$LOG" 2>&1 & APP=$!
  for i in $(seq 90); do
    kill -0 $APP 2>/dev/null || { wait $APP; EXIT=$?; STATE=refused; return; }
    [ "$(curl -s -o /dev/null -w '%{http_code}' $BASE/actuator/health)" = 200 ] && { STATE=up; return; }
    sleep 1; done; STATE=timeout; }
stop() { kill $APP 2>/dev/null; wait $APP 2>/dev/null; }
code() { local u=$1 m=$2 p=$3; shift 3; local a=(); [ "$u" != - ] && a=(-u "$u"); [ "$m" != GET ] && a+=(-H 'Content-Type: application/json' -d '{}'); curl -s -o /dev/null -w '%{http_code}' -X "$m" "${a[@]}" "$BASE$p"; }
refuse() { local n=$1 want=$2; shift 2; launch "$n" "$NEW" "$@"
  t "$n: stops" "[ $STATE = refused ] && [ ${EXIT:-0} -ne 0 ]" "state=$STATE exit=${EXIT:-}"
  t "$n: names the reason" "grep -qF \"$want\" $LOG" "$want"; [ $STATE != refused ] && stop; }
matrix() { for u in - admin designer consultant; do c=$u; [ $u != - ] && c=$u:$u
  while read -r m p; do echo "$u $m $p $(code $c $m $p)"; done <<'P'
GET /api/security/me
GET /api/product/skus
POST /api/product/skus
GET /api/product/masters/families
POST /api/product/masters/families
DELETE /api/product/skus/NONE
GET /api/design/designs
POST /api/design/designs
PUT /api/design/designs/NONE/reference-bom
POST /api/design/designs/NONE/publish
POST /api/design/designs/NONE/zones/1/placements
GET /api/design/library/published
GET /api/project/projects
POST /api/project/projects
PUT /api/project/projects/NONE/actual-bom
POST /api/project/projects/NONE/actual-bom/protect
POST /api/project/projects/NONE/tps
POST /api/project/projects/NONE/placements
GET /api/tps/documents/NONE
GET /actuator/health
GET /actuator/info
GET /actuator/env
P
done; }
D="WALLCRAFT_DB_PASSWORD"

echo "== A. Invalid settings (empty database)"; db "$STRONG"
refuse A1-no-settings "$D) is missing"
refuse A2-default-db-password "$D) is a default" $D=wallcraft
refuse A3-default-storage-secret "WALLCRAFT_S3_SECRET_KEY) is a default" $D=$STRONG WALLCRAFT_STORAGE_TYPE=s3 WALLCRAFT_S3_ACCESS_KEY=wallcraft WALLCRAFT_S3_SECRET_KEY=wallcraft-secret
refuse A4-missing-storage-secret "WALLCRAFT_S3_SECRET_KEY) is missing" $D=$STRONG WALLCRAFT_STORAGE_TYPE=s3 WALLCRAFT_S3_ACCESS_KEY=wallcraft
refuse A5-default-first-user "initial user 'admin' is a default" $D=$STRONG WALLCRAFT_SECURITY_BOOTSTRAPUSERS_0_USERNAME=admin WALLCRAFT_SECURITY_BOOTSTRAPUSERS_0_PASSWORD=admin WALLCRAFT_SECURITY_BOOTSTRAPUSERS_0_ROLE=ADMIN
refuse A6-dev-with-prod "cannot be combined" SPRING_PROFILES_ACTIVE=dev,prod
t "A7: refusals never touched the database" "[ \"$(q "select count(*) from pg_tables where schemaname not in ('pg_catalog','information_schema')")\" = 0 ]"
t "A8: no refused start printed a password" "! grep -qE 'wallcraft-secret|$STRONG' logs/A[1-6]*.log"
refuse A9-wrong-db-password "password authentication failed" $D=wrong-but-not-default-55

echo "== B. Valid production start"; U="WALLCRAFT_SECURITY_BOOTSTRAPUSERS_0_"
FIRST=(${U}USERNAME=owner ${U}PASSWORD=$USERPW "${U}DISPLAYNAME=Owner" ${U}ROLE=ADMIN)
launch B1-valid "$NEW" $D=$STRONG "${FIRST[@]}"; t "B1: starts and is healthy" "[ $STATE = up ]" "$STATE"
t "B2: first user can sign in" "[ $(code owner:$USERPW GET /api/security/me) = 200 ]"
for u in admin designer consultant; do t "B3: $u/$u rejected" "[ $(code $u:$u GET /api/security/me) = 401 ]"; done
t "B4: only the configured user exists" "[ \"$(q 'select string_agg(username,$$,$$) from security.app_user')\" = owner ]"
t "B5: no sample products loaded" "[ $(q 'select count(*) from product.sku') = 0 ]"
t "B6: only migrations 1-6 ran" "[ \"$(q 'select string_agg(version,$$,$$ order by installed_rank) from public.flyway_schema_history where version is not null')\" = 1,2,3,4,5,6 ]"
stop; launch B7-restart "$NEW" $D=$STRONG; t "B7: restarts without the first-user setting" "[ $STATE = up ]" "$STATE"; stop

echo "== C. Existing production database made by the current default branch"; db "$STRONG"
launch C0-old "$OLD" $D=$STRONG "${FIRST[@]}"; t "C0: current version starts (baseline)" "[ $STATE = up ]"
code owner:$USERPW GET /api/security/me >/dev/null; stop; dump > "$W/before"; dump --schema-only > "$W/sbefore"
launch C1-new "$NEW" $D=$STRONG; t "C1: new version starts on it" "[ $STATE = up ]" "$STATE"
t "C2: existing user still signs in" "[ $(code owner:$USERPW GET /api/security/me) = 200 ]"; stop
dump > "$W/after"; dump --schema-only > "$W/safter"
t "C3: schema identical" "cmp -s $W/sbefore $W/safter"; t "C4: all data identical" "cmp -s $W/before $W/after"
launch C5-rollback "$OLD" $D=$STRONG; t "C5: rollback to the current version starts" "[ $STATE = up ]"; stop

echo "== D. Development profile, permissions old vs new"; db wallcraft
launch D0-old-dev "$OLD" SPRING_PROFILES_ACTIVE=dev; t "D0: old dev starts" "[ $STATE = up ]"; matrix > logs/matrix-old.txt; stop; db wallcraft
launch D1-new-dev "$NEW" SPRING_PROFILES_ACTIVE=dev; t "D1: new dev starts with no settings" "[ $STATE = up ]" "$STATE"; matrix > logs/matrix-new.txt
for u in admin designer consultant; do t "D2: $u signs in (dev only)" "[ $(code $u:$u GET /api/security/me) = 200 ]"; done
t "D3: sample products load in dev" "[ $(q 'select count(*) from product.sku') -gt 0 ]" "$(q 'select count(*) from product.sku') SKUs"; stop
t "D4: $(wc -l < logs/matrix-new.txt) role/endpoint answers identical old vs new" "cmp -s logs/matrix-old.txt logs/matrix-new.txt"

echo "== E. Development database reused in production"; q "alter role wallcraft password '$STRONG'" >/dev/null; dump > "$W/e1"
refuse E1-dev-db-in-production "development users with public passwords: admin, consultant, designer" $D=$STRONG
dump > "$W/e2"; t "E2: refusal changed nothing in the database" "cmp -s $W/e1 $W/e2"
t "E3: the server never opened its port" "! grep -q 'Tomcat started' logs/E1-dev-db-in-production.log"
launch E4-old "$OLD" $D=$STRONG; r INFO "E4: current default branch in the same case" "state=$STATE, admin/admin answers $(code admin:admin GET /api/security/me)"; stop
q "update security.app_user set enabled=false" >/dev/null
launch E5-disabled "$NEW" $D=$STRONG; t "E5: starts after those users are disabled" "[ $STATE = up ]" "$STATE"
t "E6: disabled admin/admin rejected" "[ $(code admin:admin GET /api/security/me) = 401 ]"; stop

echo "== F. Attempts to get around the check"; db wallcraft
probe() { local n=$1; shift; launch "$n" "$NEW" "$@"; if [ $STATE = refused ]; then r PASS "$n" "stopped"; else r FINDING "$n" "state=$STATE, admin/admin answers $(code admin:admin GET /api/security/me)"; stop; fi; }
probe F1-default-password-inside-url $D=$STRONG 'WALLCRAFT_DB_URL=jdbc:postgresql://127.0.0.1:5432/wallcraft?password=wallcraft'
probe F2-default-password-in-pool-setting $D=$STRONG SPRING_DATASOURCE_HIKARI_PASSWORD=wallcraft
probe F3-dev-with-other-profile SPRING_PROFILES_ACTIVE=dev,staging
probe F4-weak-but-unlisted-first-user $D=wallcraft1 WALLCRAFT_DB_URL=jdbc:postgresql://127.0.0.1:5432/wallcraft ${U}USERNAME=owner ${U}PASSWORD=123456 ${U}ROLE=ADMIN
db wallcraft1; probe F5-weak-unlisted-passwords $D=wallcraft1 ${U}USERNAME=owner ${U}PASSWORD=123456 ${U}DISPLAYNAME=Owner ${U}ROLE=ADMIN
docker rm -f pg >/dev/null
echo "== SUMMARY"; cut -d'|' -f2 logs/results.txt | sort | uniq -c
echo "== permission answers (new)"; cat logs/matrix-new.txt
echo "== refusal text A1"; grep -A4 "did not start" logs/A1-no-settings.log | head -6; [ $FAILS = 0 ]
