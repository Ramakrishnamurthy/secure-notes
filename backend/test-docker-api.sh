#!/bin/bash

set -e

BASE_URL="http://localhost:8081"
EMAIL="docker-test@example.com"
PASSWORD="SecurePass123"

echo "1. Registering user..."

REGISTER_STATUS=$(curl -s -o /tmp/register.json -w "%{http_code}" \
  -X POST "$BASE_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}")

if [ "$REGISTER_STATUS" = "201" ]; then
  echo "Registration successful."
elif [ "$REGISTER_STATUS" = "409" ]; then
  echo "User already exists. Continuing..."
else
  echo "Registration failed: HTTP $REGISTER_STATUS"
  cat /tmp/register.json
  exit 1
fi

echo
echo "2. Logging in..."

LOGIN_RESPONSE=$(curl -sf -X POST "$BASE_URL/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}")

TOKEN=$(echo "$LOGIN_RESPONSE" | python3 -c \
  'import json,sys; print(json.load(sys.stdin)["accessToken"])')

echo "Login successful."

echo
echo "3. Creating note..."

curl -sf -X POST "$BASE_URL/api/notes" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"key":"deployment","value":"Running inside Docker"}'

echo
echo
echo "4. Listing notes..."

curl -sf "$BASE_URL/api/notes?page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"

echo
echo
echo "All Docker API checks completed."
