# 📡 Fault Management (FM) NBI Flow REST API

> A Spring Boot application that simulates a **Network Management System (NMS)** Fault Management Northbound Interface — logging, querying, clearing, and auto-simulating network fault events.

---

## 📋 Table of Contents

1. [Project Overview](#1-project-overview)
2. [Project Structure](#2-project-structure)
3. [How Each Component Works](#3-how-each-component-works)
4. [API Endpoints](#4-api-endpoints)
5. [How to Run the Project](#5-how-to-run-the-project)
6. [Common Errors and Fixes](#6-common-errors-and-fixes)
7. [Key Concepts Explained Simply](#7-key-concepts-explained-simply)

---

## 1. 🌐 Project Overview

### What is Fault Management?

In any large telecom or IT network, hundreds of routers, switches, and servers run simultaneously. When something breaks — a cable is cut, a CPU is overloaded, or a router becomes unreachable — the system must **detect, record, and alert** engineers immediately.

**Fault Management (FM)** is the subsystem responsible for:
- 🔴 Detecting network problems (faults)
- 📝 Logging them with severity and source
- ✅ Clearing them once resolved

### What is NBI (Northbound Interface)?

An **NBI** is an API that exposes network management capabilities to **external systems** — like dashboards, OSS tools, or operations teams. Think of it as a public-facing window into the network's health.

This project = The **NBI layer** for Fault Management — a REST API that lets any client query and manage faults.

### What This Project Does

| Feature | Description |
|---|---|
| 📥 Fault Logging | Accept fault reports via REST API |
| 🔍 Fault Querying | Retrieve all / active / by-severity faults |
| ✅ Fault Clearing | Mark faults as resolved |
| 🤖 Auto Simulation | Generate random faults every 30 seconds |
| 📊 Summary Stats | Count by total, active, severity |
| 📖 Swagger Docs | Interactive API documentation |
| 🗄️ H2 Database | In-memory storage (no setup needed) |

### 🌍 Real-World Use Case

> **Telecom Scenario:** A network operations center (NOC) runs this system. When a backbone router goes down at 3 AM, the FM system automatically:
> 1. Receives the fault via the NBI API
> 2. Stores it as `CRITICAL / Link Down / Router-Core-01`
> 3. The NOC dashboard queries `/api/faults/active` every 10 seconds
> 4. An engineer ACKs and fixes it → calls `/api/faults/{id}/clear`
> 5. The fault is marked `CLEARED`

---

## 2. 📁 Project Structure

```
fault-management/
│
├── pom.xml                              ← Maven build & dependency config
│
└── src/
    ├── main/
    │   ├── java/com/nms/fm/
    │   │   │
    │   │   ├── FaultManagementApplication.java   ← App entry point
    │   │   │
    │   │   ├── entity/
    │   │   │   └── Fault.java                    ← Data model / DB table
    │   │   │
    │   │   ├── repository/
    │   │   │   └── FaultRepository.java          ← Database operations
    │   │   │
    │   │   ├── service/
    │   │   │   └── FaultService.java             ← Business logic
    │   │   │
    │   │   ├── controller/
    │   │   │   └── FaultController.java          ← REST API endpoints
    │   │   │
    │   │   ├── simulator/
    │   │   │   └── FaultSimulator.java           ← Auto fault generator
    │   │   │
    │   │   ├── exception/
    │   │   │   ├── FaultNotFoundException.java   ← Custom 404 exception
    │   │   │   └── GlobalExceptionHandler.java   ← Centralized error handling
    │   │   │
    │   │   └── config/
    │   │       └── OpenApiConfig.java            ← Swagger configuration
    │   │
    │   └── resources/
    │       └── application.properties            ← All app settings
    │
    └── test/
        └── java/com/nms/fm/
            └── FaultManagementTest.java          ← 24 JUnit 5 tests
```

### File-by-File Explanation

#### `FaultManagementApplication.java`
The **main entry point** of the application. The `main()` method launches the Spring Boot app. The `@SpringBootApplication` annotation auto-configures everything. The `@EnableScheduling` annotation activates the auto fault simulator.

#### `entity/Fault.java`
The **data model**. Represents a single fault record as a Java object AND a database table row. Contains all 7 fields: `id`, `faultType`, `severity`, `source`, `description`, `status`, `timestamp`. The `@PrePersist` method auto-sets `status = ACTIVE` and `timestamp = now()` if not provided.

#### `repository/FaultRepository.java`
The **database access layer**. Extends `JpaRepository` which automatically provides save, findById, findAll, delete — no SQL needed. Custom methods like `findByStatus()` and `findBySeverityIgnoreCase()` are auto-implemented by Spring Data JPA just from the method name.

#### `service/FaultService.java`
The **brain of the application**. All business rules live here:
- Defaults status to `ACTIVE` when logging
- Throws `FaultNotFoundException` when an ID doesn't exist
- Builds the summary map with counts
- All methods are `@Transactional` for data safety

#### `controller/FaultController.java`
The **HTTP layer**. Maps incoming HTTP requests to service methods. Each method is annotated with `@GetMapping`, `@PostMapping`, etc. Returns proper HTTP status codes (201, 200, 204, 404). Has Swagger `@Operation` annotations for documentation.

#### `simulator/FaultSimulator.java`
The **auto fault generator**. The `@Scheduled(fixedRate = 30_000)` annotation makes Spring call `generateRandomFault()` every 30 seconds automatically. It randomly picks from 10 fault types, 4 severities, and 10 network sources, then calls `faultService.logFault()`.

#### `exception/FaultNotFoundException.java`
A **custom exception** class. Thrown by the service when a fault ID doesn't exist in the database. Carries the missing ID for a descriptive error message.

#### `exception/GlobalExceptionHandler.java`
The **centralized error handler**. Uses `@ControllerAdvice` to intercept exceptions thrown anywhere in the app and convert them to clean JSON error responses:
- `FaultNotFoundException` → `404 Not Found`
- Validation errors → `400 Bad Request`
- Anything else → `500 Internal Server Error`

#### `config/OpenApiConfig.java`
Configures the **Swagger UI page** — sets the API title, description, version, and contact information that appears at `http://localhost:8080/swagger-ui.html`.

---

### `application.properties` — Line by Line

```properties
# The port the server starts on
server.port=8080

# Application name (used in logs and monitoring)
spring.application.name=fault-management-nbi

# H2 in-memory database URL
# mem:faultdb = database name is "faultdb", lives in RAM
# DB_CLOSE_DELAY=-1 = keep DB alive as long as app is running
spring.datasource.url=jdbc:h2:mem:faultdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=         # ← blank password for H2

# Hibernate will auto-create the table on start, drop it on stop
spring.jpa.hibernate.ddl-auto=create-drop

# Print SQL queries in the console (useful for debugging)
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Enable the browser-based H2 database console
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console

# Thread pool for the @Scheduled simulator
spring.task.scheduling.pool.size=5

# Log everything in com.nms.fm package at DEBUG level
logging.level.com.nms.fm=DEBUG

# Swagger UI available at /swagger-ui.html
springdoc.swagger-ui.path=/swagger-ui.html
```

---

### `pom.xml` — Key Dependencies

| Dependency | Purpose |
|---|---|
| `spring-boot-starter-web` | Embeds Tomcat, enables REST controllers |
| `spring-boot-starter-data-jpa` | JPA/Hibernate ORM for database operations |
| `h2` | Lightweight in-memory database (no install needed) |
| `spring-boot-starter-validation` | `@NotBlank`, `@Valid` annotations for input checks |
| `springdoc-openapi-starter-webmvc-ui` | Auto-generates Swagger UI from annotations |
| `spring-boot-starter-test` | JUnit 5, MockMvc, AssertJ for testing |
| `spring-boot-maven-plugin` | Packages app as a runnable JAR |

---

## 3. ⚙️ How Each Component Works

### Complete Request Flow

```
┌─────────────────────────────────────────────────────────┐
│                    FAULT CREATION FLOW                  │
└─────────────────────────────────────────────────────────┘

  [Client / Postman / Swagger UI]
         │
         │  POST /api/faults
         │  Body: { faultType, severity, source, ... }
         ▼
  ┌─────────────────────┐
  │   FaultController   │  ← Receives HTTP request
  │  @PostMapping       │    Validates request body (@Valid)
  │  → logFault()       │    Returns HTTP 201 Created
  └────────┬────────────┘
           │ calls
           ▼
  ┌─────────────────────┐
  │    FaultService     │  ← Sets default status = ACTIVE
  │  → logFault()       │    Sets timestamp = now()
  │                     │    Logs to console via SLF4J
  └────────┬────────────┘
           │ calls
           ▼
  ┌─────────────────────┐
  │  FaultRepository    │  ← Spring Data JPA
  │  → save(fault)      │    Runs: INSERT INTO faults ...
  └────────┬────────────┘
           │ persists to
           ▼
  ┌─────────────────────┐
  │    H2 Database      │  ← In-memory SQL table "faults"
  │   (faults table)    │    Row stored with auto-generated ID
  └─────────────────────┘
```

```
┌─────────────────────────────────────────────────────────┐
│                  FAULT RETRIEVAL FLOW                   │
└─────────────────────────────────────────────────────────┘

  [Client]
     │  GET /api/faults/active
     ▼
  [FaultController] → calls getActiveFaults()
     ▼
  [FaultService] → calls findByStatus("ACTIVE")
     ▼
  [FaultRepository] → SELECT * FROM faults WHERE status='ACTIVE'
     ▼
  [H2 Database] → returns matching rows
     ▼
  [FaultService] → returns List<Fault>
     ▼
  [FaultController] → serializes to JSON → HTTP 200 OK
```

```
┌─────────────────────────────────────────────────────────┐
│                AUTO SIMULATOR FLOW                      │
└─────────────────────────────────────────────────────────┘

  Spring Scheduler (background thread)
         │
         │  Every 30 seconds automatically calls:
         ▼
  [FaultSimulator.generateRandomFault()]
         │  Picks random: faultType, severity, source
         │
         ▼
  [FaultService.logFault()]   ← Same path as manual creation
         ▼
  [FaultRepository.save()]
         ▼
  [H2 Database]   ← New row inserted silently in background
```

```
┌─────────────────────────────────────────────────────────┐
│                ERROR HANDLING FLOW                      │
└─────────────────────────────────────────────────────────┘

  GET /api/faults/999 (ID does not exist)
         ▼
  [FaultController] → calls getFaultById(999)
         ▼
  [FaultService] → findById(999) → empty → throws FaultNotFoundException
         ▼
  [GlobalExceptionHandler] → catches exception
         ▼
  Returns JSON: { status: 404, message: "Fault not found with ID: 999" }
```

---

## 4. 🔌 API Endpoints

### Base URL: `http://localhost:8080`

| Method | Endpoint | What It Does | Status Codes |
|--------|----------|--------------|--------------|
| `POST` | `/api/faults` | Log a new fault | 201, 400 |
| `GET` | `/api/faults` | Get all fault logs | 200 |
| `GET` | `/api/faults/{id}` | Get a specific fault by ID | 200, 404 |
| `PUT` | `/api/faults/{id}/clear` | Mark a fault as CLEARED | 200, 404 |
| `DELETE` | `/api/faults/{id}` | Delete a fault permanently | 204, 404 |
| `GET` | `/api/faults/active` | Get only ACTIVE faults | 200 |
| `GET` | `/api/faults/severity/{severity}` | Filter by severity level | 200 |
| `GET` | `/api/faults/summary` | Get total/active/severity counts | 200 |

---

### 📥 POST `/api/faults` — Log a New Fault

**Request Body:**
```json
{
  "faultType": "Link Down",
  "severity": "CRITICAL",
  "source": "Router-Core-01",
  "description": "Core uplink to ISP is down",
  "status": "ACTIVE"
}
```

**Response (201 Created):**
```json
{
  "id": 1,
  "faultType": "Link Down",
  "severity": "CRITICAL",
  "source": "Router-Core-01",
  "description": "Core uplink to ISP is down",
  "status": "ACTIVE",
  "timestamp": "2026-04-26T23:41:51.142686"
}
```

---

### 📋 GET `/api/faults` — Get All Faults

**Response (200 OK):**
```json
[
  {
    "id": 1,
    "faultType": "Link Down",
    "severity": "CRITICAL",
    "source": "Router-Core-01",
    "status": "ACTIVE",
    "timestamp": "2026-04-26T23:41:51"
  },
  {
    "id": 2,
    "faultType": "High CPU",
    "severity": "MAJOR",
    "source": "Switch-Dist-03",
    "status": "CLEARED",
    "timestamp": "2026-04-26T23:42:21"
  }
]
```

---

### 🔍 GET `/api/faults/{id}` — Get Fault by ID

```
GET http://localhost:8080/api/faults/1
```

**Response (200 OK):** Returns the single fault JSON object.

**Response (404 Not Found):**
```json
{
  "timestamp": "2026-04-26T23:45:00",
  "status": 404,
  "error": "Not Found",
  "message": "Fault not found with ID: 999",
  "path": "/api/faults/999"
}
```

---

### ✅ PUT `/api/faults/{id}/clear` — Clear a Fault

```
PUT http://localhost:8080/api/faults/1/clear
```

No request body needed. Updates `status` from `ACTIVE` → `CLEARED`.

**Response (200 OK):**
```json
{
  "id": 1,
  "faultType": "Link Down",
  "severity": "CRITICAL",
  "source": "Router-Core-01",
  "status": "CLEARED",
  "timestamp": "2026-04-26T23:41:51"
}
```

---

### 🗑️ DELETE `/api/faults/{id}` — Delete a Fault

```
DELETE http://localhost:8080/api/faults/1
```

**Response: 204 No Content** (empty body — success)

---

### 🟢 GET `/api/faults/active` — Get Active Faults Only

Returns only faults where `status = "ACTIVE"`.

---

### 🔎 GET `/api/faults/severity/{severity}` — Filter by Severity

```
GET http://localhost:8080/api/faults/severity/CRITICAL
GET http://localhost:8080/api/faults/severity/MAJOR
GET http://localhost:8080/api/faults/severity/MINOR
GET http://localhost:8080/api/faults/severity/WARNING
```

Case-insensitive — `critical`, `CRITICAL`, and `Critical` all work.

---

### 📊 GET `/api/faults/summary` — Fault Summary

**Response (200 OK):**
```json
{
  "totalFaults": 12,
  "activeFaults": 9,
  "clearedFaults": 3,
  "faultsBySeverity": {
    "CRITICAL": 4,
    "MAJOR": 3,
    "MINOR": 3,
    "WARNING": 2
  }
}
```

---

## 5. 🚀 How to Run the Project

### ✅ Prerequisites

**Check Java (need Java 17+):**
```bash
java -version
# Expected: openjdk version "17.x.x" or higher
```

**Check Maven:**
```bash
mvn -version
# Expected: Apache Maven 3.x.x
```

**Check Git (optional, for cloning):**
```bash
git --version
# Expected: git version 2.x.x
```

If any tool is missing:
- **Java 17:** https://adoptium.net
- **Maven:** https://maven.apache.org/download.cgi

---

### Step 1 — Navigate to the Project

```bash
cd /Users/akshat/Desktop/NMS/fault-management
```

---

### Step 2 — Build the Project

```bash
mvn clean install
```

What this does, step by step:

| Phase | What Happens |
|-------|-------------|
| `clean` | Deletes old compiled files in `/target` folder |
| `compile` | Compiles all `.java` files to `.class` bytecode |
| `test` | Runs all 24 JUnit tests automatically |
| `package` | Bundles everything into a runnable `.jar` file |
| `install` | Copies the JAR to your local Maven cache |

✅ You should see: `BUILD SUCCESS`

---

### Step 3 — Run the Application

```bash
mvn spring-boot:run
```

**What happens when you run this:**
1. Spring Boot starts an embedded **Tomcat server** on port 8080
2. Hibernate auto-creates the `faults` table in H2 memory
3. The application banner prints to console
4. After 5 seconds, `FaultSimulator` fires its first random fault
5. Every 30 seconds, another random fault is auto-generated

**You'll see this in the console:**
```
╔══════════════════════════════════════════════════════╗
║      Fault Management NBI Flow REST API              ║
║      Spring Boot Application Started Successfully    ║
║                                                      ║
║  Swagger UI  → http://localhost:8080/swagger-ui.html ║
║  H2 Console  → http://localhost:8080/h2-console      ║
║  API Base    → http://localhost:8080/api/faults      ║
╚══════════════════════════════════════════════════════╝
```

---

### Step 4 — Access H2 Database Console

Open your browser and go to:
```
http://localhost:8080/h2-console
```

**Login credentials:**

| Field | Value |
|-------|-------|
| JDBC URL | `jdbc:h2:mem:faultdb` |
| User Name | `sa` |
| Password | *(leave blank)* |

Click **Connect**, then run SQL to view faults:
```sql
SELECT * FROM FAULTS;
SELECT * FROM FAULTS WHERE STATUS = 'ACTIVE';
SELECT SEVERITY, COUNT(*) FROM FAULTS GROUP BY SEVERITY;
```

---

### Step 5 — Test APIs Using Postman

**Download Postman:** https://www.postman.com/downloads

#### Create a fault (POST):
- Method: `POST`
- URL: `http://localhost:8080/api/faults`
- Headers: `Content-Type: application/json`
- Body (raw JSON):
```json
{
  "faultType": "BGP Session Drop",
  "severity": "CRITICAL",
  "source": "PE-Router-09",
  "description": "BGP peer lost with upstream provider"
}
```

#### Get all faults (GET):
- Method: `GET`
- URL: `http://localhost:8080/api/faults`

#### Clear a fault (PUT):
- Method: `PUT`
- URL: `http://localhost:8080/api/faults/1/clear`
- No body needed

#### Delete a fault (DELETE):
- Method: `DELETE`
- URL: `http://localhost:8080/api/faults/1`

#### Get summary (GET):
- Method: `GET`
- URL: `http://localhost:8080/api/faults/summary`

---

### Step 6 — Access Swagger UI

Open your browser and go to:
```
http://localhost:8080/swagger-ui.html
```

You'll see all 8 endpoints listed. To test an endpoint:
1. Click on an endpoint row (e.g., `POST /api/faults`)
2. Click **"Try it out"** button
3. Fill in the request body
4. Click **"Execute"**
5. See the response below

---

### Step 7 — Run Tests

```bash
mvn test
```

Runs all **24 JUnit 5 tests** covering:
- Service layer (logging, retrieving, clearing, deleting, filtering)
- REST layer via MockMvc (all endpoints + status codes)
- Exception handling (404 propagation)

Expected output:
```
Tests run: 24, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## 6. 🛠️ Common Errors and Fixes

### ❌ Port 8080 Already in Use

**Error:**
```
Web server failed to start. Port 8080 was already in use.
```

**Fix — Find and kill what's using port 8080:**
```bash
# Find the process
lsof -i :8080

# Kill it (replace PID with the number shown)
kill -9 <PID>
```

**Or change the port** in `application.properties`:
```properties
server.port=9090
```

---

### ❌ Maven Not Found

**Error:**
```
mvn: command not found
```

**Fix:**
```bash
# macOS — install via Homebrew
brew install maven

# Verify
mvn -version
```

---

### ❌ Java Version Mismatch

**Error:**
```
Unsupported class file major version 61
```
This means you're running with Java older than 17.

**Fix:**
```bash
# Check current version
java -version

# macOS — install Java 17 via Homebrew
brew install openjdk@17

# Set JAVA_HOME
export JAVA_HOME=$(brew --prefix openjdk@17)
export PATH="$JAVA_HOME/bin:$PATH"
```

---

### ❌ H2 Console Not Opening

**Error:** Browser shows "This site can't be reached" at `/h2-console`

**Fix — Check these in `application.properties`:**
```properties
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

Also make sure the app is actually running (`mvn spring-boot:run` in terminal).

---

### ❌ 404 on API Call — Wrong JDBC URL in H2 Console

**Symptom:** Connected to H2 console but `SELECT * FROM FAULTS` gives "Table not found"

**Fix:** Make sure you use exactly this JDBC URL (not the default):
```
jdbc:h2:mem:faultdb
```

---

### ❌ Tests Fail with "Address Already in Use"

**Fix:** Tests use a **random port** (`RANDOM_PORT` in `@SpringBootTest`) so this shouldn't happen — but if it does, kill any running app instance first.

---

## 7. 📚 Key Concepts Explained Simply

### 🌐 What is a REST API?
A **REST API** is a way for programs to talk to each other over HTTP — the same protocol your browser uses. Instead of returning HTML web pages, a REST API returns **JSON data**. Think of it as a waiter: you send a request (order), it goes to the kitchen (server), and brings back data (food).

---

### ⚡ What is Spring Boot?
**Spring Boot** is a Java framework that makes building web applications fast and easy. It auto-configures an embedded web server (Tomcat), database connections, and much more — so you can focus on writing business logic instead of setup code.

---

### 🗄️ What is H2 Database?
**H2** is a lightweight SQL database written in Java that runs **inside your application's memory** — no separate database server needed. Data lives only while the app is running. Perfect for development and testing. Think of it as a temporary whiteboard that gets erased when the app stops.

---

### 🎮 What is `@RestController`?
A Spring annotation that marks a class as an **HTTP request handler**. It combines `@Controller` (handles web requests) and `@ResponseBody` (automatically converts return values to JSON). Every method in a `@RestController` is mapped to a URL endpoint.

---

### 🧠 What is `@Service`?
A Spring annotation marking a class as a **business logic component**. It's where rules, calculations, and workflows live. Spring auto-detects it and manages its lifecycle. Separating service from controller keeps code clean and testable.

---

### 💾 What is `@Repository`?
A Spring annotation marking a class as a **data access component**. It wraps database operations and translates SQL exceptions into Spring exceptions. When you extend `JpaRepository`, Spring auto-generates all common DB operations (save, findById, findAll, delete) without you writing a single line of SQL.

---

### ⏰ What is `@Scheduled`?
A Spring annotation that tells Spring to **automatically run a method at a fixed time interval** — like a cron job. In this project, `@Scheduled(fixedRate = 30_000)` runs `generateRandomFault()` every 30,000 milliseconds (30 seconds) in a background thread.

---

### 🧪 What is JUnit Testing?
**JUnit 5** is the standard Java testing framework. You write test methods annotated with `@Test` that verify your code behaves correctly. `@SpringBootTest` loads the full application context. `MockMvc` simulates HTTP requests without a real browser. If all assertions pass → test passes; if any fail → test fails with a clear message.

---

### 📖 What is Swagger?
**Swagger (OpenAPI)** automatically generates an interactive web page documenting all your REST API endpoints. Developers can read the docs AND test the APIs directly from the browser — no Postman needed. Available at `http://localhost:8080/swagger-ui.html` when the app is running.

---

## 🔗 Quick Reference

| Resource | URL |
|----------|-----|
| API Base | http://localhost:8080/api/faults |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| H2 Console | http://localhost:8080/h2-console |
| API Docs (JSON) | http://localhost:8080/api-docs |

---

## 👨‍💻 Tech Stack

| Technology | Version | Role |
|------------|---------|------|
| Java | 17 | Language |
| Spring Boot | 3.2.5 | Framework |
| Spring Data JPA | (included) | ORM / DB layer |
| Hibernate | 6.x | JPA implementation |
| H2 Database | (included) | In-memory DB |
| SpringDoc OpenAPI | 2.5.0 | Swagger UI |
| JUnit 5 | (included) | Testing |
| Maven | 3.x | Build tool |

---

*Built as part of the Network Management System (NMS) — Fault Management NBI Flow project.*
