# parkinglot-service

Manages parking lot registration, details, and real-time availability for the ParkEase platform.

## Port
`8082`

## Tech Stack
- Spring Boot 3
- MySQL (`parkease_parkinglot` database)
- Redis (caching with `@Cacheable`, `@CachePut`, `@CacheEvict`)
- RabbitMQ (event-driven spot count sync)
- Spring Security + JWT
- Eureka Client
- Swagger / OpenAPI 3

## Key Endpoints

| Method | Path | Role | Description |
|--------|------|------|-------------|
| POST | `/api/v1/lots` | LOT_MANAGER / ADMIN | Register a new lot |
| PUT | `/api/v1/lots/{id}` | LOT_MANAGER / ADMIN | Update lot details |
| DELETE | `/api/v1/lots/{id}` | LOT_MANAGER / ADMIN | Soft-delete (status → CLOSED) |
| GET | `/api/v1/lots` | Public | All active lots (paginated) |
| GET | `/api/v1/lots/{id}` | Public | Get lot by ID |
| GET | `/api/v1/lots/city/{city}` | Public | Filter by city |
| GET | `/api/v1/lots/search?keyword=` | Public | Keyword search |
| GET | `/api/v1/lots/available` | Public | Lots with open spots |
| GET | `/api/v1/lots/my-lots` | LOT_MANAGER / ADMIN | Lots owned by current manager |

## Redis Cache Keys
| Cache Name | TTL | Key Pattern |
|-----------|-----|-------------|
| `lot` | 30 min | `{id}` |
| `lots` | 5 min | `active:{page}:{size}`, `city:{city}:{page}` |
| `availableLots` | 2 min | `{page}:{size}` |

## RabbitMQ
- **Exchange:** `parkease.exchange`
- **Publishes:** `lot.created` (routing key) → `notification.queue`, `analytics.queue`
- **Consumes:** `analytics.queue` for `SpotCountUpdateEvent` from `booking-service`

## Swagger UI
`http://localhost:8082/swagger-ui.html`

## Sample Create Request
```json
{
  "name": "Downtown Central Parking",
  "address": "123 MG Road",
  "city": "Agra",
  "state": "Uttar Pradesh",
  "zipCode": "282001",
  "latitude": 27.1767,
  "longitude": 78.0081,
  "totalSpots": 200,
  "hourlyRate": 50.00,
  "dailyRate": 400.00,
  "openingTime": "06:00",
  "closingTime": "23:00",
  "description": "Spacious multi-level parking near city center",
  "hasEvCharging": false,
  "hasCctv": true,
  "hasCoveredParking": false
}
```

## Spot Count Flow
```
booking-service publishes SpotCountUpdateEvent
        ↓
parkinglot-service consumer receives it on analytics.queue
        ↓
Atomic SQL UPDATE: availableSpots = availableSpots + delta
        ↓
Redis cache evicted → next read reflects fresh count
```
