# MLOps Pipeline Management API

A RESTful JAX-RS API built with Jersey 2 and an embedded Grizzly HTTP server.  
All data is stored in-memory using `HashMap` and `ArrayList` — no database required.

---

## API Design Overview

The API exposes three primary resource collections under the versioned base path `/api/v1`:

| Resource | Path |
|---|---|
| Discovery | `GET /api/v1` |
| Workspaces | `/api/v1/workspaces` |
| Models | `/api/v1/models` |
| Metrics (sub-resource) | `/api/v1/models/{modelId}/metrics` |

**Resource hierarchy:**  
A `MLWorkspace` contains zero or more `MachineLearningModel` objects (linked by ID).  
Each `MachineLearningModel` maintains a historical log of `EvaluationMetric` records.

---

## How to Build & Run

### Prerequisites
- Java 11 or higher
- Maven 3.6+

### Steps

```bash
# 1. Clone the repository
git clone https://github.com/YOUR_USERNAME/mlops-api.git
cd mlops-api

# 2. Build the fat JAR
mvn clean package

# 3. Run the server
java -jar target/mlops-api-1.0.0.jar
```

The server starts at **http://localhost:8080/api/v1**  
Press `ENTER` in the terminal to stop.

---

## Sample curl Commands

### 1. Discovery — GET /api/v1
```bash
curl -X GET http://localhost:8080/api/v1 \
  -H "Accept: application/json"
```

### 2. List all workspaces — GET /api/v1/workspaces
```bash
curl -X GET http://localhost:8080/api/v1/workspaces \
  -H "Accept: application/json"
```

### 3. Create a new workspace — POST /api/v1/workspaces
```bash
curl -X POST http://localhost:8080/api/v1/workspaces \
  -H "Content-Type: application/json" \
  -d '{"id":"WSRL-03","teamName":"Reinforcement Learning Lab","storageQuotaGb":200}'
```

### 4. Get a specific workspace — GET /api/v1/workspaces/{id}
```bash
curl -X GET http://localhost:8080/api/v1/workspaces/WSVISION-01 \
  -H "Accept: application/json"
```

### 5. Delete a workspace (fails — has models assigned → 409)
```bash
curl -X DELETE http://localhost:8080/api/v1/workspaces/WSVISION-01
```

### 6. Delete an empty workspace (succeeds → 204)
```bash
curl -X DELETE http://localhost:8080/api/v1/workspaces/WSRL-03
```

### 7. Create a new model — POST /api/v1/models
```bash
curl -X POST http://localhost:8080/api/v1/models \
  -H "Content-Type: application/json" \
  -d '{"framework":"PyTorch","status":"TRAINING","latestAccuracy":0.0,"workspaceId":"WSVISION-01"}'
```

### 8. Filter models by status — GET /api/v1/models?status=DEPLOYED
```bash
curl -X GET "http://localhost:8080/api/v1/models?status=DEPLOYED" \
  -H "Accept: application/json"
```

### 9. Add an evaluation metric — POST /api/v1/models/{modelId}/metrics
```bash
curl -X POST http://localhost:8080/api/v1/models/MOD-8832/metrics \
  -H "Content-Type: application/json" \
  -d '{"accuracyScore":0.95}'
```

### 10. Get all metrics for a model — GET /api/v1/models/{modelId}/metrics
```bash
curl -X GET http://localhost:8080/api/v1/models/MOD-8832/metrics \
  -H "Accept: application/json"
```

### 11. Test 403 — POST metric on a DEPRECATED model
```bash
curl -X POST http://localhost:8080/api/v1/models/MOD-0001/metrics \
  -H "Content-Type: application/json" \
  -d '{"accuracyScore":0.88}'
```

### 12. Test 422 — POST model with non-existent workspaceId
```bash
curl -X POST http://localhost:8080/api/v1/models \
  -H "Content-Type: application/json" \
  -d '{"framework":"TensorFlow","status":"TRAINING","latestAccuracy":0.0,"workspaceId":"DOES-NOT-EXIST"}'
```

### 13. Test 404 — GET a workspace that doesn't exist
```bash
curl -X GET http://localhost:8080/api/v1/workspaces/FAKE-99
```

### 14. HEAD — Check workspace existence without body
```bash
curl -I http://localhost:8080/api/v1/workspaces/WSVISION-01
```

---

## Conceptual Report Answers

### Part 1 — Q1: Role of MessageBodyWriter / Jackson

When a JAX-RS resource method returns a plain Java object (POJO), the framework cannot send it directly over HTTP because HTTP bodies are byte streams. A `MessageBodyWriter` is a JAX-RS interface that handles this conversion. The JAX-RS runtime looks up a registered `MessageBodyWriter` that can handle the return type and the declared `@Produces` media type (e.g., `application/json`).

Jackson (via `jersey-media-json-jackson`) supplies a concrete `MessageBodyWriter` implementation. When registered, it uses Java reflection to inspect the object's fields and getter methods, then serialises them into a JSON string written to the HTTP response's output stream with the correct `Content-Type: application/json` header. Without such a provider, the runtime would have no way to transform the POJO and would throw an error or return an empty body.

---

### Part 1 — Q2: Statelessness and Horizontal Scalability

In the REST architectural style, **statelessness** means that every HTTP request from a client must contain all the information the server needs to fulfil it — session data, authentication tokens, and context must all be embedded in the request itself. The server holds no per-client session state between requests; each request is treated in complete isolation.

This directly enables **horizontal scaling**: because no single server node stores session state for a particular client, any node in a load-balanced cluster can handle any incoming request. You can add or remove server instances at will without worrying about routing a client back to the same machine ("sticky sessions"). If one node fails, another immediately takes over with no data loss.

