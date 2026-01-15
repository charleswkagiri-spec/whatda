# Ligitabl Prediction League - Clean Architecture & DDD Refactoring

This is a refactored version of the Ligitabl Prediction League application implementing:

- ✅ **Vavr's Either monad** for railway-oriented programming
- ✅ **Clean Architecture** with clear separation of concerns
- ✅ **Domain-Driven Design (DDD)** with entities, value objects, and aggregates
- ✅ **Comprehensive unit and integration tests**

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                    Presentation Layer                       │
│                     (Controllers)                           │
└───────────────────────────┬─────────────────────────────────┘
                            │
┌───────────────────────────▼─────────────────────────────────┐
│                   Application Layer                         │
│                   (Use Cases / Ports)                       │
│   - GetMyPredictionUseCase                                  │
│   - SwapTeamsUseCase                                        │
│   - UpdatePredictionOrderUseCase                            │
└───────────────────────────┬─────────────────────────────────┘
                            │
┌───────────────────────────▼─────────────────────────────────┐
│                     Domain Layer                            │
│    (Entities, Value Objects, Aggregates, Interfaces)       │
│                                                             │
│   Value Objects:                                            │
│   - TeamCode, Position, Score, Round, UserId                │
│                                                             │
│   Entities:                                                 │
│   - PredictionEntry                                         │
│                                                             │
│   Aggregates:                                               │
│   - UserPrediction (Aggregate Root)                         │
│                                                             │
│   Repository Interfaces:                                    │
│   - PredictionRepository                                    │
│                                                             │
│   Domain Errors:                                            │
│   - ValidationError, NotFoundError, BusinessRuleViolation   │
│   - SwapCooldownActive, SwapLimitExceeded                   │
└───────────────────────────┬─────────────────────────────────┘
                            │
┌───────────────────────────▼─────────────────────────────────┐
│                 Infrastructure Layer                        │
│                (Repository Implementations)                  │
│   - InMemoryPredictionRepository                            │
└─────────────────────────────────────────────────────────────┘
```

## 🎯 Key Concepts

### Railway-Oriented Programming with Either

All operations that can fail return `Either<DomainError, Result>`:

```java
// Success path (Right)
Either<DomainError, TeamCode> result = TeamCode.of("MCI");
// result.isRight() == true
// result.get() returns TeamCode

// Error path (Left)
Either<DomainError, TeamCode> error = TeamCode.of("invalid");
// error.isLeft() == true
// error.getLeft() returns DomainError
```

**Chaining operations** with `flatMap` (railway tracks):

```java
public Either<DomainError, UserPrediction> execute(Command command) {
    return predictionRepository
        .findByUserAndRound(command.userId, command.round)  // Either<Error, Prediction>
        .flatMap(prediction -> prediction.swapTeams(...))   // Either<Error, Prediction>
        .flatMap(predictionRepository::save);                // Either<Error, Prediction>
}
```

If any step returns `Left` (error), the chain short-circuits and returns that error.

### Domain-Driven Design

#### Value Objects (Immutable, Self-Validating)

```java
// Value objects validate themselves
Either<DomainError, TeamCode> code = TeamCode.of("MCI");
Either<DomainError, Position> position = Position.of(1);
Either<DomainError, Score> score = Score.fromHits(45);

// They're immutable
TeamCode teamCode = TeamCode.of("ARS").get();
// teamCode.value cannot be changed

// They implement equality by value
TeamCode code1 = TeamCode.of("MCI").get();
TeamCode code2 = TeamCode.of("MCI").get();
assert code1.equals(code2); // true
```

#### Entities (Identity-Based)

```java
// PredictionEntry has identity through TeamCode
PredictionEntry entry = PredictionEntry.create(
    Position.ofUnsafe(1),
    TeamCode.ofUnsafe("MCI"),
    "Manchester City",
    "/images/crests/mci.png"
);

// Immutable updates return new instances
PredictionEntry updated = entry.withPosition(Position.ofUnsafe(2));
```

#### Aggregates (Consistency Boundaries)

```java
// UserPrediction is an aggregate root
UserPrediction prediction = UserPrediction.create(userId, round, entries);

// All business rules enforced within the aggregate
Either<DomainError, UserPrediction> result = prediction.swapTeams(teamA, teamB);

