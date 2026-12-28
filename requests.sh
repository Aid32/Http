#!/usr/bin/env bash
BASE="http://localhost:8080"

GREEN='\033[0;32m'
RED='\033[0;31m'
NC='\033[0m'

PASS=0
FAIL=0

req() {
    local desc="$1" expected="$2" method="$3" path="$4" body="${5-}"
    local status

    if [ -n "$body" ]; then
        status=$(curl -s -o /dev/null -w "%{http_code}" \
            -X "$method" "$BASE$path" \
            -H "Content-Type: application/json; charset=utf-8" \
            --data-binary "$body")
    else
        status=$(curl -s -o /dev/null -w "%{http_code}" \
            -X "$method" "$BASE$path" \
            -H "Content-Type: application/json; charset=utf-8")
    fi

    if [ "$status" = "$expected" ]; then
        echo -e "${GREEN}[OK]${NC}   $desc -> $status"
        PASS=$((PASS+1))
    else
        echo -e "${RED}[FAIL]${NC} $desc -> получен $status, ожидался $expected"
        FAIL=$((FAIL+1))
    fi
}

echo "=== Ping ==="
req "GET /ping"  200 GET  "/ping"
req "POST /ping" 405 POST "/ping"

echo -e "\n=== Equipment: CRUD ==="
req "POST /equipment (1)"    201 POST   "/equipment" '{"name":"Bike","type":"BIKE"}'
req "POST /equipment (2)"    201 POST   "/equipment" '{"name":"Tent","type":"TENT"}'
req "POST /equipment (3)"    201 POST   "/equipment" '{"name":"Ski","type":"SKI"}'
req "GET /equipment/1"       200 GET    "/equipment/1"
req "GET /equipment/999"     404 GET    "/equipment/999"
req "GET /equipment/abc"     400 GET    "/equipment/abc"
req "PUT /equipment/1"       200 PUT    "/equipment/1" '{"name":"Mountain bike"}'
req "PUT /equipment/1 {}"    400 PUT    "/equipment/1" '{}'
req "PUT /equipment/999"     404 PUT    "/equipment/999" '{"name":"X"}'
req "DELETE /equipment/999"  404 DELETE "/equipment/999"

echo -e "\n=== Equipment: фильтры ==="
req "GET /equipment"                   200 GET "/equipment"
req "GET /equipment?type=BIKE"         200 GET "/equipment?type=BIKE"
req "GET /equipment?status=AVAILABLE"  200 GET "/equipment?status=AVAILABLE"
req "GET /equipment?status=БРАК"       400 GET "/equipment?status=%D0%91%D0%A0%D0%90%D0%9A"
req "GET /equipmentX"                  404 GET "/equipmentX"

echo -e "\n=== Members: CRUD ==="
req "POST /members (1 BASIC)"    201 POST   "/members" '{"name":"Ivan","membershipType":"BASIC"}'
req "POST /members (2 PREMIUM)"  201 POST   "/members" '{"name":"Maria","membershipType":"PREMIUM"}'
req "POST /members (3 BASIC)"    201 POST   "/members" '{"name":"Petr","membershipType":"BASIC"}'
req "GET /members/1"             200 GET    "/members/1"
req "GET /members/999"           404 GET    "/members/999"
req "PUT /members/1"             200 PUT    "/members/1" '{"name":"Ivan Ivanovich"}'
req "PUT /members/1 {}"          400 PUT    "/members/1" '{}'
req "DELETE /members/999"        404 DELETE "/members/999"
req "GET /membersX"              404 GET    "/membersX"

echo -e "\n=== Members: фильтры ==="
req "GET /members"                          200 GET "/members"
req "GET /members?membershipType=BASIC"     200 GET "/members?membershipType=BASIC"
req "GET /members?membershipType=БРАК"      400 GET "/members?membershipType=%D0%91%D0%A0%D0%90%D0%9A"

