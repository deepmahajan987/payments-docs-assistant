# Webhooks

## Verifying signatures
Every webhook has a `Signature` header. Compute an HMAC-SHA256 of the raw request body with
your endpoint secret and compare the two values in constant time.

## Retries
If your endpoint does not return a 2xx status within 10 seconds, the event is sent again
with growing delays for up to 3 days.

## Duplicate events
The same event can arrive more than once. Store the event id and skip events you have
already processed, so your handler is idempotent.

## Event order
Events can arrive out of order. Use the `created` time in the event, not the arrival time.
