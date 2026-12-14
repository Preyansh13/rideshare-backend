# RideShare Backend

A ride-sharing backend built with **Java 21, Spring Boot, Spring Data JPA, Flyway, PostgreSQL, and Spring Security**.

The project follows a layered monolithic architecture and implements user, driver, and vehicle management, ride lifecycle management, ride offers, password hashing, JWT-based authentication, role-based and ownership-based authorization, and protected API endpoints.

The goal is to demonstrate practical backend engineering concepts, including REST API design, relational database modeling, validation, transaction management, pessimistic database locking, concurrency control, database migrations, authentication and authorization, business-rule enforcement, automated testing, PostgreSQL integration testing, HTTP-level workflow and security testing, and Git-based development.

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
| Security | Spring Security, OAuth2 Resource Server, JWT, BCrypt, method-level security |
| JWT Implementation | Spring Security Nimbus |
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
- User roles: `RIDER`, `DRIVER`, and `ADMIN`.
- BCrypt password hashing; plain-text passwords are not stored.
- Search users independently by name and email (ADMIN only).
- Pagination and sorting through Spring Data `Pageable`.
- Validation for names, email addresses, and phone numbers.
- Structured exception handling for missing users and duplicate user details.
- Automatic `RIDER` role assignment during registration and ordinary user creation.
- Automatic promotion to the `DRIVER` role during driver registration.

### 2. Driver Management

- Register a driver using an existing user, vehicle, and driving license number.
- Users can only register themselves as drivers (an ADMIN may register anyone), which prevents promoting another user to `DRIVER`.
- Retrieve all drivers (ADMIN only) or a driver by ID (that driver or an ADMIN).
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
- Reading, updating, or deleting a vehicle is limited to the driver it is assigned to, or an ADMIN.

### 4. Ride Management

- Create and retrieve ride requests.
- Retrieve rides by ID, rider ID, and driver ID.
- Filter rides by status (ADMIN only).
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
- Ride creation derives the rider identity from the authenticated JWT rather than accepting a rider ID from the request.
- Pessimistic write locking for ride state transitions involving cancellation, starting, and completion.
- Pessimistic write locking for assigned driver updates during cancellation and completion.
- Only the ride's rider can cancel it, and only the assigned driver can start or complete it (an ADMIN can do either).

### 5. Ride Offer Management

A dedicated offer workflow allows drivers to receive offers for requested rides and accept or reject them independently of the overall ride request.

