# CLAUDE.md — Liza Garments B2B E-Commerce Platform

## Project Overview

**Domain**: B2B garments machine marketplace
**Architecture**: Modular monolith (DDD-inspired), evolving to microservices
**Tech Stack**: Spring Boot 4.0.2, Java 21, PostgreSQL, Maven
**Base Package**: `com.lizagarments.garments`
**Server Port**: 8080
**API Base Path**: `/api/v1`

---

## Directory Structure

```
src/
└── main/
    ├── java/com/lizagarments/garments/
    │   ├── GarmentsApplication.java          # Spring Boot entry point
    │   ├── category/
    │   │   ├── entity/Category.java
    │   │   └── repository/CategoryRepository.java
    │   ├── product/
    │   │   ├── controller/ProductController.java
    │   │   ├── dto/
    │   │   │   ├── ProductRequest.java
    │   │   │   └── ProductResponse.java
    │   │   ├── entity/Product.java
    │   │   ├── mapper/ProductMapper.java
    │   │   ├── repository/ProductRepository.java
    │   │   └── service/
    │   │       ├── ProductService.java       # Interface
    │   │       └── ProductServiceImpl.java  # Implementation
    │   └── common/
    │       └── exception/
    │           ├── GlobalExceptionHandler.java
    │           ├── ResourceNotFoundException.java
    │           └── ErrorResponse.java
    └── resources/
        └── application.properties
```

### Module Layout Convention

Every domain feature follows this structure:

```
{domain}/
├── controller/     # REST layer — thin, delegates to service
├── dto/            # Request/Response DTOs with validation
├── entity/         # JPA entity
├── mapper/         # MapStruct mapper interface
├── repository/     # JpaRepository extension
└── service/        # Interface + Impl split
```

---

## Implemented Modules

| Module      | Status      | Endpoints                  |
|-------------|-------------|----------------------------|
| Product     | Complete    | `GET/POST/PUT/DELETE /api/v1/products` |
| Category    | Partial     | Entity + Repository only   |
| Auth/User   | Planned     | JWT infrastructure ready   |
| Cart        | Planned     | —                          |
| Order       | Planned     | —                          |
| AI          | Planned     | Anthropic Claude API       |

---

## Mandatory Coding Rules

These rules are non-negotiable and must be followed in all code:

### 1. Injection Style
- **Constructor injection only** — never `@Autowired` on fields
- Use `@RequiredArgsConstructor` (Lombok) on classes that need injection

```java
// CORRECT
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;
}

// WRONG — never do this
@Service
public class ProductServiceImpl {
    @Autowired
    private ProductRepository productRepository;
}
```

### 2. Controller Layer
- Controllers must be **thin** — no business logic
- Delegate all logic to the service layer
- Use `@Valid` on all request body parameters
- Return proper HTTP status codes

```java
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }
}
```

### 3. Service Layer
- All business logic lives in the service implementation
- Always define a **service interface**; inject the interface, not the implementation
- Class-level `@Transactional(readOnly = true)` for read-heavy services
- Override to `@Transactional` on mutating methods

```java
// Interface
public interface ProductService {
    ProductResponse create(ProductRequest request);
    ProductResponse getById(UUID id);
}

// Implementation
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) { ... }

    @Override
    public ProductResponse getById(UUID id) { ... }
}
```

### 4. DTO Separation
- Never expose JPA entities directly in API responses
- Use dedicated `*Request` (inbound) and `*Response` (outbound) records or classes
- Apply Bean Validation constraints on Request DTOs

```java
@Data
public class ProductRequest {
    @NotBlank @Size(min = 2, max = 255)
    private String name;

    @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2)
    private BigDecimal price;

    @NotNull @Min(0)
    private Integer stockQuantity;

    @NotBlank @Pattern(regexp = "^(NEW|USED|REFURBISHED)$")
    private String condition;

    @NotNull
    private UUID categoryId;
}
```

### 5. MapStruct Mapping
- Use `@Mapper(componentModel = "spring")` for all mappers
- Explicitly ignore auto-managed fields: `id`, `createdAt`, `updatedAt`, `active`
- Explicitly ignore relationship fields managed by service logic (`category`)
- Use `NullValuePropertyMappingStrategy.IGNORE` for update mappers

```java
@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(source = "category.id", target = "categoryId")
    @Mapping(source = "category.name", target = "categoryName")
    ProductResponse toResponse(Product product);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Product toEntity(ProductRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(ProductRequest request, @MappingTarget Product product);
}
```

---

## Entity Design Patterns

All entities follow these conventions:

```java
@Entity
@Table(name = "products")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // --- domain fields ---

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private boolean active = true;   // soft delete flag

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
```

Key entity rules:
- **UUID primary keys** using `GenerationType.UUID`
- **Soft delete** via `active` boolean (never hard-delete domain records)
- **Audit timestamps** using Hibernate `@CreationTimestamp` / `@UpdateTimestamp`
- **Lazy fetching** for all `@ManyToOne` and `@OneToMany` relationships
- **No bidirectional associations** unless explicitly required

---

## Repository Patterns

```java
public interface ProductRepository extends JpaRepository<Product, UUID> {
    // Soft-delete aware query
    List<Product> findAllByActiveTrue();
}
```

- Extend `JpaRepository<Entity, UUID>` (UUID PKs across all entities)
- Use Spring Data derived query methods for simple filters
- Always filter `active = true` in list queries; never return deactivated records

---

## Exception Handling

Centralised in `common/exception/GlobalExceptionHandler.java`.

