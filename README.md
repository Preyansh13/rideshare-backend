# RideShare Backend

A ride-sharing backend built with **Java 21, Spring Boot, Spring Data JPA, Flyway, PostgreSQL, and Spring Security**. The project follows a layered monolithic architecture and implements user registration, user/driver/vehicle management, ride lifecycle management, ride offers, BCrypt password hashing, and the foundation for JWT-based authentication.

The goal is to demonstrate practical backend engineering concepts, including REST API design, relational database modeling, validation, transaction management, pessimistic database locking, concurrency control, database migrations, business-rule enforcement, automated testing, PostgreSQL integration testing, HTTP-level workflow testing, and Git-based development.

## Tech Stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.1 |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL |
| Database Migrations | Flyway |
| Build Tool | Maven |
| API Design | REST APIs |
| Security | Spring Security, OAuth2 Resource Server, BCrypt password hashing |
| API Documentation | Springdoc OpenAPI / Swagger UI |
| Validation | Jakarta Bean Validation |
| Testing | JUnit 5, Mockito, MockMvc, Spring Boot Test, Testcontainers, AssertJ |
| API Testing | Postman |
| Development Environment | IntelliJ IDEA |
| Version Control | Git and GitHub |

## Features

### 1. User Management

- Create, retrieve, update, partially update, and delete users.
- DTO-based request and response handling.
- Layered architecture: Controller → Service → Repository.
- PostgreSQL persistence using Spring Data JPA.
- Application-level duplicate checks and database uniqueness constraints for email and phone.
- User roles: `RIDER` and `DRIVER`.
- BCrypt password hashing for public user registration; plain-text passwords are not stored.
- Search users independently by name and email.
- Pagination and sorting through Spring Data `Pageable`.
- Validation for names, email addresses, and phone numbers.
- Structured exception handling for missing users and duplicate user details.
- Automatic `RIDER` role assignment during ordinary user creation.
- Automatic promotion to the `DRIVER` role during driver registration.

### 2. Driver Management

- Register a driver using an existing user, vehicle, and driving license number.
- Retrieve all drivers or a driver by ID.
- Update driver license and vehicle details.
- Update driver availability through a dedicated status endpoint.
- Driver availability states: `AVAILABLE`, `BUSY`, and `OFFLINE`.
- Prevent assigning one vehicle to multiple drivers.
- One-to-one relationships between a driver and their user, and between a driver and their vehicle.
- Database uniqueness and non-null constraints for driver relationships and license number.
- Driver lookup and availability validation during ride-offer operations.
- Driver availability updates during offer acceptance, ride cancellation, and ride completion.

### 3. Vehicle Management

- Create, retrieve, update, and delete vehicles.
- Vehicle entity with a unique, required registration number.
- Registration numbers are normalized by trimming whitespace and converting to uppercase.
- Vehicle types: `HATCHBACK`, `SEDAN`, `SUV`, and `MUV`.
- Driver-to-vehicle relationship.
- Prevent deletion of a vehicle while it is assigned to a driver.
- Database-level foreign key and uniqueness constraints.

### 4. Ride Management

- Create and retrieve ride requests.
- Retrieve rides by ID, rider ID, and driver ID.
- Filter rides by status.
- Ride lifecycle represented by a `RideStatus` enum.
- Automatic ride request timestamp using a JPA lifecycle callback.
- Driver assignment through the ride-offer workflow.
- Start accepted rides.
- Complete rides that are in progress.
- Cancel rides in eligible states.
- Restore driver availability when an accepted ride is cancelled or a ride is completed.
- Expire pending offers when a ride is cancelled.
- Validate ride status transitions and driver availability.
- Transaction-managed ride and driver state changes.
- DTO-based ride responses, including a nullable driver ID before assignment.
- Pessimistic write locking for ride state transitions involving cancellation, starting, and completion.
- Pessimistic write locking for assigned driver updates during cancellation and completion.

### 5. Ride Offer Management

A dedicated offer workflow allows drivers to receive offers for requested rides and accept or reject them independently of the overall ride request.