- Create a ride offer for a specific driver (ride's rider or ADMIN).
- Accept a pending offer and assign the driver to the ride (the addressed driver or ADMIN).
- Reject an offer without rejecting the entire ride request (the addressed driver or ADMIN).
- Track offer states using `RideOfferStatus`.
- Prevent duplicate offers for the same ride-driver pair through application-level validation and a database uniqueness constraint.
- Validate ride status, driver availability, user role, and offer status before processing an offer.
- Use transaction management and pessimistic write locks on ride and driver records during offer operations.
- Expire other pending offers when a driver accepts a ride.
- Expire pending offers when the associated ride is cancelled.
- Keep rejected offers distinct from expired offers.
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
- HTTP `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`, and `409 Conflict` handling.
- Database constraint violation handling.
- Custom exceptions for missing users, drivers, vehicles, and rides.
- Business-rule validation for ride and offer lifecycle transitions.
- Rejection of invalid repeated state transitions, such as starting an already-started ride or accepting an offer that is no longer pending.

### 7. Authentication and Security

Authentication is implemented using Spring Security and JWT-based stateless authentication. Authorization combines role-based rules and database-verified ownership checks.

**Password security**

- BCrypt password encoder configured through a Spring `PasswordEncoder` bean.
- Password hashes stored in the `password_hash` database column.
- Flyway V2 migration adds the password-hash column.
- Password hashes are never included in registration or login responses.
- Existing password-hash column is nullable to preserve records created before authentication was introduced.

**Registration and login**

- Public rider registration through `POST /api/auth/register`.
- Login through `POST /api/auth/login`.
- Registration validates name, email, phone, and password.
- Email addresses are normalized before persistence and authentication.
- Duplicate email and phone checks during registration.
- New registrations receive the `RIDER` role.
- Passwords are hashed using BCrypt before storage.
- Login verifies credentials using BCrypt password matching.
- Invalid login credentials produce a generic authentication error.
- Successful login returns a signed JWT access token and its token type.

**JWT implementation**

- HS256 JWT signing and verification using Spring Security's Nimbus implementation.
- `JwtConfig` provides JWT encoder and decoder beans.
- `JwtService` generates signed JWTs.
- Tokens contain:
    - Issuer
    - Subject (user email)
    - User ID
    - User role
    - Issued-at timestamp
    - Expiration timestamp
- JWT expiration is configurable through `app.jwt.expiration`.
- Current token expiration is 3,600,000 milliseconds (one hour).
- Signing secret is supplied through the `JWT_SECRET` environment variable as a Base64-encoded secret.
- The JWT secret is not stored in source control.

**Spring Security configuration**

- Stateless session management using `SessionCreationPolicy.STATELESS`.
- CSRF disabled for the current stateless API configuration.
- Public access to registration and login endpoints.
- Public access to the health endpoint and Swagger/OpenAPI documentation.
- Authentication required for every other endpoint (deny by default).
- OAuth2 Resource Server JWT support validates incoming bearer tokens.
- Custom `JwtAuthenticationConverter` maps the JWT `role` claim to Spring Security authorities using the `ROLE_` prefix.
- Method-level security enabled through `@EnableMethodSecurity`.

**Authorization**

Controllers declare their access rules with `@PreAuthorize`, for example:

```java
@PreAuthorize("hasRole('ADMIN') or @access.isRideRider(#id)")
```

- `hasRole('ADMIN')` gives administrators access to every rule.
- `AccessPolicy` (bean name `access`) holds the ownership checks: `isCurrentUser`, `isRideRider`, `isAssignedDriver`, `isRideParticipant`, `isDriverOwner`, and `isVehicleDriver`.
- Ownership is verified against the **database**, not the JWT `role` claim. A token's role goes stale when a user is promoted to `DRIVER`, but database ownership (for example, the driver profile's user ID) does not.
- Checks use `exists…` queries, so no entities are loaded.
- If the target resource does not exist, the check passes so the service can return `404 Not Found` instead of a misleading `403`.
- Denied requests return `403 Forbidden` through the global exception handler. Missing or invalid tokens return `401 Unauthorized`.
- This closes insecure direct object reference (IDOR) vulnerabilities such as cancelling another rider's ride or accepting another driver's offer.

**Access rules**

| Resource | Rule |
|---|---|
| Users: list and search | ADMIN |
| Users: create (legacy endpoint) | ADMIN |
| Users: get, update, patch, delete | The user themselves (ownership checked in `UserService`) |
| Drivers: register | The user themselves, or ADMIN |
| Drivers: list | ADMIN |
| Drivers: get, update, status | That driver, or ADMIN |
| Vehicles: create | Any authenticated user |
| Vehicles: list | ADMIN |
| Vehicles: get, update, delete | The driver the vehicle is assigned to, or ADMIN |
| Rides: create | Any authenticated user (rider taken from the JWT) |
| Rides: list all, filter by status | ADMIN |
| Rides: get by ID | The ride's rider, its assigned driver, or ADMIN |
| Rides: by rider | That rider, or ADMIN |
| Rides: by driver | That driver, or ADMIN |
| Rides: cancel | The ride's rider, or ADMIN |
| Rides: start, complete | The assigned driver, or ADMIN |
| Offers: create | The ride's rider, or ADMIN |
| Offers: accept, reject | The driver the offer was addressed to, or ADMIN |

**Known limitations**

- Vehicles have no owner column, so an unassigned vehicle can only be managed by an ADMIN, and a vehicle ID could be used by another user when registering as a driver. A dedicated `owner_id` column (new Flyway migration) is the planned fix.
- Any user can currently register themselves as a driver; there is no verification step.
- A role change (for example, promotion to `ADMIN`) takes effect in the JWT only after the user logs in again.

