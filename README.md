# Smart Campus Sensor & Room Management API

This project is a JAX-RS RESTful API built for the Smart Campus coursework.
It manages rooms, sensors, and historical sensor readings using in-memory data structures only.

## API overview

Base path:

```text
/api/v1
```

Implemented resources:

- `GET /api/v1` discovery endpoint
- `GET /api/v1/rooms`
- `POST /api/v1/rooms`
- `GET /api/v1/rooms/{roomId}`
- `DELETE /api/v1/rooms/{roomId}`
- `GET /api/v1/sensors`
- `GET /api/v1/sensors?type=CO2`
- `POST /api/v1/sensors`
- `GET /api/v1/sensors/{sensorId}/read`
- `POST /api/v1/sensors/{sensorId}/read`

## Project structure

```text
src/main/java/com/smartcampus/
├── config
├── exception
├── filter
├── model
├── resource
└── store
```

## Technologies used

- Java 8
- Maven
- Jersey 2.32
- JAX-RS
- Apache Tomcat 9

## Build and run instructions

### Option A: NetBeans + Tomcat 9

1. Extract or clone the project.
2. Open NetBeans.
3. Go to **File -> Open Project**.
4. Select this Maven project.
5. Make sure Apache Tomcat 9 is registered in NetBeans.
6. Right-click the project and choose **Run**.
7. NetBeans will build the WAR and deploy it to Tomcat.

### Option B: Maven build

In the project root, run:

```bash
mvn clean package
```

Then deploy the generated WAR file from:

```text
target/smart-campus-api-1.0-SNAPSHOT.war
```

## Sample curl commands

### 1) Discovery endpoint

```bash
curl -X GET http://localhost:8080/smart-campus-api/api/v1
```

### 2) Get all rooms

```bash
curl -X GET http://localhost:8080/smart-campus-api/api/v1/rooms
```

### 3) Create a new room

```bash
curl -X POST http://localhost:8080/smart-campus-api/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{
    "id": "BUS-101",
    "name": "Business Seminar Room",
    "capacity": 60
  }'
```

### 4) Get one room

```bash
curl -X GET http://localhost:8080/smart-campus-api/api/v1/rooms/LIB-301
```

### 5) Attempt to delete a room that still has sensors

```bash
curl -X DELETE http://localhost:8080/smart-campus-api/api/v1/rooms/LIB-301
```

### 6) Create a valid sensor

```bash
curl -X POST http://localhost:8080/smart-campus-api/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{
    "id": "CO2-010",
    "type": "CO2",
    "status": "ACTIVE",
    "currentValue": 399.9,
    "roomId": "BUS-101"
  }'
```

### 7) Create an invalid sensor with a missing room

```bash
curl -X POST http://localhost:8080/smart-campus-api/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{
    "id": "CO2-999",
    "type": "CO2",
    "status": "ACTIVE",
    "currentValue": 401.0,
    "roomId": "UNKNOWN-ROOM"
  }'
```

### 8) Filter sensors by type

```bash
curl -X GET "http://localhost:8080/smart-campus-api/api/v1/sensors?type=CO2"
```

### 9) Get reading history for one sensor

```bash
curl -X GET http://localhost:8080/smart-campus-api/api/v1/sensors/CO2-001/read
```

### 10) Add a reading to an active sensor

```bash
curl -X POST http://localhost:8080/smart-campus-api/api/v1/sensors/CO2-001/read \
  -H "Content-Type: application/json" \
  -d '{
    "value": 431.2
  }'
```

### 11) Add a reading to a maintenance sensor

```bash
curl -X POST http://localhost:8080/smart-campus-api/api/v1/sensors/TEMP-001/read \
  -H "Content-Type: application/json" \
  -d '{
    "value": 24.1
  }'
```

## Error handling summary

The API returns structured JSON responses for:

- `404 Not Found`
- `409 Conflict`
- `422 Unprocessable Entity`
- `403 Forbidden`
- `500 Internal Server Error`

## Notes

- The API intentionally uses in-memory structures only.
- No SQL database is used.
- No Spring Boot or alternative backend framework is used.
- I kept the endpoints focused on the coursework requirements only.

---

## Report answers


## Part 1.1 - Resource lifecycle

By default, JAX-RS resource classes are request-scoped. This means the runtime normally creates a fresh resource instance for each incoming HTTP request rather than reusing a single singleton object for every client call. This is helpful because the resource class itself does not need to hold per-request state between calls.

