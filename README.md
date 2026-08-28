# RateGuard

RateGuard is a configurable distributed API rate limiter built with Java 17,
Spring Boot, Redis, and MySQL. It applies route- and HTTP-method-specific token
buckets to clients identified by the `X-Client-Id` header.

## Design highlights

- **Token Bucket algorithm:** supports controlled bursts while enforcing a
  steady refill rate using constant memory per client.
- **No Lua scripts:** Redis `WATCH` and `MULTI/EXEC` provide an optimistic-lock
  read-modify-write cycle. Conflicted transactions are retried up to eight times.
- **Privacy-conscious keys:** client identifiers are SHA-256 hashed before they
  are included in Redis keys.
- **Fast rule resolution:** enabled database rules are cached, and rule changes
  invalidate the cache.
- **Production-oriented HTTP behavior:** validation, structured errors,
  duplicate-rule protection, HTTP 404/409/429/503 responses, `Retry-After`,
  `X-RateLimit-Limit`, and `X-RateLimit-Remaining` headers.
- **Reproducible persistence:** Flyway owns the schema, while Docker Compose
  starts compatible MySQL and Redis services.

## Request flow

```text
HTTP request
    |
    v
RateLimitFilter -- no enabled rule --> application endpoint
    |
    | matching route + method
    v
validate client --> hash client ID --> Redis token bucket
                                         |         |
                                       allow     reject
                                         |         |
                                         v         v
                                  application   429 + Retry-After
```

Each Redis hash stores only `tokens` and `lastRefillMillis`. A request watches
the bucket, calculates refill and consumption, queues the new state in a Redis
transaction, and executes it. If another request changes the bucket first,
`EXEC` aborts and RateGuard retries with the latest state.

## Technology

- Java 17 and Spring Boot 3
- Spring MVC, Spring Data JPA, caching, and Bean Validation
- Redis hashes with optimistic transactions
- MySQL 8, H2, and Flyway
- JUnit 5, Mockito, and Spring test utilities
- Docker Compose

## Run locally

Prerequisites: JDK 17+, Maven 3.9+, and Docker.

```bash
docker compose up -d
```

PowerShell:

```powershell
$env:DB_PASSWORD = "rateguard"
mvn spring-boot:run
```

The service starts on `http://localhost:8082`.

For H2 development, keep Redis running and activate the `dev` profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Rule API

Create a rule whose capacity is 10 requests and whose bucket refills fully over
60 seconds:

```bash
curl -X POST http://localhost:8082/api/v1/rules \
  -H "Content-Type: application/json" \
  -d '{
    "ruleName": "Login protection",
    "rule": "/api/v1/login",
    "httpMethod": "POST",
    "requestLimit": 10,
    "windowSeconds": 60,
    "enabled": true
  }'
```

Management endpoints:

- `POST /api/v1/rules`
- `GET /api/v1/rules`
- `GET /api/v1/rules/{id}`
- `PUT /api/v1/rules/{id}`
- `DELETE /api/v1/rules/{id}`

Once a matching enabled rule exists, the request must identify its client:

```bash
curl -H "X-Client-Id: merchant-123" http://localhost:8082/protected-resource
```

An exhausted bucket returns HTTP 429 and the time until another token is
available:

```json
{
  "error": "Too Many Requests",
  "message": "Rate limit exceeded",
  "retryAfter": 6
}
```

## Tests

```bash
mvn test
```

The suite covers token consumption and refill math, rejection timing,
optimistic-lock retries, bounded contention failure, request validation, rule
normalization, typed not-found errors, and filter allow/reject behavior.

## Interview trade-offs

- Token Bucket is memory efficient and supports normal API traffic bursts, but
  it does not provide the exact rolling-window accuracy of a sliding-window log.
- `WATCH` plus `MULTI/EXEC` keeps application logic in Java and avoids Lua, but
  high contention causes retries. A script can use fewer round trips; a lock can
  avoid retries but adds lock lifecycle and latency concerns.
- RateGuard fails closed for protected endpoints. If Redis is unavailable, it
  returns HTTP 503 rather than silently removing backend protection.
- Exact route matching keeps the rule model clear. A future version can resolve
  templates such as `/users/{id}` before looking up a rule.
- The local cache suits a single application instance. Multi-instance deployments
  need push-based invalidation or a shared rule cache.