- Create a ride offer for a specific driver.
- Accept a pending offer and assign the driver to the ride.
- Reject an offer without rejecting the entire ride request.
- Track offer states using `RideOfferStatus`.
- Prevent duplicate offers for the same ride-driver pair through application-level validation and a database uniqueness constraint.
- Validate ride status, driver availability, user role, and offer status before processing an offer.
- Use transaction management and pessimistic write locks on ride and driver records during offer operations.
- Expire other pending offers when a driver accepts a ride.
- Expire pending offers when the associated ride is cancelled.
- Keep rejected offers distinct from expired offers.
- Record offer creation time automatically.
- Test duplicate offer prevention at both the application and PostgreSQL database levels.
- Test concurrent attempts to create duplicate offers for the same ride-driver pair.

Offer statuses:

- `PENDING`
- `ACCEPTED`
- `REJECTED`
- `EXPIRED`

### 6. Validation and Error Handling

- Jakarta Bean Validation on supported request DTOs.
- Required-field, email-format, and phone-number validation.
- Custom validation messages.
- Global exception handling using `@RestControllerAdvice`.
- Structured API error responses containing HTTP status, message, request path, and timestamp.
- Field-level validation error responses.
- HTTP `400 Bad Request`, `404 Not Found`, and `409 Conflict` handling.
- Database constraint violation handling.
- Custom exceptions for missing users, drivers, vehicles, and rides.
- Business-rule validation for ride and offer lifecycle transitions.
- Rejection of invalid repeated state transitions, such as starting an already-started ride or accepting an offer that is no longer pending.

### 7. API Documentation

- Springdoc OpenAPI integration.
- OpenAPI metadata configured for the RideShare Backend API.
- Interactive Swagger UI for exploring and testing endpoints.
- API documentation generated from the application's REST API definitions.

### 8. Database Migrations

- Flyway integration for version-controlled database schema management.
- Initial database schema defined in `V1__initial_schema.sql`.
- Migration files stored under `src/main/resources/db/migration`.
- Flyway manages schema creation and future schema changes.
- Hibernate uses `ddl-auto=validate` to validate entity mappings against the database rather than automatically modifying the schema.
- Existing PostgreSQL database successfully baselined at version `1`.
- Fresh databases execute the initial migration automatically.
- PostgreSQL schema history is tracked through `flyway_schema_history`.

### 9. Authentication and Security (In Progress)

- Spring Security and OAuth2 Resource Server dependencies integrated.
- `SecurityConfig` defines the initial security filter chain.
- CSRF is disabled for the current API-development setup.
- Requests are temporarily permitted without authentication while the authentication flow is being built.
- `PasswordConfig` exposes a Spring `PasswordEncoder` bean backed by BCrypt.
- `User` includes a `passwordHash` field mapped to `password_hash`.
- Flyway migration `V2__add_password_hash_to_users.sql` adds the password-hash column.
- The password-hash column is currently nullable to preserve existing user records created before authentication was introduced.
- Public registration is implemented through `POST /api/auth/register`.
- Registration validates name, email, phone, and password using `RegisterRequest`.
- Registration normalizes email addresses, checks for duplicate email and phone values, assigns the `RIDER` role, and stores only the BCrypt password hash.
- Registration returns a `UserResponse` without exposing the password hash.
- `LoginRequest` and `AuthResponse` DTOs have been created for the upcoming login flow.
- `JwtConfig` provides an HS256 JWT encoder and decoder using Spring Security's Nimbus implementation.
- The JWT signing secret is supplied through the `JWT_SECRET` environment variable as a Base64-encoded secret; it is not stored in source control.
- `app.jwt.expiration` is configured to `3600000` milliseconds (one hour).
- `JwtService` generates signed JWTs containing the issuer, subject (user email), user ID, role, issued-at time, and expiration time.
- Unit tests cover BCrypt behavior, registration business logic, registration HTTP behavior, and JWT generation/claim/expiration behavior.

**Security limitation:** Login, issuing tokens as part of successful authentication, enforcing JWT authentication on incoming requests, stateless endpoint protection, and role-based authorization are not complete. The current `permitAll()` configuration is temporary and must be replaced before treating the API as secured.