### 8. API Documentation

- Springdoc OpenAPI integration.
- OpenAPI metadata configured for the RideShare Backend API.
- Interactive Swagger UI for exploring and testing endpoints.
- API documentation generated from the application's REST API definitions.
- Swagger UI and OpenAPI documentation are publicly accessible through the security configuration.

### 9. Database Migrations

- Flyway integration for version-controlled database schema management.
- Initial database schema defined in `V1__initial_schema.sql`.
- Password-hash column introduced through `V2__add_password_hash_to_users.sql`.
- `ADMIN` role allowed in the users role check constraint through `V3__allow_admin_role.sql`.
- Migration files stored under `src/main/resources/db/migration`.
- Existing migrations are never edited; every schema change is a new versioned file.
- Flyway manages schema creation and future schema changes.
- Hibernate uses `ddl-auto=validate` to validate entity mappings against the database rather than automatically modifying the schema.
- Existing PostgreSQL database successfully baselined at version `1`.
- Fresh databases execute all migrations automatically.

## API Documentation

Base URL for local development:

`http://localhost:8080`

### Authentication APIs

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| POST | `/api/auth/register` | Register a new rider account | Public |
| POST | `/api/auth/login` | Authenticate credentials and receive a JWT | Public |

Successful login returns an authentication response containing the JWT and token type.

For protected endpoints, include the token in the HTTP Authorization header:

```http
Authorization: Bearer <JWT_TOKEN>
```

### User APIs

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| GET | `/api/users` | Retrieve users with pagination and sorting | ADMIN |
| GET | `/api/users/{id}` | Retrieve a user by ID | Owner |
| POST | `/api/users` | Create a user | ADMIN |
| PUT | `/api/users/{id}` | Fully update a user | Owner |
| PATCH | `/api/users/{id}` | Partially update a user | Owner |
| DELETE | `/api/users/{id}` | Delete a user | Owner |
| GET | `/api/users/search/name?name={name}` | Search users by name | ADMIN |
| GET | `/api/users/search/email?email={email}` | Search users by email | ADMIN |

### Driver APIs

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| POST | `/api/drivers` | Register a driver | Self or ADMIN |
| GET | `/api/drivers` | Retrieve all drivers | ADMIN |
| GET | `/api/drivers/{driverId}` | Retrieve a driver by ID | Driver or ADMIN |
| PUT | `/api/drivers/{driverId}` | Update driver details | Driver or ADMIN |
| PATCH | `/api/drivers/{driverId}/status?status={status}` | Update driver availability | Driver or ADMIN |

### Vehicle APIs

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| POST | `/api/vehicles` | Register a vehicle | Authenticated |
| GET | `/api/vehicles` | Retrieve all vehicles | ADMIN |
| GET | `/api/vehicles/{id}` | Retrieve a vehicle by ID | Assigned driver or ADMIN |
| PUT | `/api/vehicles/{id}` | Update vehicle details | Assigned driver or ADMIN |
| DELETE | `/api/vehicles/{id}` | Delete a vehicle if it is not assigned | Assigned driver or ADMIN |

### Ride APIs

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| POST | `/api/rides` | Create a ride request for the authenticated user | Authenticated |
| GET | `/api/rides` | Retrieve all rides | ADMIN |
| GET | `/api/rides/{id}` | Retrieve a ride by ID | Rider, assigned driver, or ADMIN |
| GET | `/api/rides/rider/{riderId}` | Retrieve rides belonging to a rider | That rider or ADMIN |
| GET | `/api/rides/driver/{driverId}` | Retrieve rides assigned to a driver | That driver or ADMIN |
| GET | `/api/rides/status/{status}` | Filter rides by status | ADMIN |
| PATCH | `/api/rides/{id}/cancel` | Cancel an eligible ride | Rider or ADMIN |
| PATCH | `/api/rides/{rideId}/start` | Start an accepted ride | Assigned driver or ADMIN |
| PATCH | `/api/rides/{rideId}/complete` | Complete a ride in progress | Assigned driver or ADMIN |

