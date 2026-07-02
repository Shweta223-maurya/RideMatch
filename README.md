# 🚖 RideMatch

A scalable ride-match inspired by ride-hailing platforms like Uber and Ola.

The project is built using Java, Spring Boot, PostgreSQL and Redis, with JWT authentication and geospatial driver matching using Redis GEO.

---

# Features

- Rider Registration & Login
- Driver Registration & Login
- JWT Authentication & Authorization
- Driver Status Management (ONLINE / OFFLINE)
- Driver Location Updates
- Ride Request Creation
- Nearest Driver Matching using Redis GEO
- Ride Persistence using PostgreSQL
- Active Ride Caching in Redis
- REST APIs with Swagger Documentation

---

# Tech Stack

- Java 21
- Spring Boot
- Spring Security
- PostgreSQL
- Redis
- Redis GEO
- Spring Data JPA
- Maven
- Swagger / OpenAPI
---

# Project Structure

```
src
 ├── auth
 ├── config
 ├── common
 ├── driver
 ├── matching
 ├── ride
 ├── rider
 └── user
```

---

# APIs

## Authentication

- POST /api/v1/auth/riders/register
- POST /api/v1/auth/drivers/register
- POST /api/v1/auth/login

---

## Driver APIs

- GET /api/v1/drivers/me
- PUT /api/v1/drivers/me/status
- PUT /api/v1/drivers/me/location

---

## Ride APIs

- POST /api/v1/rides
- GET /api/v1/rides/{rideId}

---

# Redis Usage

Redis is used for:

- Driver Availability Cache
- Active Ride Cache
- Geospatial Driver Index using Redis GEO

Instead of scanning every driver to find the nearest one, the project leverages Redis GEO indexing for efficient geospatial lookup.

---

# Running the Project

## PostgreSQL

Create database

```
ride_matching
```

---

## Redis

```
brew services start redis
```

Verify

```
redis-cli ping
```

---

## Run

```
mvn spring-boot:run
```

Swagger

```
http://localhost:8080/swagger-ui.html
```