## API Documentation

Base URL for local development:

`http://localhost:8080`

### Authentication APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Register a new rider account with a BCrypt-hashed password |

The login DTOs and JWT token-generation foundation are present, but a login endpoint has not yet been implemented.

### User APIs

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/users` | Retrieve users with pagination and sorting |
| GET | `/api/users/{id}` | Retrieve a user by ID |
| POST | `/api/users` | Create a user |
| PUT | `/api/users/{id}` | Fully update a user |
| PATCH | `/api/users/{id}` | Partially update a user |
| DELETE | `/api/users/{id}` | Delete a user |
| GET | `/api/users/search/name?name={name}` | Search users by name |
| GET | `/api/users/search/email?email={email}` | Search users by email |

### Driver APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/drivers` | Register a driver |
| GET | `/api/drivers` | Retrieve all drivers |
| GET | `/api/drivers/{driverId}` | Retrieve a driver by ID |
| PUT | `/api/drivers/{driverId}` | Update driver details |
| PATCH | `/api/drivers/{driverId}/status?status={status}` | Update driver availability |

### Vehicle APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/vehicles` | Register a vehicle |
| GET | `/api/vehicles` | Retrieve all vehicles |
| GET | `/api/vehicles/{id}` | Retrieve a vehicle by ID |
| PUT | `/api/vehicles/{id}` | Update vehicle details |
| DELETE | `/api/vehicles/{id}` | Delete a vehicle if it is not assigned |

### Ride APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/rides` | Create a ride request |
| GET | `/api/rides` | Retrieve all rides |
| GET | `/api/rides/{id}` | Retrieve a ride by ID |
| GET | `/api/rides/rider/{riderId}` | Retrieve rides belonging to a rider |
| GET | `/api/rides/driver/{driverId}` | Retrieve rides assigned to a driver |
| GET | `/api/rides/status/{status}` | Filter rides by status |
| PATCH | `/api/rides/{id}/cancel` | Cancel an eligible ride |
| PATCH | `/api/rides/{rideId}/start` | Start an accepted ride |
| PATCH | `/api/rides/{rideId}/complete` | Complete a ride in progress |

### Ride Offer APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/rides/{rideId}/offers/{driverId}` | Create a ride offer |
| PATCH | `/api/rides/{rideId}/offers/{driverId}/accept` | Accept a pending offer |
| PATCH | `/api/rides/{rideId}/offers/{driverId}/reject` | Reject a pending offer |

The dedicated ride-offer endpoints handle driver acceptance and rejection. There are no active direct ride accept/reject routes in the current `RideController`.

