# Scalable E-commerce Recommendation Engine

A production-grade recommendation system built with **Java 17**, **Spring Boot 3**, **PostgreSQL**, and **RabbitMQ** that delivers personalized product suggestions using a hybrid of content-based and collaborative filtering algorithms.

---

## Architecture

```
┌───────────────────────────────────────────────────────┐
│                    REST API Layer                      │
│  /api/v1/users  /api/v1/products  /api/v1/recommendations │
└────────────────────────┬──────────────────────────────┘
                         │
┌────────────────────────▼──────────────────────────────┐
│               RecommendationService                    │
│  recordInteraction() ──► persists to DB                │
│                      ──► publishes events to RabbitMQ  │
│  getRecommendations() ─► RecommendationEngine          │
└────────────┬────────────────────────┬─────────────────┘
             │                        │
┌────────────▼──────┐    ┌────────────▼───────────────┐
│  ContentBased     │    │  CollaborativeFilter        │
│  Filter           │    │                             │
│  Cosine similarity│    │  Pearson correlation        │
│  on tag/category  │    │  user-based k-NN            │
│  profile vector   │    │                             │
└───────────────────┘    └────────────────────────────-┘
             │                        │
             └───────────┬────────────┘
                         │
              ┌──────────▼───────────┐
              │  Hybrid Engine       │
              │  score = 0.5*CB +    │
              │          0.5*CF      │
              └──────────────────────┘

RabbitMQ Topology:
  interaction.events  ──► interaction.recorded   ──► InteractionEventConsumer (audit)
  recommendation.events ► recommendation.refresh ──► RecommendationRefreshConsumer (async recompute)
  dlx.events          ──► dlx.failed             (dead-letter sink)
```

## Features

- **Hybrid recommendations**: blends content-based (cosine similarity on tags/category) and collaborative filtering (Pearson correlation between users)
- **Cold-start handling**: falls back to top-rated products for new users with no history
- **Asynchronous pipeline**: interaction recording publishes RabbitMQ events, keeping the API response fast while recommendation refresh runs in the background
- **Dead-letter queue**: failed messages routed to `dlx.failed` for inspection/retry
- **Interaction signals**: VIEW, WISHLIST, ADD_TO_CART, RATING, PURCHASE — each with weighted contribution to the recommendation score

## Tech Stack

| Component        | Technology                    |
|------------------|-------------------------------|
| Language         | Java 17                       |
| Framework        | Spring Boot 3.2                |
| ORM              | Spring Data JPA / Hibernate   |
| Database         | PostgreSQL 16                 |
| Message Broker   | RabbitMQ 3.13                 |
| Build Tool       | Maven                         |
| Containerization | Docker / docker-compose       |
| Testing          | JUnit 5, Mockito, AssertJ     |

## Getting Started

### Prerequisites
- Docker & Docker Compose

### Run with Docker Compose

```bash
git clone https://github.com/NihadHassan999/ecommerce-recommendation-engine.git
cd ecommerce-recommendation-engine
docker-compose up --build
```

The API will be available at `http://localhost:8080`.
RabbitMQ management UI: `http://localhost:15672` (guest/guest)

### Run Locally (without Docker)

1. Start PostgreSQL and RabbitMQ (or use Docker for just the dependencies):
   ```bash
   docker-compose up postgres rabbitmq
   ```
2. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```

## API Reference

### Users

```
POST   /api/v1/users              Create a user
GET    /api/v1/users              List all users
GET    /api/v1/users/{id}         Get user by ID
```

### Products

```
POST   /api/v1/products           Create a product
GET    /api/v1/products           List all products
GET    /api/v1/products/{id}      Get product by ID
```

### Recommendations

```
GET    /api/v1/recommendations/users/{userId}?limit=10
       → Returns personalized recommendations

POST   /api/v1/recommendations/users/{userId}/interactions
       → Records a user-product interaction and triggers async refresh
       Body: { "productId": 1, "type": "PURCHASE", "rating": null }
```

### Example: Get Recommendations

```bash
curl http://localhost:8080/api/v1/recommendations/users/1?limit=5
```

```json
{
  "success": true,
  "data": {
    "userId": 1,
    "recommendations": [
      {
        "id": 7,
        "name": "Bluetooth Speaker",
        "category": "ELECTRONICS",
        "price": 79.99,
        "score": 0.87,
        "averageRating": 4.3
      }
    ],
    "strategyUsed": "HYBRID",
    "generatedAt": "2024-03-15T10:30:00",
    "totalCandidatesEvaluated": 42
  }
}
```

### Example: Record Interaction

```bash
curl -X POST http://localhost:8080/api/v1/recommendations/users/1/interactions \
  -H "Content-Type: application/json" \
  -d '{"productId": 5, "type": "RATING", "rating": 4.5}'
```

## Recommendation Algorithms

### Content-Based Filtering
Builds a weighted preference profile from the user's interaction history. Each interacted product contributes its tags and category to the profile, weighted by the interaction type score. Candidate products are ranked by cosine similarity against this profile.

### Collaborative Filtering
Finds the k most similar users (neighbors) using Pearson correlation on shared product interactions. Products interacted with by high-similarity neighbors but not yet seen by the target user are surfaced, weighted by neighbor similarity.

### Hybrid Engine
The final score blends both algorithms using min-max normalized scores:
```
hybridScore = 0.5 × contentBasedScore + 0.5 × collaborativeScore
```
Weights are configurable via `recommendation.engine.content-weight` and `recommendation.engine.collaborative-weight`.

## Configuration

Key properties in `application.yml`:

| Property | Default | Description |
|----------|---------|-------------|
| `recommendation.content-based.min-similarity-score` | `0.2` | Minimum cosine similarity threshold |
| `recommendation.collaborative.min-common-interactions` | `2` | Minimum shared items to consider a neighbor |
| `recommendation.collaborative.max-neighbors` | `50` | Max neighbors in k-NN step |
| `recommendation.engine.default-limit` | `10` | Default number of recommendations |
| `recommendation.engine.content-weight` | `0.5` | Content-based blend weight |
| `recommendation.engine.collaborative-weight` | `0.5` | Collaborative blend weight |

## Running Tests

```bash
./mvnw test
```
