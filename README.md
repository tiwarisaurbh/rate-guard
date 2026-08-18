# rate-guard

Spring Boot rate limiting service with Redis.

## Prerequisites

- JDK 17+
- Maven 3.9+ (or use IntelliJ bundled Maven)
- Redis running on `localhost:6379` (or update `application-dev.properties`)

## IntelliJ setup

1. **File → Open** this folder (`rate-guard`).
2. When prompted, click **Load Maven Project**.
3. Wait for dependencies to download.
4. Confirm `src/main/java` is marked as **Sources Root** (blue folder).
5. Install the **Lombok** plugin and enable annotation processing if you use Lombok.

## Create your classes

Add Java classes under `src/main/java/com/rateguard/`:

| Package      | Class(es)                                      |
|--------------|------------------------------------------------|
| (root)       | `RateGuardApplication`                         |
| `controller` | `RateLimitRuleController`                        |
| `service`    | `RateLimitRuleService`                         |
| `repository` | `RateLimitRuleRepository`                      |
| `entity`     | `RateLimitRule`                                |
| `dto`        | `RateLimitRuleRequest`, `RateLimitRuleResponse`|
| `exception`  | `RuleNotFoundException`, `GlobalExceptionHandler` |
| `config`     | `RedisConfig`                                  |
| `filter`     | `RateLimitFilter`                              |
| `worker`     | `RuleSyncWorker`                               |

Start with `RateGuardApplication` — Spring Boot needs a class with `@SpringBootApplication` and a `main` method.

## Run

```bash
mvn spring-boot:run
```

Or run `RateGuardApplication` from IntelliJ after you create it.