### Utility APIs

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/health` | Return application health status |
| GET | `/api/hello` | Return a simple application availability message |

## Ride Lifecycle

The `RideStatus` enum contains:

- `REQUESTED`
- `ACCEPTED`
- `IN_PROGRESS`
- `COMPLETED`
- `CANCELLED`
- `REJECTED`

### 1. Ride Creation

A rider creates a ride request with pickup and drop-off locations. The service verifies that the rider exists. A new ride begins with `REQUESTED` status and receives its request timestamp automatically before persistence.

### 2. Ride Offer Creation

Endpoint:

`POST /api/rides/{rideId}/offers/{driverId}`

The application checks that:

1. The ride exists.
2. The ride is `REQUESTED` and has no assigned driver.
3. The driver exists and is `AVAILABLE`.
4. The associated user has the `DRIVER` role.
5. An offer for the same ride-driver pair does not already exist.

A successful request creates an offer with `PENDING` status and an automatically populated creation timestamp.

The application also enforces duplicate prevention at the database level through a unique constraint on `(ride_id, driver_id)`.

### 3. Accept a Ride Offer

Endpoint:

`PATCH /api/rides/{rideId}/offers/{driverId}/accept`

When a driver accepts a pending offer:

1. The ride is retrieved with a pessimistic write lock.
2. The ride must still be `REQUESTED` and unassigned.
3. The offer for that ride-driver pair must exist and be `PENDING`.
4. The driver is retrieved with a pessimistic write lock.
5. The driver must still be `AVAILABLE`.
6. The associated user must have the `DRIVER` role.
7. The offer changes to `ACCEPTED`.
8. The driver is assigned to the ride.
9. The ride changes to `ACCEPTED`.
10. The driver changes to `BUSY`.
11. Other pending offers for that ride are marked `EXPIRED`.

The related state changes are managed within a transaction. Locking the ride and driver rows helps serialize competing operations and prevent conflicting assignments.

### 4. Reject a Ride Offer

Endpoint:

`PATCH /api/rides/{rideId}/offers/{driverId}/reject`

Rejecting a pending offer:

- Changes the offer status to `REJECTED`.
- Leaves the ride in `REQUESTED` status if it has not been assigned.
- Does not reject the entire ride request.
- Does not independently change the driver's availability.
- Requires the ride to still be accepting driver responses and the associated user to have the `DRIVER` role.

The driver remains `AVAILABLE` unless another operation changes the driver's state.

### 5. Start a Ride

Endpoint:

`PATCH /api/rides/{rideId}/start`

Only a ride in `ACCEPTED` status can be started.

The service retrieves the ride using a pessimistic write lock before validating its state and changing it to `IN_PROGRESS`.

On success:

- The ride status changes to `IN_PROGRESS`.
- The assigned driver remains `BUSY`.

The ride status update is managed within a transaction. JPA dirty checking persists the managed entity's state change.

Invalid state transitions are rejected.

### 6. Complete a Ride

Endpoint:

`PATCH /api/rides/{rideId}/complete`

Only a ride in `IN_PROGRESS` status with an assigned driver can be completed.

The service:

1. Retrieves the ride using a pessimistic write lock.
2. Validates that the ride is `IN_PROGRESS` and has an assigned driver.
3. Retrieves the assigned driver using a pessimistic write lock.
4. Changes the ride status to `COMPLETED`.
5. Changes the driver's status to `AVAILABLE`.
6. Persists the related state changes within a transaction.

The driver remains associated with the ride for historical reference.

Locking both records helps coordinate concurrent state changes and maintain ride-driver availability consistency.

### 7. Cancel a Ride

Endpoint:

`PATCH /api/rides/{id}/cancel`

Cancellation is permitted for rides in `REQUESTED` or `ACCEPTED` status.

The service:

1. Retrieves the ride using a pessimistic write lock.
2. Validates that the ride can be cancelled.
3. If a driver is assigned, retrieves that driver using a pessimistic write lock.
4. Restores the assigned driver's status to `AVAILABLE`.
5. Changes the ride status to `CANCELLED`.
6. Expires all pending offers associated with the ride.

On successful cancellation:

- The ride status changes to `CANCELLED`.
- If a driver was assigned, that driver's status changes back to `AVAILABLE`.
- All pending offers associated with the ride change to `EXPIRED`.
- Previously rejected offers remain `REJECTED`.
- Attempts to cancel rides in other states are rejected.

Cancellation and pending-offer expiration are coordinated within the transaction.

## Database Design and Integrity

The project uses PostgreSQL with Spring Data JPA, Hibernate, and Flyway.

### Core Relationships

- A `Driver` has a one-to-one relationship with a `User`.
- A `Driver` has a one-to-one relationship with a `Vehicle`.
- A `Ride` belongs to one rider (`User`).
- A ride can have zero or one assigned driver.
- A `RideOffer` belongs to one ride and one driver.
- A ride can have multiple offers over time, while a driver can receive offers for different rides.

### Driver Constraints

The `drivers` entity mapping defines:

- `user_id`: `NOT NULL` and `UNIQUE`.
- `vehicle_id`: `NOT NULL` and `UNIQUE`.
- `license_number`: `NOT NULL` and `UNIQUE`.
- `status`: `NOT NULL`.

### Vehicle and User Constraints

- Vehicle registration number is required and unique.
- User email and phone are mapped as unique columns.
- Foreign keys maintain the relationships between drivers, users, vehicles, rides, and ride offers.

### Ride Indexes

Indexes have been added and verified in the development PostgreSQL database for frequently queried ride columns:

- `rider_id` — supports rider-specific ride retrieval.
- `driver_id` — supports driver-specific ride retrieval.
- `status` — supports status-based filtering.

PostgreSQL uses B-tree indexes by default for ordinary indexes unless another index type is specified. Indexes can improve lookups but add storage and write overhead.

### Ride Offer Constraints

The `ride_offers` table mapping defines a named uniqueness constraint on `(ride_id, driver_id)` to prevent duplicate offers for the same ride-driver pair.

This is a database-level safeguard in addition to the duplicate check performed by the service layer.

### Schema Management with Flyway

Flyway is responsible for versioned database schema changes.

The initial migration is located at:

`src/main/resources/db/migration/V1__initial_schema.sql`

The migration creates the initial application schema, including:

- `users`
- `vehicles`
- `drivers`
- `rides`
- `ride_offers`
- Foreign key, unique, and CHECK constraints.
- Indexes on frequently queried ride columns.

Flyway maintains a `flyway_schema_history` table to record applied migrations and database version information.

The application configuration uses:

```properties
spring.flyway.enabled=true
spring.flyway.baseline-on-migrate=true
spring.flyway.baseline-version=1