The ride creation request contains pickup and drop-off locations. The rider ID is obtained from the authenticated JWT.

### Ride Offer APIs

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| POST | `/api/rides/{rideId}/offers/{driverId}` | Create a ride offer | Ride's rider or ADMIN |
| PATCH | `/api/rides/{rideId}/offers/{driverId}/accept` | Accept a pending offer | Addressed driver or ADMIN |
| PATCH | `/api/rides/{rideId}/offers/{driverId}/reject` | Reject a pending offer | Addressed driver or ADMIN |

The dedicated ride-offer endpoints handle driver acceptance and rejection. There are no active direct ride accept/reject routes in the current `RideController`.

### Utility APIs

| Method | Endpoint | Purpose | Access |
|---|---|---|---|
| GET | `/api/health` | Return application health status | Public |
| GET | `/api/hello` | Return a simple application availability message | Authenticated |

Public endpoints are configured in `SecurityConfig`. Per-endpoint role and ownership rules are declared with `@PreAuthorize` on the controllers.

## Ride Lifecycle

The `RideStatus` enum contains:

- `REQUESTED`
- `ACCEPTED`
- `IN_PROGRESS`
- `COMPLETED`
- `CANCELLED`
- `REJECTED`

### 1. Ride Creation

A rider submits pickup and drop-off locations.

The service obtains the authenticated user's JWT from Spring Security's `SecurityContextHolder` and extracts the `userId` claim.

The service then:

1. Retrieves the authenticated rider from the database.
2. Creates a new ride associated with that rider.
3. Sets the initial status to `REQUESTED`.
4. Persists the ride.
5. Returns a ride response.

The request DTO does not accept `riderId`, preventing the client from selecting another user's identity when creating a ride.

### 2. Ride Offer Creation

Endpoint:

`POST /api/rides/{rideId}/offers/{driverId}`

Only the ride's rider (who chooses the driver) or an ADMIN may create the offer.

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

Only the addressed driver or an ADMIN may accept. When a driver accepts a pending offer:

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

Only the addressed driver or an ADMIN may reject. Rejecting a pending offer:

- Changes the offer status to `REJECTED`.
- Leaves the ride in `REQUESTED` status if it has not been assigned.
- Does not reject the entire ride request.
- Does not independently change the driver's availability.
- Requires the ride to still be accepting driver responses and the associated user to have the `DRIVER` role.

The driver remains `AVAILABLE` unless another operation changes the driver's state.

### 5. Start a Ride

Endpoint:

`PATCH /api/rides/{rideId}/start`

Only the assigned driver or an ADMIN may start the ride, and only a ride in `ACCEPTED` status can be started.

The service retrieves the ride using a pessimistic write lock before validating its state and changing it to `IN_PROGRESS`.

On success:

- The ride status changes to `IN_PROGRESS`.
- The assigned driver remains `BUSY`.

The ride status update is managed within a transaction. JPA dirty checking persists the managed entity's state change.

Invalid state transitions are rejected.

### 6. Complete a Ride

Endpoint:

`PATCH /api/rides/{rideId}/complete`

Only the assigned driver or an ADMIN may complete the ride. Only a ride in `IN_PROGRESS` status with an assigned driver can be completed.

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

Only the ride's rider or an ADMIN may cancel. Cancellation is permitted for rides in `REQUESTED` or `ACCEPTED` status.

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
- The `users.role` column is restricted to `RIDER`, `DRIVER`, and `ADMIN` by a CHECK constraint.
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

Migrations:

- `V1__initial_schema.sql` — creates the initial application schema.
- `V2__add_password_hash_to_users.sql` — adds the password-hash column to users.
- `V3__allow_admin_role.sql` — replaces the role CHECK constraint so that `ADMIN` is a valid role.

The initial migration creates the core application schema, including:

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

**Existing database:** The development PostgreSQL database was baselined at version `1`. Flyway created its history table and recorded the baseline without rerunning the initial migration against existing tables. Subsequent migrations are applied normally.

**Fresh database:** When the application connects to an empty database, Flyway executes the available migrations in version order.

