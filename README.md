
## Technologies

- Java 17
- Spring Boot
- Spring Cloud Netflix Eureka
- Spring Cloud Gateway
- RabbitMQ
- H2 Database
- Maven
- Docker

## Services

| Service | Port |
|---|---:|
| Eureka Server | 8761 |
| API Gateway | 8080 |
| Customer Service | 8081 |
| Warehouse Service | 8082 |
| Notification Service | 8083 |
| RabbitMQ | 5672 |
| RabbitMQ Management | 15672 |

## Prerequisites

- Java 17
- Docker
- Git

## Running the project

Clone the repository:

```bash
git clone https://github.com/andrej4771/parcel-tracking-system.git
cd parcel-tracking-system
```

### 1. Start RabbitMQ

For the first startup:

```bash
docker run -d --name rabbitmq --hostname rabbitmq \
  -p 127.0.0.1:5672:5672 \
  -p 127.0.0.1:15672:15672 \
  -v rabbitmq-data:/var/lib/rabbitmq \
  rabbitmq:4-management
```

If the container already exists:

```bash
docker start rabbitmq
```

Management dashboard: http://localhost:15672

Local development credentials: `guest` / `guest`

### 2. Start Eureka Server

```bash
cd eureka-server
./mvnw spring-boot:run
```

Dashboard: http://localhost:8761

### 3. Start API Gateway

Open a new terminal from the repository root:

```bash
cd api-gateway
./mvnw spring-boot:run
```

### 4. Start Warehouse Service

Open a new terminal from the repository root:

```bash
cd warehouse-service
./mvnw spring-boot:run
```

### 5. Start Customer and Notification Services

Once their implementations are merged, start each service in a separate terminal using its Maven wrapper.

## Testing the Warehouse API

Register a shipment:

```bash
curl -i -X POST http://localhost:8080/api/warehouse/shipments \
  -H "Content-Type: application/json" \
  -d '{
    "recipientName": "Marko Markov",
    "address": "Centar, Skopje",
    "email": "marko@example.com",
    "location": "Skopje Warehouse"
  }'
```

Update shipment tracking:

```bash
curl -i -X PUT \
  http://localhost:8080/api/warehouse/shipments/MK00001/tracking \
  -H "Content-Type: application/json" \
  -d '{
    "status": "IN_TRANSIT",
    "location": "Kumanovo"
  }'
```

Replace `MK00001` with the tracking number returned during registration.

##Invalid Testing

1. Non existent package
curl -i -X PUT \
  http://localhost:8080/api/warehouse/shipments/MK99999/tracking \
  -H "Content-Type: application/json" \
  -d '{
    "status": "IN_TRANSIT",
    "location": "Ohrid"
  }'

2. Invalid data
curl -i -X PUT \
  http://localhost:8080/api/warehouse/shipments/MK00002/tracking \
  -H "Content-Type: application/json" \
  -d '{
    "status": "",
    "location": "Ohrid"
  }'