spring.jpa.hibernate.ddl-auto=validate
```

**Existing database:** The development PostgreSQL database already contained the application tables. It was successfully baselined at version `1`. Flyway created its history table and recorded the baseline without rerunning the initial migration against existing tables.

**Fresh database:** When the application connects to an empty database, Flyway executes `V1__initial_schema.sql` to create the initial schema.

Hibernate is configured with `ddl-auto=validate`. It validates the entity mappings against the database schema instead of automatically creating or updating database tables.

Future schema changes should be introduced through new, versioned Flyway migration files rather than manual database changes or Hibernate schema updates.

## Automated Testing

The project uses **JUnit 5, Mockito, Spring MVC Test / MockMvc, Spring Boot Test, Testcontainers, and AssertJ**.

The latest confirmed full Maven regression run (before the newest authentication and JWT test classes were added) reported:

| Metric | Result |
|---|---:|
| Test classes | 15 |
| Total test methods | **160** |
| Passed | **160** |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

Since that full regression run, focused tests have also passed for:
- `AuthServiceTest` — 3 tests.
- `AuthControllerTest` — 2 tests.
- `JwtServiceTest` — 3 tests.

A new full `mvn clean test` run is still required to publish an updated overall test count.

### Testing Layers

- **Service unit tests:** Mockito isolates service logic and verifies business rules, validation, and error scenarios.
- **Controller tests:** `@WebMvcTest` and MockMvc exercise HTTP-layer behavior without starting the full application.
- **Repository integration test:** `@DataJpaTest` runs against a real PostgreSQL container and verifies persistence, entity relationships, and the ride creation timestamp.
- **Workflow integration tests:** `@SpringBootTest` runs service workflows against PostgreSQL through Testcontainers.
- **HTTP-level integration test:** `@SpringBootTest` with `@AutoConfigureMockMvc` exercises application HTTP endpoints against a PostgreSQL Testcontainers database. It verifies the complete ride lifecycle, from ride creation and offer creation through offer acceptance, ride start, and ride completion.
- **Concurrency integration tests:** Separate threads attempt competing operations against the same ride. The tests verify that only one driver can accept a ride and that concurrent duplicate offer creation does not produce duplicate offers.
- **Database constraint test:** Attempts to insert duplicate ride-driver offers directly and verifies that PostgreSQL rejects the duplicate.
- **Application context test:** Starts the Spring application context using a PostgreSQL Testcontainers database.
- **Migration validation:** Application startup and PostgreSQL-backed tests verify that Flyway migration setup works with the configured database.

### Important Tested Scenarios

- Successful and invalid user, vehicle, and driver operations.
- Missing-resource handling and duplicate-resource conflicts.
- Request validation and controller response behavior.
- Ride creation, retrieval, cancellation, start, and completion.
- Rejection of invalid ride lifecycle transitions.
- Ride-offer creation, duplicate-offer prevention at the service layer, acceptance, rejection, and expiration.
- Driver availability and role validation during offer operations.
- Driver availability updates when a ride is accepted, cancelled, or completed.
- Persistence of rides and their rider relationship in PostgreSQL.
- Complete ride lifecycle and offer-expiration behavior against PostgreSQL.
- HTTP-level ride lifecycle through actual MockMvc requests.
- Verification of HTTP response statuses and response bodies during the ride workflow.
- Verification of persisted ride, offer, and driver states after HTTP operations.
- Competing offer acceptance attempts against the same ride using concurrent threads.
- Concurrent attempts to create duplicate offers for the same ride-driver pair.
- Database-level duplicate offer rejection through the PostgreSQL unique constraint.
- Flyway baseline behavior for the existing development database.
- Flyway migration startup against fresh PostgreSQL databases used by Testcontainers.

The PostgreSQL-backed tests use **Testcontainers** with the `postgres:16-alpine` image. Docker must be running when executing the full test suite.

The service-level workflow integration tests invoke the service layer directly. The separate HTTP workflow integration test exercises the application's HTTP endpoints using MockMvc.

### Running Tests

Run the complete test suite:

```bash
mvn clean test
```

Run a specific test class:

```bash
mvn -Dtest=RideOfferServiceTest test
```

Run the service-level workflow integration tests:

```bash
mvn -Dtest=RideWorkflowIntegrationTest test
```

Run the HTTP-level workflow integration test:

```bash
mvn -Dtest=RideWorkflowHttpIntegrationTest test
```

Run an individual test method:

```bash
mvn -Dtest=RideOfferServiceTest#rejectOffer_shouldThrowException_whenOfferIsAlreadyProcessed test
```

**Note:** Testcontainers integration and application-context tests require a working Docker environment.

## Architecture

The project follows a **layered monolithic architecture**.

```text
Client / Postman / Swagger UI
           |
           v
       Controller
           |
           v
         Service
           |
           v
       Repository
           |
           v
        PostgreSQL