---

### Part 2 — Q1: Cache-Control Headers on GET /workspaces

`Cache-Control` response headers allow the server to instruct both the client and any intermediary proxies on how to cache a response. For `GET /api/v1/workspaces`, a directive such as `Cache-Control: max-age=60` tells the client the workspace list is valid for 60 seconds. Within that window, the client serves the data from its local cache without any network request, reducing latency to near-zero.

From the server's perspective, this reduces the number of requests it must actually process — cutting unnecessary I/O, serialisation work, and thread usage. A more sophisticated approach using `ETag` and `Last-Modified` headers enables conditional requests (`If-None-Match` / `If-Modified-Since`), where the server simply returns `304 Not Modified` if the resource hasn't changed, saving bandwidth on both sides.

---

### Part 2 — Q2: HEAD Method for Existence Check

The client should use the **`HEAD`** method. `HEAD` is identical to `GET` in that the server processes the request the same way and returns the same status code and headers — but it omits the response body entirely. If the workspace exists the server returns `200 OK`; if not, `404 Not Found`. The client gets confirmation of existence without paying the bandwidth cost of downloading the full JSON representation. This is the precise use case `HEAD` was designed for.

---

### Part 3 — Q1: Server-Generated IDs (Security & Integrity)

**Security:** If clients supply their own IDs, a malicious actor could attempt to overwrite an existing resource by guessing or reusing a known ID, or inject IDs in a predictable sequence that leaks information about system volume. Server-generated UUIDs (`UUID.randomUUID()`) are cryptographically unpredictable and globally unique, eliminating these attack vectors.

**Data Integrity:** Client-generated IDs risk collisions — two clients submitting concurrently could both attempt to create a resource with the same ID, causing one to silently overwrite the other. Server-side generation with a single authoritative source prevents this race condition. It also ensures the ID format conforms to the system's internal contract, since clients cannot be trusted to follow any ID schema.

**Separation of Concerns:** The client's role is to describe *what* resource it wants created. The server's role is to *create* and *identify* it.

---

### Part 3 — Q2: URL Encoding for Special Characters

A URL has a strict syntax where spaces, `&`, `=`, `#`, `+`, and others carry specific structural meaning. If a user sends `?framework=Scikit Learn & Tools` raw, the space would be interpreted as a malformed URL and the `&` would be parsed as a query parameter delimiter, breaking the parameter into two fragments.

The client must **percent-encode** the value: spaces become `%20`, `&` becomes `%26`, producing `?framework=Scikit%20Learn%20%26%20Tools`. This allows arbitrary text data to be safely embedded in a URL without conflicting with the URL's own structural syntax. The JAX-RS framework automatically decodes the percent-encoded value before passing it to the `@QueryParam`-annotated parameter.

---

### Part 4 — Q1: Class-Level vs Method-Level @Produces

Placing `@Produces(MediaType.APPLICATION_JSON)` at the **class level** sets a default content type that applies uniformly to every resource method in the class. This avoids repetition, reduces the chance of forgetting the annotation on a new method, and makes the intent of the resource clear at a glance.

**Method-level override:** Any individual method can declare its own `@Produces` annotation, which takes precedence over the class-level one for that method only. For example, if one endpoint needs to return plain text, it can declare `@Produces(MediaType.TEXT_PLAIN)` while all other methods continue to inherit the class-level JSON default. The JAX-RS runtime applies the most specific annotation it finds — method-level beats class-level during content negotiation.

---

### Part 5 — Q2: Why Validation Failures Must Return 4xx, Not 5xx

HTTP **4xx codes** signal **client errors** — the request was syntactically valid but cannot be fulfilled because of something wrong with the *data the client provided*. The server received and understood the request perfectly; the problem lies with the input.

HTTP **5xx codes** signal **server errors** — something went wrong on the server side that was not the client's fault.

When a client submits a `workspaceId` that does not exist, the server is functioning correctly — it searched, found nothing, and is accurately reporting that the client's reference is invalid. This is entirely the client's fault (bad input), so `422 Unprocessable Entity` is correct. Returning `500` would falsely tell the client that the server crashed, making debugging extremely difficult and violating the semantic contract of HTTP.

---

### Part 5 — Q4: JAX-RS ExceptionMapper Resolution Order

The JAX-RS runtime uses a **most-specific-type-wins** resolution strategy. When an exception is thrown, the runtime walks up the exception's class hierarchy and picks the `ExceptionMapper` whose generic type parameter is the **closest ancestor** of the thrown exception.

For example, if `LinkedWorkspaceNotFoundException` is thrown and there is a registered `ExceptionMapper<LinkedWorkspaceNotFoundException>`, the runtime selects that mapper because it matches the exact type — it is more specific than `ExceptionMapper<Throwable>`. The global catch-all only fires when no more specific mapper exists for the thrown type.

---

### Part 5 — Q5: Metadata from Request/Response Contexts

From **`ContainerRequestContext`**:
1. **Request URI** (`getUriInfo().getRequestUri()`) — the full URL including query parameters, essential for reproducing bugs and identifying which endpoint was hit.
2. **HTTP Method** (`getMethod()`) — `GET`, `POST`, `DELETE`, etc. Combined with the URI, this uniquely identifies the operation being performed.

From **`ContainerResponseContext`**:
1. **HTTP Status Code** (`getStatus()`) — immediately indicates success, client error, or server error, allowing log filtering to only failures.
2. **Response Headers** (`getHeaders()`) — reveals `Content-Type`, `Content-Length`, cache directives, and custom headers, useful for diagnosing serialisation issues.
