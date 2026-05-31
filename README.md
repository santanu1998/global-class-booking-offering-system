# 📚 Global Class Offering Booking System

A production-ready backend service for a global live-learning platform where teachers conduct online classes for students across different countries and timezones.

---

## 📋 Table of Contents

- [Project Overview](#project-overview)
- [Tech Stack](#tech-stack)
- [Architecture Overview](#architecture-overview)
- [Database Schema](#database-schema)
- [API Documentation](#api-documentation)
- [Environment Variables](#environment-variables)
- [Setup & Run Locally](#setup--run-locally)
- [Assumptions Made](#assumptions-made)
- [Concurrency Handling](#concurrency-handling)
- [Timezone Handling](#timezone-handling)
- [Error Handling](#error-handling)

---

## 🌐 Project Overview

This system enables:

- **Teachers** to create courses, schedule offerings (sections/batches), and add sessions.
- **Parents/Students** to browse available offerings, book entire offerings, and view their bookings — all with sessions displayed in their own local timezone.

### Core Entities

| Entity | Description |
|---|---|
| **Teacher** | Creates and manages courses and offerings |
| **Course** | A subject/class (e.g., Python Coding, Art Drawing) |
| **Offering** | A schedulable batch of a course (e.g., Saturday Batch, Evening Batch) |
| **Session** | An actual meeting time slot within an offering |
| **Parent** | Books offerings on behalf of students |
| **Booking** | A confirmed enrollment of a parent in an entire offering |

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.0.6 |
| Build Tool | Gradle (Groovy DSL) |
| Database | MySQL 8+ |
| ORM | Spring Data JPA (Hibernate) |
| Migrations | Flyway |
| Validation | Spring Boot Starter Validation (Jakarta) |
| API Docs | SpringDoc OpenAPI 3.0.2 (Swagger UI) |
| Utilities | Lombok |
| Dev Tools | Spring Boot DevTools |
| Monitoring | Spring Boot Actuator |

---

## 🏗️ Architecture Overview

```
src/main/java/com/undoschool/global_class_offering_booking_system/
│
├── config/
│   └── OpenApiConfig.java              # Swagger/OpenAPI configuration
│
├── controllers/
│   ├── TeacherController.java          # Teacher-facing REST endpoints
│   └── ParentController.java           # Parent/Student-facing REST endpoints
│
├── services/
│   ├── TeacherService.java             # Business logic for teachers
│   └── ParentService.java              # Business logic for parents + booking
│
├── repositories/
│   ├── TeacherRepository.java
│   ├── CourseRepository.java
│   ├── OfferingRepository.java
│   ├── SessionRepository.java
│   ├── ParentRepository.java
│   └── BookingRepository.java
│
├── entities/
│   ├── Teacher.java
│   ├── Course.java
│   ├── Offering.java
│   ├── Session.java
│   ├── Parent.java
│   └── Booking.java
│
├── dto/
│   ├── request/                        # Incoming request payloads
│   └── response/                       # Outgoing response payloads
│
├── enums/
│   ├── OfferingStatus.java             # ACTIVE | CANCELLED
│   └── BookingStatus.java              # CONFIRMED | CANCELLED
│
└── exception/
    ├── GlobalExceptionHandler.java     # Centralised error handling
    ├── ResourceNotFoundException.java
    ├── ConflictException.java
    └── BusinessException.java
```

---

## 🗄️ Database Schema

All datetime fields are stored in **UTC**. Timezone conversion happens at the service layer.

```
┌───────────────────────────────────────────────────────────────────┐
│                         teachers                                  │
│  id | name | email (UNIQUE) | timezone | created_at              │
└─────────────────────────┬─────────────────────────────────────────┘
                          │ 1:N
┌─────────────────────────▼─────────────────────────────────────────┐
│                          courses                                  │
│  id | name | description | teacher_id (FK) | created_at          │
└─────────────────────────┬─────────────────────────────────────────┘
                          │ 1:N
┌─────────────────────────▼─────────────────────────────────────────┐
│                         offerings                                 │
│  id | course_id (FK) | teacher_id (FK) | name | description      │
│  max_capacity | current_enrollment | status | created_at         │
└─────────────────────────┬─────────────────────────────────────────┘
                          │ 1:N
┌─────────────────────────▼─────────────────────────────────────────┐
│                          sessions                                 │
│  id | offering_id (FK) | teacher_id (FK)                         │
│  start_time (UTC) | end_time (UTC) | created_at                  │
└───────────────────────────────────────────────────────────────────┘

┌───────────────────────────────────────────────────────────────────┐
│                          parents                                  │
│  id | name | email (UNIQUE) | timezone | created_at              │
└─────────────────────────┬─────────────────────────────────────────┘
                          │ 1:N
┌─────────────────────────▼─────────────────────────────────────────┐
│                          bookings                                 │
│  id | parent_id (FK) | offering_id (FK) | status | version       │
│  booked_at                                                        │
└───────────────────────────────────────────────────────────────────┘
```

### Key Design Decisions

- `sessions.start_time` and `sessions.end_time` use `DATETIME(6)` (microsecond precision) and are always stored in **UTC**.
- `bookings.version` is an **optimistic lock** field for safe concurrent updates.
- `offerings.current_enrollment` is incremented atomically via a conditional SQL `UPDATE` to prevent race conditions on capacity.
- Indexes on `teacher_id`, `offering_id`, `status`, and `(start_time, end_time)` for query performance.

---

## 📡 API Documentation

### Base URL

```
http://localhost:8080
```

### Interactive Docs (Swagger UI)

```
http://localhost:8080/swagger-ui.html
```

---

### 🎓 Teacher APIs

#### 1. Create Teacher
```
POST /api/teachers
```
**Request Body:**
```json
{
  "name": "Rajesh Kumar",
  "email": "rajesh@example.com",
  "timezone": "Asia/Kolkata"
}
```

---

#### 2. Get Teacher Profile
```
GET /api/teachers/{teacherId}
```

---

#### 3. Create Course
```
POST /api/teachers/{teacherId}/courses
```
**Request Body:**
```json
{
  "name": "Python Coding",
  "description": "Learn Python from scratch"
}
```

---

#### 4. Create Offering
```
POST /api/teachers/{teacherId}/offerings
```
**Request Body:**
```json
{
  "courseId": 1,
  "name": "Saturday Batch",
  "description": "Weekend batch for working professionals",
  "maxCapacity": 20
}
```

---

#### 5. Add Session to Offering
```
POST /api/teachers/{teacherId}/offerings/{offeringId}/sessions
```
**Request Body:**
```json
{
  "startDateTime": "2025-06-07T18:00:00",
  "endDateTime":   "2025-06-07T19:00:00"
}
```
> Times are provided in the **teacher's local timezone** (derived from their profile). The system converts to UTC automatically.

---

#### 6. Get Teacher Offerings
```
GET /api/teachers/{teacherId}/offerings
```
> Returns all offerings with sessions displayed in the **teacher's own timezone**.

---

### 👨‍👩‍👧 Parent APIs

#### 7. Register Parent
```
POST /api/parents
```
**Request Body:**
```json
{
  "name": "Priya Sharma",
  "email": "priya@example.com",
  "timezone": "America/New_York"
}
```

---

#### 8. Get Parent Profile
```
GET /api/parents/{parentId}
```

---

#### 9. Get Available Offerings
```
GET /api/offerings?timezone=Asia/Kolkata
```
> The `timezone` query parameter is **optional** (defaults to UTC). Pass your local timezone to see session times in your own zone.

---

#### 10. Book an Offering
```
POST /api/parents/{parentId}/bookings
```
**Request Body:**
```json
{
  "offeringId": 1
}
```
> Books the **entire offering** (all sessions). Rejects if any session conflicts with existing bookings.

---

#### 11. Get Parent Bookings
```
GET /api/parents/{parentId}/bookings
```
> Returns all confirmed bookings with session times in the **parent's registered timezone**.

---

## 🔐 Environment Variables

| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | Application port |
| `DB_HOST` | `localhost` | MySQL host |
| `DB_PORT` | `3306` | MySQL port |
| `DB_NAME` | `class_booking_db` | Database name |
| `DB_USERNAME` | `root` | Database user |
| `DB_PASSWORD` | `Santanu@2026` | Database password |

Create a `.env` file or export these before running:

```bash
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=class_booking_db
export DB_USERNAME=root
export DB_PASSWORD=your_password
```

---

## 🚀 Setup & Run Locally

### Prerequisites

- Java 25+ (JDK)
- MySQL 8+
- Gradle (or use the included `./gradlew` wrapper)

### Step 1 — Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/global-class-offering-booking-system.git
cd global-class-offering-booking-system
```

### Step 2 — Create the MySQL Database

```sql
CREATE DATABASE IF NOT EXISTS class_booking_db;
```

> The app will automatically create the schema via Flyway migration on first startup.

### Step 3 — Configure Environment

Edit `src/main/resources/application.yaml` or export environment variables:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/class_booking_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true
    username: root
    password: your_password
```

### Step 4 — Build and Run

**Using Gradle Wrapper (recommended):**

```bash
# On Linux / macOS
./gradlew bootRun

# On Windows
gradlew.bat bootRun
```

**Or build and run the JAR:**

```bash
./gradlew build
java -jar build/libs/global-class-offering-booking-system-0.0.1-SNAPSHOT.jar
```

### Step 5 — Verify the Application

```bash
# Health check
curl http://localhost:8080/actuator/health

# Swagger UI
open http://localhost:8080/swagger-ui.html
```

---

## 💡 Assumptions Made

1. **No Authentication** — Teacher ID and Parent ID are passed directly in path/body. Auth/JWT is out of scope for this assignment.
2. **Offering-level booking** — Parents book an entire offering, not individual sessions. A booking covers all sessions within that offering.
3. **Session times in teacher's timezone** — When a teacher adds sessions, the `startDateTime` and `endDateTime` are always in the **teacher's own registered timezone**.
4. **Active offerings only** — Parents can only view and book offerings with status `ACTIVE`.
5. **Unlimited capacity** — If `maxCapacity` is omitted or `null`, the offering accepts unlimited bookings.
6. **Conflict detection is timezone-agnostic** — Conflict checking is done on raw UTC times stored in the database, so timezone differences between parent and teacher do not cause false positives/negatives.
7. **A parent cannot book the same offering twice** — Duplicate bookings for the same `(parent_id, offering_id)` with status `CONFIRMED` are rejected.
8. **Offerings must have at least one session before they can be booked** — Attempting to book an offering with no sessions returns a `400 Bad Request`.

---

## ⚙️ Concurrency Handling

The booking flow uses a **multi-layer concurrency strategy** to guarantee data consistency:

### Layer 1 — Pessimistic Write Lock on Parent Row
```java
parentRepository.findByIdWithLock(parentId)  // SELECT ... FOR UPDATE
```
All concurrent booking requests from the **same parent** are serialised at the DB level. This prevents two parallel requests from both passing the conflict check before either has committed.

### Layer 2 — Atomic Enrollment Increment
```java
offeringRepository.incrementEnrollmentIfCapacityAvailable(offeringId)
// UPDATE offerings SET current_enrollment = current_enrollment + 1
// WHERE id = ? AND current_enrollment < max_capacity
```
This conditional `UPDATE` ensures that even if two concurrent requests pass the capacity check simultaneously, only one will succeed in incrementing — the other gets `0 rows affected` and is rejected.

### Layer 3 — Optimistic Lock on Booking
The `Booking` entity has a `@Version` field that acts as an additional safety net, preventing accidental double-writes to the same booking row.

### Result
- Multiple parents booking the **same offering** simultaneously are handled correctly (capacity is enforced atomically).
- A single parent attempting **overlapping bookings** through multiple concurrent requests is blocked by the pessimistic lock on the parent row.

---

## 🌍 Timezone Handling

### Storage
All session times are stored in **UTC** in the database (`DATETIME(6)` columns with `serverTimezone=UTC` in the JDBC URL).

### Teacher Input
When a teacher adds a session, they provide `startDateTime` and `endDateTime` as local times (no timezone suffix). The service reads the teacher's registered IANA timezone from their profile and converts to UTC:

```
"2025-06-07T18:00:00" (Asia/Kolkata, IST = UTC+5:30)
→ stored as 2025-06-07T12:30:00Z in the DB
```

### Parent View
When parents browse offerings or view their bookings, session times are converted from UTC to the requested timezone at the response-mapping layer:

```
2025-06-07T12:30:00Z (UTC)
→ displayed as 2025-06-07T08:00:00-04:00 (America/New_York, EDT)
```

### API Response Shape
Each `SessionResponse` includes both representations:
```json
{
  "startTimeUtc":   "2025-06-07T12:30:00Z",
  "endTimeUtc":     "2025-06-07T13:30:00Z",
  "startTimeLocal": "2025-06-07T18:00:00+05:30",
  "endTimeLocal":   "2025-06-07T19:00:00+05:30",
  "displayTimezone": "Asia/Kolkata"
}
```

---

## ❌ Error Handling

All errors return a consistent JSON structure:

```json
{
  "success": false,
  "message": "Human-readable error message",
  "data": null,
  "timestamp": "2025-06-07T12:30:00Z"
}
```

| HTTP Status | Scenario |
|---|---|
| `400 Bad Request` | Validation errors, invalid timezone, end time ≤ start time, no sessions |
| `404 Not Found` | Teacher / Parent / Offering / Course not found |
| `409 Conflict` | Duplicate email, duplicate booking, time conflict, offering full |
| `500 Internal Server Error` | Unexpected server errors |

---

## 📊 Actuator Endpoints

```
GET /actuator/health    → Application health
GET /actuator/info      → App info
GET /actuator/metrics   → Metrics
```
