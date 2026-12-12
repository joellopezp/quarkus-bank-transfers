#!/usr/bin/env bash
# Recorrido completo de la demo contra docker compose. Requiere curl y jq.
set -euo pipefail

KC=http://localhost:8180/realms/bank-demo/protocol/openid-connect/token
API=http://localhost:8080

token() {
  curl -fsS "$KC" -d grant_type=password -d client_id=transfers-cli \
       -d username="$1" -d password="$1" | jq -r .access_token
}

step() { printf '\n\033[1;34m▶ %s\033[0m\n' "$*"; }

OLIVIA=$(token olivia); ALICE=$(token alice); BOB=$(token bob)

step "Olivia (operator) abre una cuenta para Alice con S/ 5,000 y otra para Bob con S/ 250"
A=$(curl -fsS -X POST "$API/accounts" -H "Authorization: Bearer $OLIVIA" -H 'Content-Type: application/json' \
     -d '{"currency":"PEN","initialDeposit":5000,"ownerId":"alice"}' | jq -r .accountId)
B=$(curl -fsS -X POST "$API/accounts" -H "Authorization: Bearer $OLIVIA" -H 'Content-Type: application/json' \
     -d '{"currency":"PEN","initialDeposit":250,"ownerId":"bob"}' | jq -r .accountId)
echo "Alice: $A"; echo "Bob:   $B"

KEY=$(uuidgen 2>/dev/null || cat /proc/sys/kernel/random/uuid)
BODY=$(jq -nc --arg a "$A" --arg b "$B" '{sourceAccountId:$a,targetAccountId:$b,amount:120.50,currency:"PEN",description:"Pago de alquiler"}')

step "Alice transfiere S/ 120.50 a Bob (Idempotency-Key: $KEY)"
curl -sS -i -X POST "$API/transfers" -H "Authorization: Bearer $ALICE" -H 'Content-Type: application/json' \
     -H "Idempotency-Key: $KEY" -d "$BODY" | sed -n '1p;$p'

step "Reintento con la misma clave: devuelve la misma transferencia, no cobra dos veces"
curl -sS -i -X POST "$API/transfers" -H "Authorization: Bearer $ALICE" -H 'Content-Type: application/json' \
     -H "Idempotency-Key: $KEY" -d "$BODY" | grep -iE '^HTTP|^idempotent-replayed'

step "Bob intenta mover dinero de la cuenta de Alice → 403"
curl -sS -X POST "$API/transfers" -H "Authorization: Bearer $BOB" -H 'Content-Type: application/json' \
     -H "Idempotency-Key: $(cat /proc/sys/kernel/random/uuid 2>/dev/null || uuidgen)" -d "$BODY" | jq .

step "Saldo y movimientos de Alice"
curl -fsS "$API/accounts/$A/balance" -H "Authorization: Bearer $ALICE" | jq .
curl -fsS "$API/accounts/$A/statement" -H "Authorization: Bearer $ALICE" | jq .

step "Eventos publicados en Kafka por el Outbox (topic bank.transfers.events)"
sleep 3
docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server kafka:9092 \
  --topic bank.transfers.events --from-beginning --timeout-ms 5000 --property print.key=true 2>/dev/null || true

step "Listo. Trazas en http://localhost:16686 · Métricas en $API/q/metrics · Swagger en $API/q/swagger-ui"