Hibernate is configured with `ddl-auto=validate`. It validates the entity mappings against the database schema instead of automatically creating or updating database tables.

Existing migration files must never be edited. Future schema changes should be introduced through new, versioned Flyway migration files rather than manual database changes or Hibernate schema updates.

## Automated Testing

The project uses **JUnit 5, Mockito, Spring MVC Test / MockMvc, Spring Boot Test, Testcontainers, and AssertJ**.

The full regression suite passes using:

```bash
mvn clean test
```

The exact test count should be taken from the latest Maven Surefire summary rather than an earlier test run.

### Testing Layers

- **Service unit tests:** Mockito isolates service logic and verifies business rules, validation, and error scenarios.
- **Controller tests:** `@WebMvcTest` and MockMvc exercise HTTP-layer behavior without starting the full application. Method-level security is not enforced in these slice tests.
- **Authorization policy unit tests:** `AccessPolicyTest` verifies every ownership rule, including the missing-resource and unauthenticated cases.
- **Repository integration test:** `@DataJpaTest` runs against a real PostgreSQL container and verifies persistence, entity relationships, and the ride creation timestamp.
- **Workflow integration tests:** `@SpringBootTest` runs service workflows against PostgreSQL through Testcontainers.
- **HTTP-level integration tests:** `@SpringBootTest` with `@AutoConfigureMockMvc` exercises application HTTP endpoints against a PostgreSQL Testcontainers database.
- **Security integration tests:** `SecurityAuthorizationHttpIntegrationTest` verifies the real security wiring: `401` without a token, `403` for non-admins and non-owners, success for owners and admins, and that a forbidden request changes nothing in the database.
- **Concurrency integration tests:** Separate threads attempt competing operations against the same ride. The tests verify that only one driver can accept a ride and that concurrent duplicate offer creation does not produce duplicate offers.
- **Database constraint test:** Attempts to insert duplicate ride-driver offers directly and verifies that PostgreSQL rejects the duplicate.
- **Authentication tests:** Verify registration, login, password matching, JWT generation, and token claims.
- **Application context test:** Starts the Spring application context using a PostgreSQL Testcontainers database.
- **Migration validation:** Application startup and PostgreSQL-backed tests verify that all Flyway migrations (including the `ADMIN` role constraint in V3) apply to fresh databases.

### Important Tested Scenarios

- Successful and invalid user, vehicle, and driver operations.
- Missing-resource handling and duplicate-resource conflicts.
- Request validation and controller response behavior.
- BCrypt password encoding and password matching.
- Successful registration and login.
- Invalid login credential handling.
- JWT generation and claim validation.
- Ride creation using authenticated user identity.
- Ride creation, retrieval, cancellation, start, and completion.
- Rejection of invalid ride lifecycle transitions.
- Ride-offer creation, duplicate-offer prevention, acceptance, rejection, and expiration.
- Driver availability and role validation during offer operations.
- Driver availability updates when a ride is accepted, cancelled, or completed.
- Persistence of rides and their rider relationship in PostgreSQL.
- Complete ride lifecycle and offer-expiration behavior against PostgreSQL.
- HTTP-level ride lifecycle through MockMvc requests.
- Verification of HTTP response statuses and response bodies during the ride workflow.
- Verification of persisted ride, offer, and driver states after HTTP operations.
- A rider cannot cancel another rider's ride; a non-assigned driver cannot start a ride.
- A user cannot register another user as a driver, and the victim's role stays unchanged.
- A driver cannot accept an offer addressed to another driver.
- Non-admin users cannot list all rides; admins can.
- The `ADMIN` role can be persisted after migration V3.
- Competing offer acceptance attempts against the same ride using concurrent threads.
- Concurrent attempts to create duplicate offers for the same ride-driver pair.
- Database-level duplicate offer rejection through the PostgreSQL unique constraint.
- Flyway baseline behavior for the existing development database.
- Flyway migration startup against fresh PostgreSQL databases used by Testcontainers.

The PostgreSQL-backed tests use **Testcontainers** with the `postgres:16-alpine` image. Docker must be running when executing the full test suite.

