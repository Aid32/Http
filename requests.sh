#!/usr/bin/env bash

BASE=http://localhost:8080
PASS=0
FAIL=0

check() {
    local desc="$1"; local expected="$2"; shift 2
    local actual
    actual=$(curl -s -o /dev/null -w "%{http_code}" "$@")
    if [ "$actual" = "$expected" ]; then
        echo "OK   [$actual] $desc"
        PASS=$((PASS+1))
    else
        echo "FAIL [$actual, ожидался $expected] $desc"
        FAIL=$((FAIL+1))
    fi
}

echo "=== PING ==="
check "GET /ping -> 200" 200 $BASE/ping
check "POST /ping -> 405" 405 -X POST $BASE/ping

echo -e "\n=== Equipment: CRUD ==="
check "POST /equipment (1) -> 201" 201 -X POST $BASE/equipment \
    -H "Content-Type: application/json" -d '{"name":"Велосипед","type":"BIKE"}'
check "POST /equipment (2) -> 201" 201 -X POST $BASE/equipment \
    -H "Content-Type: application/json" -d '{"name":"Палатка","type":"TENT"}'
check "POST /equipment (3) -> 201" 201 -X POST $BASE/equipment \
    -H "Content-Type: application/json" -d '{"name":"Лыжи","type":"SKI"}'
check "GET  /equipment/1 -> 200" 200 $BASE/equipment/1
check "GET  /equipment/999 -> 404" 404 $BASE/equipment/999
check "GET  /equipment/abc -> 400" 400 $BASE/equipment/abc
check "PUT  /equipment/1 -> 200" 200 -X PUT $BASE/equipment/1 \
    -H "Content-Type: application/json" -d '{"name":"Горный велосипед"}'
check "PUT  /equipment/1 пустое тело -> 400" 400 -X PUT $BASE/equipment/1 \
    -H "Content-Type: application/json" -d '{}'
check "PUT  /equipment/999 -> 404" 404 -X PUT $BASE/equipment/999 \
    -H "Content-Type: application/json" -d '{"name":"X"}'
check "DELETE /equipment/999 -> 404" 404 -X DELETE $BASE/equipment/999

echo -e "\n=== Equipment: фильтры ==="
check "GET /equipment -> 200" 200 $BASE/equipment
check "GET /equipment?type=BIKE -> 200" 200 "$BASE/equipment?type=BIKE"
check "GET /equipment?status=AVAILABLE -> 200" 200 "$BASE/equipment?status=AVAILABLE"
check "GET /equipment?status=БРАК -> 400" 400 "$BASE/equipment?status=БРАК"
check "GET /equipmentX -> 404" 404 $BASE/equipmentX

echo -e "\n=== Members: CRUD ==="
check "POST /members (1 BASIC) -> 201" 201 -X POST $BASE/members \
    -H "Content-Type: application/json" -d '{"name":"Иван","membershipType":"BASIC"}'
check "POST /members (2 PREMIUM) -> 201" 201 -X POST $BASE/members \
    -H "Content-Type: application/json" -d '{"name":"Мария","membershipType":"PREMIUM"}'
check "POST /members (3 BASIC) -> 201" 201 -X POST $BASE/members \
    -H "Content-Type: application/json" -d '{"name":"Пётр","membershipType":"BASIC"}'
check "GET  /members/1 -> 200" 200 $BASE/members/1
check "GET  /members/999 -> 404" 404 $BASE/members/999
check "PUT  /members/1 -> 200" 200 -X PUT $BASE/members/1 \
    -H "Content-Type: application/json" -d '{"name":"Иван Иванович"}'
check "PUT  /members/1 пустое тело -> 400" 400 -X PUT $BASE/members/1 \
    -H "Content-Type: application/json" -d '{}'
check "DELETE /members/999 -> 404" 404 -X DELETE $BASE/members/999
check "GET /membersX -> 404" 404 $BASE/membersX

