# Design Decisions

## Architecture: Hexagonal (Ports & Adapters)

**Decision:** The application is structured around a pure domain core with explicit inbound and outbound ports.

```
adapter/in/web          → HTTP layer (controller, DTOs, exception handler)
domain/port/in          → use case interfaces (what the app does)
domain/port/out         → repository + bank gateway interfaces (what the app needs)
domain/service          → business logic, depends only on port interfaces
domain/validation       → validation logic, depends only on domain types
adapter/out/bank        → HTTP client to bank simulator
adapter/out/persistence → in-memory store
configuration           → Spring wiring, typed properties
```

**Why:** The domain has zero Spring or HTTP imports. Swapping the bank adapter (e.g., REST → gRPC) or the persistence adapter (in-memory → Postgres) requires no domain changes. The inbound controller can be replaced (e.g., REST → GraphQL) without touching business logic.

---

## Validation: Composable Rules (Notification Pattern)

**Decision:** Validation is modelled as a `List<ValidationRule>` composed at construction time. Each rule is a `@FunctionalInterface` that returns `Optional<ValidationError>`.

```java
public ValidationResult validate(ProcessPaymentCommand cmd) {
    return new ValidationResult(
        rules.stream()
            .map(rule -> rule.validate(cmd))
            .flatMap(Optional::stream)
            .toList());
}
```

**Why:**
- **Notification Pattern** — all field errors are collected before returning, so the caller gets a complete picture in one round-trip (never "fix one error, resubmit, get next error").
- **Open/Closed** — adding a new rule is one line in the constructor. No existing rule or the `validate()` loop is touched.
- **Single responsibility per rule** — each `ValidationRule` lambda handles exactly one constraint, making it independently readable.
- **Guard semantics preserved** — rules that depend on a prior check (e.g., `cardNumberNumeric` only fires when `cardNumber != null`) express this as an inline predicate, matching the original early-return behaviour without coupling rules to each other.

---

## Sealed Interface for Bank Outcomes (`BankPaymentResult`)

**Decision:** The bank response is modelled as a sealed interface with two permitted subtypes.

```java
public sealed interface BankPaymentResult
    permits BankPaymentResult.Authorized, BankPaymentResult.Declined {
  record Authorized(String authorizationCode) implements BankPaymentResult {}
  record Declined() implements BankPaymentResult {}
}
```

**Why:** The compiler enforces exhaustiveness. Adding a third outcome (e.g., `Pending`) causes a compile error at every call site — impossible to silently miss a case. The `authorizationCode` is structurally only accessible on `Authorized`, not on `Declined`, eliminating null checks.

---

## CVV: Structural Impossibility of Storage

**Decision:** The `Payment` domain entity has no CVV field. CVV is accepted on `ProcessPaymentCommand`, forwarded to the bank via `BankPaymentRequest`, and is unreachable after that point.

**Why:** Security by design, not by convention. It is structurally impossible to persist CVV — not just "we agreed not to" but "there is no field to put it in". No code review or audit is needed to enforce this constraint.

---

## Card Last Four: Stored as `String`

**Decision:** `Payment.cardNumberLastFour` is `String`, not `int`.

**Why:** Card numbers can have leading zeros (e.g., `0012`). Storing as `int` silently drops the leading zero and returns `12` in JSON. `String` preserves the exact characters.

---

## Typed Configuration Properties

**Decision:** External configuration is bound via `@ConfigurationProperties` records, not `@Value` strings.

```java
@ConfigurationProperties(prefix = "bank")
public record BankClientProperties(String simulatorUrl) {}

@ConfigurationProperties(prefix = "payment")
public record PaymentProperties(List<String> supportedCurrencies) {}
```

**Why:**
- Type-safe — misconfiguration is a startup failure, not a runtime NPE.
- Testable — tests instantiate `new PaymentProperties(List.of("GBP","USD","EUR"))` directly, no Spring context needed.
- Environment-swappable — supported currencies and bank URL change per environment without recompiling.

---

## Domain Exceptions + Centralised HTTP Mapping

**Decision:** Domain exceptions (`PaymentValidationException`, `PaymentNotFoundException`, `BankUnavailableException`) carry no HTTP knowledge. A single `@RestControllerAdvice` (`GlobalExceptionHandler`) translates them to HTTP status codes.

| Exception                  | HTTP Status | Body                              |
|---------------------------|-------------|-----------------------------------|
| `PaymentValidationException` | 422        | `{ status: "Rejected", errors: [...] }` |
| `PaymentNotFoundException`   | 404        | `{ message: "..." }`             |
| `BankUnavailableException`   | 502        | `{ message: "Bank service unavailable" }` |
| `Exception`                  | 500        | `{ message: "Internal server error" }` |

**Why:** The domain stays transport-agnostic. Adding a message-queue or gRPC inbound adapter would reuse the same exceptions with its own translator, not change the domain.

---

## Bank 503 → No Persistence, Return 502

**Decision:** When the bank simulator is unreachable or returns a server error, `BankGatewayAdapter` throws `BankUnavailableException` *before* any persistence call. `PaymentDomainService` does not catch it, so `paymentRepository.save()` is never reached.

**Why:** Persisting a payment whose bank outcome is unknown would create orphaned records with no authorisation code and no actionable status. Failing fast and returning 502 to the caller preserves data integrity and lets the caller retry with idempotency.

---

## Input Port as Use Case Interfaces

**Decision:** `ProcessPaymentUseCase` and `GetPaymentUseCase` are separate interfaces, both implemented by `PaymentDomainService`.

**Why:** Each interface represents one actor intention. Controllers declare exactly the capability they need — the POST endpoint depends only on `ProcessPaymentUseCase`, the GET endpoint only on `GetPaymentUseCase`. This is the Interface Segregation Principle applied at the architectural seam.
