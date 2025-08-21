#!/usr/bin/env bash
TOTAL=${1:-10}
INTERVAL=${2:-1}

for i in $(seq 1 "$TOTAL"); do
  gcloud pubsub topics publish transactions \
    --message="{\"transactionId\":\"txn_$i\",\"accountId\":\"acc_$i\",\"amount\":10000,\"currency\":\"USD\",\"merchant\":\"Starbucks\",\"ip\":\"192.168.1.1\",\"country\":\"CN\",\"timestampMillis\":$(date +%s)000}" \
    --project="${GCP_PROJECT_ID:-}"
  [[ "$INTERVAL" != "-1" ]] && sleep "$INTERVAL"
done