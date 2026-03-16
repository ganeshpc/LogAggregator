# Log Aggregator System

A production-grade log aggregation system with multiple components for collecting, storing, and querying logs from distributed services.

## Architecture Overview

```
┌─────────────────────┐     ┌─────────────────────┐     ┌─────────────────────┐
│  Example Service 1  │────▶│   Log Collector     │────▶│ Log Aggregation     │
│  (Log Generator)    │     │   Service           │     │ Service (Spring)    │
│  Port: 9001         │     │   Port: 8081        │     │ Port: 8080          │
└─────────────────────┘     └─────────────────────┘     └─────────────────────┘
         │                            │                            │
         │  Logs to disk              │  Reads log files           │  REST API
         ▼                            │  Sends via HTTP            │
┌─────────────────────┐               │                            │
│  Example Service 2  │───────────────┘                            │
│  (Payment Simulator)│                                            │
│  Port: 9002         │                                            │
└─────────────────────┘                                            │
                                                                   │
┌─────────────────────┐                                            │
│   CLI Tool          │◀───────────────────────────────────────────┘
│   (TypeScript)      │            Queries logs
└─────────────────────┘
```

## Components

### 1. Log Aggregation Service (Java/Spring Boot)
- **Purpose**: Central service for storing and querying logs
- **Features**:
  - Auto-timestamp assignment for incoming logs
  - REST API for ingestion (single/bulk) and querying
  - Filtering by service name, log level, timestamp, keyword
  - Pagination support
  - H2 in-memory database for local development

### 2. Log Collector Service (Java/Spring Boot)
- **Purpose**: Collect logs from disk and forward to aggregation service
- **Features**:
  - Configurable log source directories via `application.yml`
  - Automatic log file discovery and parsing
  - Batch sending for efficiency
  - Support for multiple log formats (SLF4J, simple)

### 3. CLI Tool (TypeScript)
- **Purpose**: Command-line interface for querying logs
- **Features**:
  - Query by service name, log level, time range
  - Query logs from last X minutes
  - Multiple output formats (table, JSON, pretty)
  - Color-coded log levels

### 4. Example Services (Java/Spring Boot)
- **Example Service 1**: E-commerce simulator generating user activity logs
- **Example Service 2**: Payment processor simulator generating transaction logs
- Both write logs to disk files for collector to pick up

## Prerequisites

- **Java 17+** (for Spring Boot services)
- **Maven 3.8+** (for building Java services)
- **Node.js 18+** (for CLI tool)
- **npm** (for CLI dependencies)

## Quick Start

### 1. Build All Components

```bash
# Build Log Aggregation Service
cd log-aggregation-service && mvn clean package -DskipTests && cd ..

# Build Log Collector Service
cd log-collector-service && mvn clean package -DskipTests && cd ..

# Build Example Services
cd example-service-1 && mvn clean package -DskipTests && cd ..
cd example-service-2 && mvn clean package -DskipTests && cd ..

# Install CLI dependencies
cd cli-tool && npm install && npm run build && cd ..
```

### 2. Create Log Directories

```bash
mkdir -p logs/example-service-1 logs/example-service-2
```

### 3. Start Services (in separate terminals)

**Terminal 1 - Log Aggregation Service:**
```bash
cd log-aggregation-service
mvn spring-boot:run
# Or: java -jar target/log-aggregation-service-1.0.0.jar
```

**Terminal 2 - Log Collector Service:**
```bash
cd log-collector-service
mvn spring-boot:run
# Or: java -jar target/log-collector-service-1.0.0.jar
```

**Terminal 3 - Example Service 1:**
```bash
cd example-service-1
mvn spring-boot:run
# Or: java -jar target/example-service-1-1.0.0.jar
```

**Terminal 4 - Example Service 2:**
```bash
cd example-service-2
mvn spring-boot:run
# Or: java -jar target/example-service-2-1.0.0.jar
```

### 4. Use the CLI Tool

First, build the CLI:
```bash
cd cli-tool
npm install && npm run build
```

**Direct execution (from cli-tool directory):**
```bash
# Query all logs
node dist/index.js query

# Query by service
node dist/index.js service example-service-1

# Query by level
node dist/index.js level ERROR

# Query last 30 minutes
node dist/index.js recent 30

# Query with keyword
node dist/index.js query --keyword payment

# List all services
node dist/index.js services

# Get total count
node dist/index.js count

# JSON output
node dist/index.js query --format json
```

**Or install globally for `log-cli` command anywhere:**
```bash
cd cli-tool
npm run link  # or: npm run build && npm link
# Then use from anywhere:
log-cli query -s example-service-1
log-cli level ERROR
log-cli recent 60
log-cli services
log-cli count
```

**Convenience npm scripts (alternative):**
```bash
npm run query -- -s example-service-1
npm run service -- example-service-1
npm run level -- ERROR
npm run recent -- 60
npm run services
npm run count
```

## API Reference