However, the in-memory data store used by this coursework is shared application state. Even if resource objects are created per request, the maps and lists inside the store are still shared across concurrent requests. For that reason, synchronization is still important. In this project, the shared data structures are protected with synchronized access around compound operations so that actions like creating sensors, deleting rooms, and appending readings do not create race conditions or inconsistent results.

## Part 1.2 - Hypermedia / HATEOAS

Hypermedia is considered an advanced RESTful idea because it allows the API to tell the client where it can go next. Instead of relying only on static external documentation, the response itself includes useful links or resource paths.

This helps client developers because the API becomes easier to discover and navigate. It reduces guesswork, makes versioned APIs easier to evolve, and keeps clients less tightly coupled to hard-coded URLs.

## Part 2.1 - Returning IDs only vs full room objects

Returning only IDs is lighter in terms of payload size, so it saves bandwidth and may be enough when a client only needs references. However, it forces the client to make more follow-up requests to get the actual room details.

Returning full room objects costs more bandwidth, but it is usually more convenient for clients because they receive the complete data in one request. For this coursework, returning full room objects is the better choice because it makes the API easier to test and demonstrates richer JSON responses.

## Part 2.2 - Is DELETE idempotent?

Yes, DELETE is idempotent in principle because the intended end state is the same: the room should not exist anymore.

In this implementation, if the room still contains sensors, the delete request is rejected with a `409 Conflict`, so the room remains unchanged. If the room is empty and the first delete succeeds, the room is removed. A repeated delete for the same room ID would then result in `404 Not Found` because the room is already gone, but the final state is still unchanged. Therefore, the operation is still idempotent because repeating the same request does not keep changing the resource after the first successful deletion.

## Part 3.1 - What happens if the client sends the wrong content type?

The POST methods use `@Consumes(MediaType.APPLICATION_JSON)`, so the API declares that it expects JSON request bodies.

If a client sends `text/plain` or `application/xml` instead, Jersey/JAX-RS will usually reject the request because there is no suitable message body reader for that format on that method. In practice, this typically results in an HTTP `415 Unsupported Media Type` response. This protects the API from trying to deserialize unsupported payload formats into Java objects.

## Part 3.2 - Why use a query parameter for filtering?

A query parameter is usually the better choice for filtering because it keeps the main resource path stable and treats filtering as an optional modifier of the collection request.

For example, `/api/v1/sensors` represents the full sensor collection, and `/api/v1/sensors?type=CO2` means the same collection with a filter applied. This is more flexible and more scalable than creating many custom paths such as `/api/v1/sensors/type/CO2`, especially when multiple filters may be added later.

## Part 4.1 - Benefits of the sub-resource locator pattern

The sub-resource locator pattern improves separation of concerns. Instead of placing every nested path in one very large resource class, the main resource delegates the sensor reading logic to a dedicated `SensorReadingResource` class.

This makes the code easier to read, easier to maintain, and easier to test. It also matches the API structure more naturally because readings belong to a specific sensor context.

## Part 4.2 - Historical data side effect

When a new reading is added, the API appends it to that sensor’s history and also updates the parent sensor’s `currentValue`. This keeps the collection endpoints and nested reading endpoints consistent with each other.

I added this side effect directly inside the shared store logic so both updates happen together in the same synchronized operation.

## Part 5.2 - Why is 422 more accurate than 404 here?

HTTP `422 Unprocessable Entity` is often more accurate in this scenario because the client successfully reached a valid endpoint and sent a syntactically valid JSON request, but the content of that JSON contains a semantic problem.

The missing room is not the requested URL resource itself. Instead, it is a missing dependency referenced inside the payload. That is why `422` describes the error more precisely than `404`, although some APIs still choose `400 Bad Request` for this kind of validation issue.

## Part 5.4 - Why raw stack traces are dangerous

Exposing raw Java stack traces is risky because they reveal internal implementation details that external users should never see.

An attacker could learn class names, package names, method names, file structure hints, framework versions, and even details about business logic paths or null handling weaknesses. In more serious cases, stack traces can also reveal database schema names, internal URLs, library behavior, or exact points where validation is missing. All of this can help an attacker plan more targeted attacks.

## Part 5.5 - Why use filters for logging?

Filters are a better place for logging because logging is a cross-cutting concern. The same request and response tracking logic is needed across many endpoints, not just one method.

Using JAX-RS filters keeps the resource classes focused on business logic while the filter handles shared infrastructure concerns in one place. This reduces duplication, improves consistency, and makes the code easier to maintain.