| Exception                          | HTTP Status | Notes                       |
|------------------------------------|-------------|-----------------------------|
| `ResourceNotFoundException`        | 404         | Resource not found by ID    |
| `MethodArgumentNotValidException`  | 400         | Bean validation failure     |
| `Exception` (catch-all)            | 500         | Unexpected server error     |

**`ErrorResponse`** is a Java record:

```java
public record ErrorResponse(
    int status,
    String message,
    List<String> errors,
    LocalDateTime timestamp
) { ... }
```

Throw `ResourceNotFoundException` consistently when a lookup by ID returns empty:

```java
private Product findProductOrThrow(UUID id) {
    return productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product", id));
}
```

---

## Transaction Management

| Scenario                      | Annotation                          |
|-------------------------------|-------------------------------------|
| Service class default         | `@Transactional(readOnly = true)`   |
| Create / Update / Delete      | `@Transactional` (method-level)     |
| Read-only queries             | Inherited from class-level          |

- `spring.jpa.open-in-view=false` is set — all lazy loads must happen inside a transaction
- Never call repositories from controllers directly

---

## Security Architecture (Planned)

JWT-based authentication via Spring Security.

**Planned components** (not yet implemented):

| Component           | Location (planned)                        |
|---------------------|-------------------------------------------|
| `AuthController`    | `auth/controller/`                        |
| `AuthService`       | `auth/service/`                           |
| `JwtUtil`           | `auth/security/`                          |
| `JwtFilter`         | `auth/security/`                          |
| `SecurityConfig`    | `auth/security/`                          |
| `UserDetailsService`| `auth/service/`                           |
| `User` entity       | `auth/entity/`                            |

**Roles**: `ROLE_ADMIN`, `ROLE_BUYER`, `ROLE_SUPPLIER` (future)

**JWT config in `application.properties`**:
```properties
app.jwt.secret=change-this-to-a-secure-256-bit-secret-key-before-deploy
app.jwt.expiration-ms=86400000
```

> The JWT secret **must** be replaced with a cryptographically random 256-bit value before any deployment.

---

## Configuration

`src/main/resources/application.properties`:

```properties
spring.application.name=garments
server.port=8080

spring.datasource.url=jdbc:postgresql://localhost:5432/garments_db
spring.datasource.username=postgres
spring.datasource.password=your_password_here
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.open-in-view=false

management.endpoints.web.exposure.include=health,info
management.endpoint.health.show-details=when-authorized
```

> `ddl-auto=update` is for development only. Production must use Flyway or Liquibase migrations.

---

## Development Workflow

### Prerequisites
- Java 21
- PostgreSQL running on `localhost:5432`
- Database `garments_db` created

### Build & Run

```bash
./mvnw clean install          # compile, test, package
./mvnw spring-boot:run        # start development server on :8080
```

### Adding a New Domain Module

1. Create package `{domain}/` under `com.lizagarments.garments`
2. Add sub-packages: `entity`, `dto`, `repository`, `service`, `controller`, `mapper`
3. Create the JPA entity (UUID PK, audit timestamps, `active` flag)
4. Create `*Request` and `*Response` DTOs with Bean Validation
5. Create MapStruct mapper interface
6. Create `JpaRepository` extension
7. Create service interface and `@Service` implementation
8. Create `@RestController` with proper HTTP verbs and status codes
9. Register exception cases in `GlobalExceptionHandler` if new exception types are needed

### Testing Standards

- Service layer: unit tests with Mockito
- Controller layer: `@WebMvcTest` with mocked service
- Repository layer: `@DataJpaTest` with embedded PostgreSQL or Testcontainers
- Integration: `@SpringBootTest` for full-stack flows

Currently only a basic context load test exists. All new features must include tests.

---

## API Conventions

- Base path: `/api/v1/{resource}`
- Resource names: lowercase, plural, hyphenated (`/api/v1/machine-parts`)
- Use UUID path variables for resource IDs
- Return types:
  - `201 CREATED` + body for POST
  - `200 OK` + body for GET, PUT
  - `204 NO CONTENT` (no body) for DELETE
  - `400 BAD REQUEST` + `ErrorResponse` for validation failures
  - `404 NOT FOUND` + `ErrorResponse` for missing resources

---

## Planned Modules

### Cart Module
- `CartController` → `CartService` → `CartRepository`
- Cart items linked to `Product` (UUID FK)

### Order Module
- Flow: validate stock → deduct inventory → persist order
- `@Transactional` across inventory deduction + order save

### AI Module
- `AIController` → `AIService` → Anthropic Claude API
- Used for product recommendations and search assistance
- Will be extracted as a microservice in Phase 2

---

## Architecture Evolution Plan

| Phase | Architecture            | Trigger                          |
|-------|-------------------------|----------------------------------|
| 1     | Modular monolith        | Current (startup)                |
| 2     | Extract AI microservice | AI traffic scales independently  |
| 3     | Event-driven (broker)   | Order/inventory throughput grows |

---

## What AI Assistants Must Know

1. **Always read existing files before editing** — never assume structure
2. **Follow the module layout** exactly when adding new domains
3. **No field injection** — `@Autowired` on fields is forbidden
4. **No entity exposure in APIs** — map to DTOs via MapStruct
5. **Soft delete only** — set `active = false`, never call `repository.delete()`
6. **Open-in-view is off** — all lazy loads must happen within `@Transactional` methods
7. **Constructor injection via `@RequiredArgsConstructor`** is the standard pattern
8. **JWT secret is a placeholder** — flag it when generating security code
9. **No hard-coded secrets** — all sensitive config goes in `application.properties` (and eventually environment variables / secrets manager)
10. **Production-ready defaults** — no `System.out.println`, use `@Slf4j` with Lombok for logging