### Log Aggregation Service (http://localhost:8080)

#### Ingest Single Log
```http
POST /api/v1/logs
Content-Type: application/json

{
  "serviceName": "my-service",
  "logLevel": "INFO",
  "message": "User logged in",
  "timestamp": "2024-01-01T10:00:00",  // Optional - auto-added if omitted
  "sourceFile": "AuthService.java",    // Optional
  "lineNumber": 42,                     // Optional
  "threadName": "http-nio-8080-exec-1"  // Optional
}
```

#### Bulk Ingest
```http
POST /api/v1/logs/bulk
Content-Type: application/json

{
  "logs": [
    { "serviceName": "svc1", "logLevel": "INFO", "message": "msg1" },
    { "serviceName": "svc1", "logLevel": "ERROR", "message": "msg2" }
  ]
}
```

#### Query Logs (with filters)
```http
GET /api/v1/logs?serviceName=my-service&level=ERROR&startTime=2024-01-01T00:00:00&endTime=2024-01-02T00:00:00&lastMinutes=60&keyword=error&page=0&size=50
```

#### Get Recent Logs
```http
GET /api/v1/logs/recent?minutes=60
```

#### Get Services
```http
GET /api/v1/logs/services
```

#### Get Log Count
```http
GET /api/v1/logs/count
```

#### Real-time Log Stream (Server-Sent Events)
```http
GET /api/v1/logs/stream
Accept: text/event-stream
```

Subscribe to real-time log updates. The server will push log entries as they are ingested. Events include:
- `connected` - Initial connection confirmation
- `log` - New log entry (contains full LogEntryResponse)

**Example using JavaScript:**
```javascript
const eventSource = new EventSource('http://localhost:8080/api/v1/logs/stream');

eventSource.addEventListener('connected', (event) => {
  console.log('Connected to log stream');
});

eventSource.addEventListener('log', (event) => {
  const logEntry = JSON.parse(event.data);
  console.log(`[${logEntry.serviceName}] ${logEntry.logLevel}: ${logEntry.message}`);
});

eventSource.onerror = (error) => {
  console.error('SSE error:', error);
  eventSource.close();
};
```

**Example using curl:**
```bash
curl -N http://localhost:8080/api/v1/logs/stream
```

## Configuration

### Log Collector (log-collector-service/src/main/resources/application.yml)

```yaml
collector:
  poll-interval-seconds: 10      # How often to scan for new logs
  max-files-per-scan: 50         # Max files to process per scan
  tail-lines: 1000               # Max lines to read from each file
  log-sources:
    - name: "example-service-1"
      path: "../logs/example-service-1"
      pattern: "*.log"
    - name: "example-service-2"
      path: "../logs/example-service-2"
      pattern: "*.log"
```

### CLI Tool Environment Variables

```bash
export LOG_AGGREGATOR_URL=http://localhost:8080/api/v1
export LOG_CLI_FORMAT=table  # table, json, pretty
```

## Development

### Running Tests

```bash
# Log Aggregation Service tests
cd log-aggregation-service && mvn test

# Log Collector Service tests
cd log-collector-service && mvn test

# CLI tests (if added)
cd cli-tool && npm test
```

### Project Structure

```
LogAggregator/
├── .gitignore
├── README.md
├── log-aggregation-service/     # Spring Boot log storage API
│   ├── pom.xml
│   └── src/main/java/com/logaggregator/
│       ├── LogAggregationServiceApplication.java
│       ├── config/
│       ├── controller/
│       ├── dto/
│       ├── exception/
│       ├── mapper/
│       ├── model/
│       ├── repository/
│       └── service/
├── log-collector-service/       # Spring Boot log file collector
│   ├── pom.xml
│   └── src/main/java/com/logaggregator/collector/
│       ├── LogCollectorServiceApplication.java
│       ├── client/
│       ├── config/
│       ├── dto/
│       ├── parser/
│       ├── scheduler/
│       └── service/
├── cli-tool/                    # TypeScript CLI
│   ├── package.json
│   ├── tsconfig.json
│   └── src/
│       ├── api/
│       ├── types/
│       ├── utils/
│       └── index.ts
├── example-service-1/           # E-commerce log generator
│   ├── pom.xml
│   └── src/main/java/com/example/service1/
├── example-service-2/           # Payment log generator
│   ├── pom.xml
│   └── src/main/java/com/example/service2/
└── logs/                        # Log output directory
    ├── example-service-1/
    └── example-service-2/
```

## Production Considerations

For production deployments:

1. **Database**: Replace H2 with PostgreSQL/MySQL
2. **Security**: Add authentication/authorization (OAuth2, JWT)
3. **Monitoring**: Add Prometheus metrics, distributed tracing
4. **Persistence**: Configure log retention policies
5. **Scaling**: Use message queues (Kafka/RabbitMQ) for high throughput
6. **Docker**: Containerize with proper health checks

## License

MIT License