echo -e "\n=== Members: фильтры ==="
check "GET /members -> 200" 200 $BASE/members
check "GET /members?membershipType=BASIC -> 200" 200 "$BASE/members?membershipType=BASIC"
check "GET /members?membershipType=БРАК -> 400" 400 "$BASE/members?membershipType=БРАК"

echo -e "\n=== Rent: бизнес-правила ==="
check "Rent: Иван берёт велосипед -> 204" 204 -X POST $BASE/members/1/rentals \
    -H "Content-Type: application/json" -d '{"equipmentId":1}'
check "Rent: Мария берёт занятый -> 409" 409 -X POST $BASE/members/2/rentals \
    -H "Content-Type: application/json" -d '{"equipmentId":1}'
check "Rent: Иван берёт палатку -> 204" 204 -X POST $BASE/members/1/rentals \
    -H "Content-Type: application/json" -d '{"equipmentId":2}'
check "Rent: Иван берёт лыжи -> 409 (лимит BASIC=2)" 409 -X POST $BASE/members/1/rentals \
    -H "Content-Type: application/json" -d '{"equipmentId":3}'
check "Rent: Мария берёт лыжи -> 204" 204 -X POST $BASE/members/2/rentals \
    -H "Content-Type: application/json" -d '{"equipmentId":3}'
check "Rent: несуществующий инвентарь -> 404" 404 -X POST $BASE/members/1/rentals \
    -H "Content-Type: application/json" -d '{"equipmentId":999}'
check "Rent: несуществующий участник -> 404" 404 -X POST $BASE/members/999/rentals \
    -H "Content-Type: application/json" -d '{"equipmentId":1}'
check "Rent: без equipmentId -> 400" 400 -X POST $BASE/members/1/rentals \
    -H "Content-Type: application/json" -d '{}'

echo -e "\n=== Return: бизнес-правила ==="
check "Return: Иван возвращает велосипед -> 204" 204 -X DELETE $BASE/members/1/rentals/1
check "Return: чужой инвентарь -> 409" 409 -X DELETE $BASE/members/2/rentals/2
check "Return: уже свободный -> 409" 409 -X DELETE $BASE/members/1/rentals/1
check "Return: несуществующий инвентарь -> 404" 404 -X DELETE $BASE/members/1/rentals/999

echo -e "\n=== Запреты удаления ==="
check "DELETE арендованного инвентаря -> 409" 409 -X DELETE $BASE/equipment/2
check "DELETE участника с арендами -> 409" 409 -X DELETE $BASE/members/1

echo -e "\n=== MAINTENANCE на арендованном (баг-фикс) ==="
check "PUT статус MAINTENANCE на арендованный -> 409" 409 -X PUT $BASE/equipment/2 \
    -H "Content-Type: application/json" -d '{"status":"MAINTENANCE"}'

echo -e "\n=== Ошибки формата ==="
check "POST /equipment битый JSON -> 400" 400 -X POST $BASE/equipment \
    -H "Content-Type: application/json" -d 'not-json'
check "POST /equipment пустое тело -> 400" 400 -X POST $BASE/equipment \
    -H "Content-Type: application/json" -d ''
check "POST /equipment без name -> 400" 400 -X POST $BASE/equipment \
    -H "Content-Type: application/json" -d '{"type":"BIKE"}'
check "POST /members без membershipType -> 400" 400 -X POST $BASE/members \
    -H "Content-Type: application/json" -d '{"name":"X"}'
check "POST /members с БРАК membershipType -> 400" 400 -X POST $BASE/members \
    -H "Content-Type: application/json" -d '{"name":"X","membershipType":"БРАК"}'

echo -e "\n=== Методы ==="
check "PUT /equipment (без id) -> 405" 405 -X PUT $BASE/equipment
check "DELETE /members (без id) -> 405" 405 -X DELETE $BASE/members
check "GET /members/1/rentals -> 405" 405 $BASE/members/1/rentals

echo -e "\n========================================="
echo "PASS: $PASS   FAIL: $FAIL"
[ "$FAIL" -eq 0 ] && exit 0 || exit 1