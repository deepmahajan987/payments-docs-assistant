# API errors

## Idempotency keys
Send an `Idempotency-Key` header with every POST request. If a request times out, retry it
with the same key and the customer will not be charged twice. Keys are kept for 24 hours.

## Rate limits
The API allows 100 requests per second for each account. Above that it returns HTTP 429.
Wait for the time in the `Retry-After` header before you try again.

## Declined cards
A declined card returns HTTP 402 with a `decline_code`. For `insufficient_funds`, ask the
customer for another card. For `do_not_honor`, the customer must call their bank.