```

### Layer Responsibilities

- **Controller:** Handles HTTP requests, path variables, query parameters, request data, and response status codes.
- **Service:** Implements business rules, validates state transitions, coordinates operations, and manages transactions.
- **Repository:** Provides database access through Spring Data JPA.
- **Entity:** Represents persistent domain objects and relational mappings.
- **DTO:** Controls the data accepted by API requests and exposed through API responses.
- **Global exception handler:** Converts application exceptions into structured HTTP error responses.
- **OpenAPI configuration:** Provides API metadata for generated documentation.
- **Flyway:** Manages versioned database schema changes.

### Domain Model

```text
User
 ├── Role: RIDER
 └── Role: DRIVER
       |
       v
     Driver
       |
       v
     Vehicle

User (Rider)
     |
     v
    Ride
      ├── Driver (optional assignment)
      └── RideOffer (multiple offers)
            ├── Driver
            └── Offer Status
```

- `User` represents a person using the platform.
- `Driver` contains driver-specific details, including license information and availability.
- `Vehicle` stores vehicle details and is associated with a driver.
- `Ride` represents a booking request associated with a rider and, optionally, an assigned driver.
- `RideOffer` represents an offer sent to a driver for a particular ride.

The project is currently a **monolithic application, not a microservices architecture**. Microservices, API Gateway, and service discovery are future architectural considerations rather than existing features.

## Project Status

**Status: Core user, driver, vehicle, ride, and ride-offer workflows are implemented. Flyway database migration support is integrated. The security foundation includes Spring Security, BCrypt password hashing, public rider registration, JWT encoder/decoder configuration, and a JWT token-generation service. Login and enforcement of JWT-based authorization are still in progress. The latest confirmed full regression run reported 160 passing tests across 15 test classes; focused authentication and JWT tests added afterward have also passed, but a new full regression run is pending.**

### Implemented

- User create, read, update, partial update, and delete operations.
- User search by name and email.
- User pagination and sorting.
- DTO-based request and response handling.
- Request validation and global exception handling.
- Application-level and database-level uniqueness checks for user email and phone.
- User, driver, vehicle, ride, and ride-offer domain models.
- PostgreSQL persistence and entity relationships.
- Driver registration, retrieval, update, and status update APIs.
- Vehicle create, retrieve, update, and delete APIs.
- Vehicle assignment protection and prevention of deleting an assigned vehicle.
- Ride creation and retrieval.
- Ride filtering by rider, driver, and status.
- Dedicated ride-offer creation, acceptance, and rejection.
- Duplicate ride-offer protection through service validation and a database uniqueness constraint.
- Ride cancellation, start, and completion.
- Pending-offer expiration on ride cancellation and competing-offer expiration on acceptance.
- Driver assignment and availability updates throughout the ride lifecycle.
- Transaction-managed business operations.
- Pessimistic write locking for ride and driver records during ride-offer operations.
- Pessimistic write locking for ride cancellation, ride start, and ride completion.
- Pessimistic write locking for assigned driver updates during cancellation and completion.
- Database constraints and ride indexes.
- Flyway integration and initial versioned database migration.
- Existing PostgreSQL database successfully baselined at version `1`.
- Hibernate schema validation through `ddl-auto=validate`.
- Swagger / OpenAPI integration.
- Manual Postman verification of core workflows.
- PostgreSQL integration tests using Testcontainers.
- Database-level duplicate ride-offer constraint verification.
- Concurrent integration tests for competing ride acceptance and duplicate offer creation.
- HTTP-level ride lifecycle integration testing using MockMvc and PostgreSQL Testcontainers.
- JUnit 5, Mockito, MockMvc, and Testcontainers test suites; the latest confirmed full regression run passed 160 test methods across 15 classes, with additional focused authentication/JWT tests passing afterward.
- Git-based incremental development and GitHub commits.
- Spring Security and OAuth2 Resource Server dependencies.
- BCrypt password encoder configuration and unit tests.
- `password_hash` field and Flyway V2 migration.
- Public user registration endpoint with request validation, duplicate checks, email normalization, and default `RIDER` role.
- BCrypt password hashing during registration; password hashes are excluded from registration responses.
- Registration service and controller unit/slice tests.
- JWT HS256 encoder and decoder configuration using an environment-provided Base64 secret.
- JWT token-generation service with issuer, subject, user ID, role, issue time, and expiration claims.
- Focused JWT generation, claim, and expiration tests.

### In Progress

- Implementing the login endpoint and integrating password verification with JWT issuance.
- Replacing the temporary permit-all security configuration with stateless JWT authentication and endpoint authorization.
- Adding role-based authorization for riders and drivers, including ownership checks for user-specific operations.
- Expanding integration coverage for additional database and transaction edge cases.
- Improving request validation consistency across all controllers.
- Reviewing API response and error-response consistency.

### Planned Improvements

#### 1. Backend Quality and Testing

- Add more integration tests for database and transaction edge cases.
- Review API response and error-response consistency.
- Continue adding edge-case tests as business rules evolve.

#### 2. Security and Authentication

- Complete the login endpoint and authenticate credentials using BCrypt password matching.
- Return JWT access tokens after successful login.
- Enforce stateless authentication and protect private API endpoints.
- Add role-based authorization for riders and drivers.
- Add ownership checks so users can perform only permitted operations on their own rides and accounts.
- Decide how existing accounts without password hashes will be onboarded or prompted to set passwords.
- Secure database credentials and environment-specific configuration.

#### 3. Additional Features

- Fare calculation.
- Ride history and richer filtering.
- Driver discovery and retrieval by availability.
- More complete driver availability management rules.
- Offer expiry based on a configurable timeout and scheduled processing.
- Additional ride and driver business rules as the workflow evolves.

#### 4. Performance and Deployment

- Redis caching where justified by measured access patterns.
- Docker containerization of the application and database.
- CI/CD pipeline.
- Cloud deployment.
- Centralized logging and monitoring.
- API Gateway and service discovery only if the system evolves toward microservices.

## Running Locally

### Prerequisites

- Java 21 or a compatible configured JDK.
- Maven.
- PostgreSQL.
- Docker Desktop or another Docker-compatible runtime (required for Testcontainers-based tests).

### 1. Clone the Repository

```bash
git clone https://github.com/Preyansh13/rideshare-backend.git
cd rideshare-backend
```

### 2. Configure PostgreSQL

Create a PostgreSQL database named `rideshare`, or update the datasource configuration to match your local database.

The application expects these datasource settings:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/rideshare
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
```