// Aggregate ensures invariants:
// - Only 1 swap per 24h period
// - First swap after initial is free
// - Cooldown enforcement
// - Position consistency
```

### Use Cases (Application Layer)

Use cases orchestrate domain logic without containing it:

```java
@Service
public class SwapTeamsUseCase {
    private final PredictionRepository repository;
    
    public Either<DomainError, UserPrediction> execute(Command command) {
        return repository
            .findByUserAndRound(command.userId, command.round)
            .flatMap(prediction -> prediction.swapTeams(command.teamA, command.teamB))
            .flatMap(repository::save);
    }
}
```

### Repository Pattern (Ports)

Domain defines interface, infrastructure provides implementation:

```java
// Domain layer (port)
public interface PredictionRepository {
    Either<DomainError, UserPrediction> findByUserAndRound(UserId, Round);
    Either<DomainError, UserPrediction> save(UserPrediction);
}

// Infrastructure layer (adapter)
@Repository
public class InMemoryPredictionRepository implements PredictionRepository {
    // Implementation using ConcurrentHashMap
}
```

## 📦 Project Structure

```
src/
├── main/
│   └── java/com/ligitabl/
│       ├── domain/                      # Pure domain logic (no framework dependencies)
│       │   ├── model/
│       │   │   ├── valueobject/        # Immutable, self-validating
│       │   │   │   ├── TeamCode.java
│       │   │   │   ├── Position.java
│       │   │   │   ├── Score.java
│       │   │   │   ├── Round.java
│       │   │   │   └── UserId.java
│       │   │   ├── entity/
│       │   │   │   └── PredictionEntry.java
│       │   │   └── aggregate/
│       │   │       └── UserPrediction.java    # Aggregate root
│       │   ├── repository/                    # Interfaces (ports)
│       │   │   └── PredictionRepository.java
│       │   └── error/
│       │       └── DomainError.java
│       │
│       ├── application/                 # Use cases
│       │   └── usecase/
│       │       ├── GetMyPredictionUseCase.java
│       │       ├── SwapTeamsUseCase.java
│       │       └── UpdatePredictionOrderUseCase.java
│       │
│       ├── infrastructure/              # Framework & I/O
│       │   └── repository/
│       │       └── InMemoryPredictionRepository.java
│       │
│       └── controller/                  # REST/Web controllers
│           └── PlayerController.java
│
└── test/
    └── java/com/ligitabl/
        ├── domain/
        │   └── model/
        │       ├── valueobject/
        │       │   └── TeamCodeTest.java
        │       └── aggregate/
        │           └── UserPredictionTest.java
        ├── application/
        │   └── usecase/
        │       └── SwapTeamsUseCaseIntegrationTest.java
        └── infrastructure/
            └── repository/
                └── InMemoryPredictionRepositoryTest.java
```

## 🚀 Running the Application

### Prerequisites
- Java 21
- Maven 3.8+

### Build

```bash
mvn clean package
```

### Run Tests

```bash
# All tests
mvn test

# Specific test class
mvn test -Dtest=UserPredictionTest

# Integration tests only
mvn test -Dtest=*IntegrationTest
```

### Run Application

```bash
mvn spring-boot:run
```

Visit: http://localhost:8080

## 🧪 Test Coverage

### Unit Tests

**Value Objects** - Test validation, immutability, equality:
```java
@Test
void shouldRejectInvalidTeamCode() {
    Either<DomainError, TeamCode> result = TeamCode.of("AB");
    assertThat(result.isLeft()).isTrue();
}
```

**Aggregates** - Test business rules, invariants:
```java
@Test
void shouldEnforceCooldownAfterFirstSwap() {
    // Arrange: Create prediction, make initial + first swap
    // Act: Try second swap immediately
    // Assert: Should fail with SwapCooldownActive error
}
```

### Integration Tests

Test complete workflows through use cases:
```java
@SpringBootTest
class SwapTeamsUseCaseIntegrationTest {
    @Test
    void shouldEnforceBusinessRulesAcrossMultipleSwaps() {
        // Test full swap lifecycle with repository persistence
    }
}
```

## 📋 Key Business Rules (Enforced in Domain)

1. **Initial Prediction** - Unlimited swaps until first submission
2. **First Post-Initial Swap** - Can be made immediately (no cooldown)
3. **Subsequent Swaps** - 24-hour cooldown between swaps
4. **Swap Limit** - Maximum 1 swap per cooldown period
5. **Position Consistency** - All 20 teams must be present with unique positions

## 🔄 Railway-Oriented Programming Examples

### Pattern 1: Sequential Operations

```java
public Either<DomainError, UserPrediction> execute(Command cmd) {
    return repository.findByUserAndRound(cmd.userId, cmd.round)
        .flatMap(prediction -> prediction.swapTeams(cmd.teamA, cmd.teamB))
        .flatMap(repository::save);
}
```

If `findByUserAndRound` returns `Left(error)`, the chain stops and returns that error.

### Pattern 2: Error Handling with fold

```java
Either<DomainError, UserPrediction> result = useCase.execute(command);