The service-level workflow integration tests invoke the service layer directly, so they bypass controller-level authorization. The HTTP workflow and security tests exercise the full filter chain and method security.

### Test Configuration

Tests use a test-only JWT signing secret defined in `src/test/resources/config/application.properties`. It is loaded in addition to the main `application.properties`, so tests do not need a `JWT_SECRET` environment variable. This value must never be used outside tests.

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

Run the authorization tests:

```bash
mvn -Dtest=AccessPolicyTest,SecurityAuthorizationHttpIntegrationTest test
```

Run authentication tests:

```bash
mvn -Dtest=AuthServiceTest,AuthControllerTest,JwtServiceTest test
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
    Spring Security
    JWT Authentication
    Method Security (@PreAuthorize + AccessPolicy)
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

- **Security layer:** Validates JWT bearer tokens, establishes the authenticated security context, and enforces role and ownership rules before controller methods run.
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
 ├── Role: DRIVER
 └── Role: ADMIN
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

**Status: Core user, driver, vehicle, ride, and ride-offer workflows are implemented. Flyway database migration support is integrated. BCrypt password hashing, rider registration, login, JWT issuance and validation, stateless authentication, and role-based plus ownership-based authorization are implemented across all controllers. The full regression suite passes.**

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
- Flyway integration and versioned database migrations (V1 to V3).
- Existing PostgreSQL database successfully baselined at version `1`.
- Hibernate schema validation through `ddl-auto=validate`.
- Swagger / OpenAPI integration.
- Manual Postman verification of core workflows.
- PostgreSQL integration tests using Testcontainers.
- Database-level duplicate ride-offer constraint verification.
- Concurrent integration tests for competing ride acceptance and duplicate offer creation.
- HTTP-level ride lifecycle integration testing using MockMvc and PostgreSQL Testcontainers.
- JUnit 5, Mockito, MockMvc, and Testcontainers test suites.
- Spring Security and OAuth2 Resource Server integration.
- BCrypt password encoder configuration and tests.
- `password_hash` field and Flyway V2 migration.
- Public rider registration endpoint with request validation, duplicate checks, email normalization, and default `RIDER` role.
- Login endpoint with BCrypt credential verification.
- JWT HS256 encoder and decoder configuration using an environment-provided Base64 secret.
- JWT token-generation service with issuer, subject, user ID, role, issue time, and expiration claims.
- Stateless Spring Security configuration.
- JWT bearer-token validation for protected endpoints.
- Role claim conversion to Spring Security authorities.
- Method-level security enabled.
- Ride creation using the authenticated user's JWT identity.
- `ADMIN` role supported in the database (Flyway V3).
- `@PreAuthorize` rules on every controller combining ADMIN access with ownership checks.
- `AccessPolicy` bean with database-verified ownership checks for users, drivers, vehicles, rides, and offers.
- Prevention of privilege escalation through driver registration.
- Authorization unit tests and PostgreSQL-backed HTTP security integration tests.
- Self-contained test configuration (no environment variable needed to run tests).

### In Progress

- Deciding how existing accounts without password hashes will be onboarded or prompted to set passwords.
- Expanding integration coverage for additional database and transaction edge cases.
- Improving request validation and API response consistency (for example, validation on driver requests).

### Planned Improvements

#### 1. Backend Quality and Testing

- Add more integration tests for database and transaction edge cases.
- Review API response and error-response consistency.
- Continue adding edge-case tests as business rules evolve.

#### 2. Security

- Add an owner column for vehicles through a new Flyway migration, so unassigned vehicles have an owner.
- Add a driver verification step before a user can become a driver.
- Review token expiration, signing-secret rotation, and authentication error handling.
- Return JSON bodies for `401` responses.
- Decide how existing accounts without password hashes will be onboarded.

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

For a fresh, empty database, Flyway executes the available migrations automatically.

For an existing non-empty database without Flyway history, the configured baseline settings allow Flyway to baseline it at version `1`. In this case, the initial V1 migration is not executed against the existing tables, but later migrations (V2, V3) are applied.

**Important:** Baseline an existing database only after confirming that its schema is compatible with the expected application schema. Do not use baseline settings as a substitute for reviewing an unknown database.

**Check before upgrading an existing database:** V3 drops the constraint named `users_role_check`. Confirm that name with `\d users` in `psql`. If your constraint has a different name, adjust V3 before the first run.

### 3. Configure Environment Variables

The application expects:

- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`