echo -e "\n=== Rent: бизнес-правила ==="
req "Rent: Ivan берёт Bike"                204 POST "/members/1/rentals" '{"equipmentId":1}'
req "Rent: Maria берёт занятый"             409 POST "/members/2/rentals" '{"equipmentId":1}'
req "Rent: Ivan берёт Tent"                204 POST "/members/1/rentals" '{"equipmentId":2}'
req "Rent: Ivan берёт Ski (лимит BASIC)"   409 POST "/members/1/rentals" '{"equipmentId":3}'
req "Rent: Maria берёт Ski"                204 POST "/members/2/rentals" '{"equipmentId":3}'
req "Rent: несуществующий инвентарь"       404 POST "/members/1/rentals" '{"equipmentId":999}'
req "Rent: несуществующий участник"        404 POST "/members/999/rentals" '{"equipmentId":1}'
req "Rent: без equipmentId"                400 POST "/members/1/rentals" '{}'

echo -e "\n=== Return: бизнес-правила ==="
req "Return: Ivan возвращает Bike"  204 DELETE "/members/1/rentals/1"
req "Return: чужой инвентарь"       409 DELETE "/members/2/rentals/2"
req "Return: уже свободный"         409 DELETE "/members/1/rentals/1"
req "Return: несуществующий"        404 DELETE "/members/1/rentals/999"

echo -e "\n=== Запреты удаления ==="
req "DELETE арендованного инвентаря" 409 DELETE "/equipment/2"
req "DELETE участника с арендами"    409 DELETE "/members/1"

echo -e "\n=== MAINTENANCE на арендованном ==="
req "PUT MAINTENANCE на арендованный" 409 PUT "/equipment/2" '{"status":"MAINTENANCE"}'

echo -e "\n=== Ошибки формата ==="
req "POST /equipment битый JSON"          400 POST "/equipment" 'not-json'
req "POST /equipment пустое тело"         400 POST "/equipment"
req "POST /equipment без name"            400 POST "/equipment" '{"type":"BIKE"}'
req "POST /members без membershipType"    400 POST "/members" '{"name":"X"}'
req "POST /members с БРАК membershipType" 400 POST "/members" '{"name":"X","membershipType":"%D0%91%D0%A0%D0%90%D0%9A"}'

echo -e "\n=== Методы ==="
req "PUT /equipment (без id)"   405 PUT    "/equipment"
req "DELETE /members (без id)"  405 DELETE "/members"
req "GET /members/1/rentals"    405 GET    "/members/1/rentals"

echo -e "\n=== Связанные объекты в списках (п.5 ТЗ) ==="
req "GET /members (с арендами)"   200 GET "/members"
req "GET /members/1 (с арендами)" 200 GET "/members/1"
req "GET /equipment (с арендами)" 200 GET "/equipment"

echo -e "\n=== Проверка наличия rentals в ответе ==="
if curl -s "$BASE/members" | grep -q '"rentals"'; then
    echo -e "${GREEN}[OK]${NC}   GET /members содержит поле rentals"
    PASS=$((PASS+1))
else
    echo -e "${RED}[FAIL]${NC} GET /members не содержит rentals"
    FAIL=$((FAIL+1))
fi

if curl -s "$BASE/members/1" | grep -q '"rentals"'; then
    echo -e "${GREEN}[OK]${NC}   GET /members/1 содержит поле rentals"
    PASS=$((PASS+1))
else
    echo -e "${RED}[FAIL]${NC} GET /members/1 не содержит rentals"
    FAIL=$((FAIL+1))
fi

echo -e "\n=== N+1: список из 30+ участников (п.5 ТЗ) ==="
for i in $(seq 1 30); do
    curl -s -o /dev/null -X POST "$BASE/equipment" \
        -H "Content-Type: application/json" \
        -d "{\"name\":\"E$i\",\"type\":\"T\"}"
    curl -s -o /dev/null -X POST "$BASE/members" \
        -H "Content-Type: application/json" \
        -d "{\"name\":\"M$i\",\"membershipType\":\"BASIC\"}"
done
req "GET /members (30+ с арендами)" 200 GET "/members"

echo ""
echo "========================================="
echo -e "PASS: ${GREEN}$PASS${NC}   FAIL: ${RED}$FAIL${NC}"
[ "$FAIL" -eq 0 ] && exit 0 || exit 1