return result.fold(
    error -> handleError(error),      // Left path
    prediction -> renderSuccess(prediction)  // Right path
);
```

### Pattern 3: Combining Multiple Eithers

```java
Either<DomainError, TeamCode> teamAResult = TeamCode.of(teamA);
Either<DomainError, TeamCode> teamBResult = TeamCode.of(teamB);

Either<DomainError, UserPrediction> result = teamAResult
    .flatMap(codeA -> teamBResult
        .flatMap(codeB -> swapTeamsUseCase.execute(
            new Command(userId, round, codeA, codeB)
        )));
```

## 🎓 Learning Resources

- **Vavr Documentation**: https://www.vavr.io/
- **Railway-Oriented Programming**: https://fsharpforfunandprofit.com/rop/
- **Domain-Driven Design**: Eric Evans - "Domain-Driven Design"
- **Clean Architecture**: Robert C. Martin - "Clean Architecture"

## 🔧 Extending the Application

### Adding a New Value Object

1. Create in `domain/model/valueobject/`
2. Implement validation returning `Either<DomainError, T>`
3. Make immutable (final fields, no setters)
4. Override `equals()` and `hashCode()`

### Adding a New Use Case

1. Create in `application/usecase/`
2. Inject repository interfaces (ports)
3. Return `Either<DomainError, Result>`
4. Chain operations with `flatMap`

### Adding a New Business Rule

1. Add to appropriate aggregate (e.g., `UserPrediction`)
2. Return `Either<DomainError, T>` for operations
3. Write failing test first (TDD)
4. Implement rule in aggregate
5. Test passes

## 🚦 Testing Strategy

```
Unit Tests (Fast, Isolated)
  ├── Value Objects - Validation, immutability
  ├── Entities - Behavior, state transitions
  └── Aggregates - Business rules, invariants

Integration Tests (Medium, With Spring Context)
  ├── Use Cases - End-to-end workflows
  ├── Repositories - Persistence
  └── Controllers - HTTP layer

(Future) E2E Tests (Slow, Full Stack)
  └── User scenarios through UI
```

## 📊 Benefits of This Architecture

✅ **Testability** - Pure domain logic easily tested without mocking  
✅ **Maintainability** - Clear boundaries, easy to navigate  
✅ **Type Safety** - Compile-time error handling with Either  
✅ **Business Logic Clarity** - Domain rules explicit in aggregates  
✅ **Flexibility** - Easy to swap infrastructure (e.g., add PostgreSQL)  
✅ **Scalability** - Clear structure for growing codebase  

## 🐛 Debugging Tips

**Problem**: "Either is always Left"  
**Solution**: Check validation in value object constructors

**Problem**: "Business rule not enforced"  
**Solution**: Ensure rule is in aggregate, not use case

**Problem**: "Test fails randomly"  
**Solution**: Check for mutable shared state, use fresh instances

## 📝 Notes

- This is a **demo** implementation with in-memory storage
- In production, replace `InMemoryPredictionRepository` with JPA/jOOQ implementation
- Add proper authentication and get `UserId` from security context
- Consider adding events for audit trail and async processing

## 🤝 Contributing

1. Write tests first (TDD)
2. Keep domain logic framework-agnostic
3. Use `Either` for all operations that can fail
4. Follow existing naming conventions
5. Update tests when adding features

---

**Built with** ❤️ **using Clean Architecture, DDD, and Railway-Oriented Programming**