`JWT_SECRET` must be a Base64-encoded cryptographically random secret containing at least 32 bytes of key material.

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

The JWT secret must be available to the running application. IntelliJ Run Configuration environment variables are separate from standalone PowerShell sessions, so configure the variables in each environment where you run the application. Automated tests use their own test-only secret and do not need `JWT_SECRET`.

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
5. Spring Security initializes the authentication configuration.
6. The application starts if initialization and validation succeed.

### 5. Explore API Documentation

Start the application and open Swagger UI:

`http://localhost:8080/swagger-ui/index.html`

The generated OpenAPI document is commonly available at:

`http://localhost:8080/v3/api-docs`

### 6. Register and Log In

Register a rider using:

```http
POST /api/auth/register
Content-Type: application/json
```

Example request:

```json
{
  "name": "Rahul Sharma",
  "email": "rahul@example.com",
  "phone": "9876543210",
  "password": "your_secure_password"
}
```

Then authenticate:

```http
POST /api/auth/login
Content-Type: application/json
```

Example request:

```json
{
  "email": "rahul@example.com",
  "password": "your_secure_password"
}
```

A successful login returns a JWT access token.

### 7. Create an Admin for Local Development

There is no public way to create an administrator. For local development:

1. Register normally through `POST /api/auth/register`.
2. Promote the account in PostgreSQL:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'rahul@example.com';
```

3. Log in again. The role is stored inside the JWT at login, so the new role only appears in a new token.

### 8. Access Protected APIs

Include the JWT in the Authorization header:

```http
Authorization: Bearer <JWT_TOKEN>
```

For example:

```http
GET http://localhost:8080/api/users
Authorization: Bearer <ADMIN_JWT_TOKEN>
```

The security configuration permits registration, login, health checks, and Swagger/OpenAPI documentation without authentication. Other API endpoints require a valid JWT, and most also require a specific role or ownership of the target resource (see the access rules above). A request that fails these rules receives `403 Forbidden`.

### 9. Check Application Health

```http
GET http://localhost:8080/api/health
```

### 10. Test the APIs

Use Postman or Swagger UI to send requests to the locally running application, typically at `http://localhost:8080`.

Example endpoint formats:

```http
POST   /api/auth/register
POST   /api/auth/login

GET    /api/users?page=0&size=10
GET    /api/users/search/name?name=Rahul
GET    /api/users/search/email?email=example%40mail.com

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

These examples illustrate endpoint formats. Use IDs and states that exist in your own database, and a token whose user is allowed to perform each operation. A ride offer must be pending to be accepted or rejected, and a ride must be accepted before it can be started.

## Learning Objectives

This project is designed to strengthen practical backend engineering skills, including:

- Java and object-oriented programming.
- Spring Boot REST API development.
- Layered architecture and separation of concerns.
- Spring Data JPA and Hibernate.
- PostgreSQL relationships, constraints, and indexing.
- Flyway database migrations and schema versioning.
- DTOs, validation, and exception handling.
- Spring Security configuration and stateless authentication.
- Role-based and ownership-based authorization, and preventing insecure direct object references (IDOR).
- BCrypt password hashing and JWT fundamentals.
- JWT claims, token validation, and authentication filters.
- Transaction management and JPA dirty checking.
- State machines and business-rule validation.
- Ride assignment and driver availability management.
- Ride-offer lifecycle modeling.
- Pessimistic database locking and concurrency fundamentals.
- Unit and MVC-slice testing with JUnit 5, Mockito, and MockMvc.
- PostgreSQL integration testing with Testcontainers.
- HTTP-level integration and security testing of REST workflows.
- Database constraint testing.
- Concurrent workflow testing.
- API testing, debugging, and error handling.
- Git-based incremental development.
- Backend integration testing and system design fundamentals.