Flyway is enabled by default in the application configuration.

For a fresh, empty database, Flyway executes the initial migration automatically.

For an existing non-empty database without Flyway history, the configured baseline settings allow Flyway to baseline it at version `1`. In this case, the initial V1 migration is not executed against the existing tables.

**Important:** Baseline an existing database only after confirming that its schema is compatible with the expected application schema. Do not use baseline settings as a substitute for reviewing an unknown database.

### 3. Configure Database Credentials

The application expects the `DB_USERNAME` and `DB_PASSWORD` environment variables. The authentication configuration also expects `JWT_SECRET`, a Base64-encoded cryptographically random secret of at least 32 bytes. Set these variables before starting the application.

On Windows PowerShell:

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_password"
$env:JWT_SECRET="your_base64_encoded_32_byte_secret"
```

On macOS / Linux:

```bash
export DB_USERNAME=postgres
export DB_PASSWORD=your_password
export JWT_SECRET=your_base64_encoded_32_byte_secret
```

Use the username and password configured for your local PostgreSQL instance.

Do not commit database passwords, JWT signing secrets, API keys, or other secrets. Keep local credentials outside version control. Changing the JWT secret invalidates tokens signed with the previous secret.

### 4. Start the Application

```bash
mvn spring-boot:run
```

On startup:

1. Spring Boot connects to PostgreSQL.
2. Flyway checks the database migration history.
3. Pending migrations are applied when required.
4. Hibernate validates the schema against the entity mappings.
5. The application starts if initialization and validation succeed.

### 5. Explore API Documentation

Start the application and open Swagger UI:

`http://localhost:8080/swagger-ui/index.html`

The generated OpenAPI document is commonly available at:

`http://localhost:8080/v3/api-docs`

### 6. Check Application Health

```http
GET http://localhost:8080/api/health
```

### 7. Test the APIs

Use Postman or Swagger UI to send requests to the locally running application, typically at `http://localhost:8080`.

Example requests:

```http
GET    /api/users?page=0&size=10
GET    /api/users/search/name?name=Rahul
GET    /api/users/search/email?email=example%40mail.com
POST   /api/users
POST   /api/vehicles
POST   /api/drivers
GET    /api/drivers
PATCH  /api/drivers/1/status?status=AVAILABLE
POST   /api/rides
GET    /api/rides/4
GET    /api/rides/rider/8
GET    /api/rides/driver/1
GET    /api/rides/status/REQUESTED
POST   /api/rides/6/offers/3
PATCH  /api/rides/6/offers/3/accept
PATCH  /api/rides/6/offers/3/reject
PATCH  /api/rides/4/start
PATCH  /api/rides/4/complete
PATCH  /api/rides/8/cancel
```

These examples illustrate endpoint formats. Use IDs and states that exist in your own database. A ride offer must be pending to be accepted or rejected, and a ride must be accepted before it can be started.

## Learning Objectives

This project is designed to strengthen practical backend engineering skills, including:

- Java and object-oriented programming.
- Spring Boot REST API development.
- Layered architecture and separation of concerns.
- Spring Data JPA and Hibernate.
- PostgreSQL relationships, constraints, and indexing.
- Flyway database migrations and schema versioning.
- DTOs, validation, and exception handling.
- Spring Security configuration, BCrypt password hashing, and JWT fundamentals.
- Transaction management and JPA dirty checking.
- State machines and business-rule validation.
- Ride assignment and driver availability management.
- Ride-offer lifecycle modeling.
- Pessimistic database locking and concurrency fundamentals.
- Unit and MVC-slice testing with JUnit 5, Mockito, and MockMvc.
- PostgreSQL integration testing with Testcontainers.
- HTTP-level integration testing of REST workflows.
- Database constraint testing.
- Concurrent workflow testing.
- API testing, debugging, and error handling.
- Git-based incremental development.
- Backend integration testing and system design fundamentals.