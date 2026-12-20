# Limited Drop Shop

A microservices e-commerce backend built to practice DevOps: Docker, GitHub Actions CI/CD, observability, load testing and Kubernetes. The scenario is a limited product drop: a few units, many buyers, and no overselling.

## Pipeline status

![auth](https://github.com/NatchathraNagaraj/limited-drop-shop/actions/workflows/auth.yml/badge.svg)
![catalog](https://github.com/NatchathraNagaraj/limited-drop-shop/actions/workflows/catalog.yml/badge.svg)
![cart](https://github.com/NatchathraNagaraj/limited-drop-shop/actions/workflows/cart.yml/badge.svg)
![order](https://github.com/NatchathraNagaraj/limited-drop-shop/actions/workflows/order.yml/badge.svg)

## Architecture

```
client -> auth    (PostgreSQL)  register / login
       -> catalog (PostgreSQL)  products, atomic stock reservation
       -> cart    (Redis)       per-user cart
       -> order   (PostgreSQL)  checkout -> calls cart, then catalog

Prometheus scrapes all four services -> Grafana dashboards
```

| Service | Port | Data store | Purpose |
|---|---|---|---|
| auth | 8081 | PostgreSQL | Register and login (BCrypt-hashed passwords) |
| cart | 8082 | Redis | Per-user cart |
| catalog | 8083 | PostgreSQL | Products and atomic stock reservation |
| order | 8084 | PostgreSQL | Checkout across cart and catalog |

Each service owns its own database. No shared tables.

## Tech stack

Java 17, Spring Boot, PostgreSQL, Redis, Docker, Docker Compose, GitHub Actions, GitHub Container Registry, Trivy, Prometheus, Grafana, k6, Kubernetes (kind).

## Run locally with Docker Compose

1. Copy `.env.example` to `.env` and set the values.
2. Start everything:

   ```bash
   docker compose up --build -d
   ```

3. Check health, for example: `curl http://localhost:8083/actuator/health`

Prometheus runs on `localhost:9090` and Grafana on `localhost:3000`.

## CI/CD

Each service has its own GitHub Actions workflow, triggered only when that service's folder changes:

1. Run tests against a throwaway Postgres or Redis container
2. Build the Docker image
3. Scan it with Trivy (fails the build on critical vulnerabilities)
4. Push to GitHub Container Registry (master branch only)

## Load test: no overselling

`loadtest/loadtest.js` is a k6 test: 200 concurrent buyers try to reserve a product with 50 units.

| Result | Value |
|---|---|
| Successful reservations (200) | 50 |
| Rejected (409) | 150 |
| Final stock | 0 |

Stock is reserved with one atomic SQL statement (`UPDATE ... WHERE stock >= qty`), so the database serializes concurrent updates and two buyers can never take the last unit.

Run it:

```bash
docker run --rm -i \
  -e BASE_URL=http://host.docker.internal:8083 \
  -e PRODUCT_ID=<id> \
  grafana/k6 run - < loadtest/loadtest.js
```

![Grafana during load test](docs/grafana-loadtest.png)

## Monitoring

Spring Boot Actuator exposes `/actuator/prometheus`. Prometheus scrapes it every 5 seconds, and Grafana shows request rate, latency and the 200 vs 409 split. The dashboard is exported in `monitoring/dashboard.json`.

## Kubernetes

Manifests are in `k8s/`. The cluster is a local [kind](https://kind.sigs.k8s.io/) cluster named `drop-shop`.

What is used: Namespace, Deployments, Services, ConfigMaps (non-secret settings), Secrets (database credentials), and liveness/readiness probes on the Actuator health endpoints.

```bash
# 1. Create the cluster and namespace
kind create cluster --name drop-shop --config k8s/kind-config.yaml
kubectl apply -f k8s/namespace.yaml
kubectl config set-context --current --namespace=drop-shop

# 2. Create the database Secret (kept out of Git on purpose)
kubectl create secret generic db-credentials \
  --from-literal=POSTGRES_USER=postgres \
  --from-literal=POSTGRES_PASSWORD=<your-password>

# 3. Build images and load them into the cluster
docker compose build
kind load docker-image limited-drop-shop-auth-service:latest --name drop-shop
# repeat for catalog-service, cart-service, orders-service

# 4. Deploy
kubectl apply -f k8s/

# 5. Reach a service from your laptop
kubectl port-forward svc/catalog-service 9083:8083
```

Scaling check: catalog was scaled to 3 replicas (`kubectl scale deployment catalog-service --replicas=3`) and the k6 test still produced 50 successes and 150 rejections, showing the guarantee comes from the database, not from a single app instance.

## Design notes

- Each service owns its database, so services never read each other's tables.
- Credentials live in `.env` (Compose) and Kubernetes Secrets, never in Git.
- Services call each other by name (Compose service names, Kubernetes Service names).

## Known gaps

- Checkout has no rollback: if item 1 is reserved and item 2 fails, item 1's stock is not released. A `/release` endpoint in catalog is the planned fix.
- Databases in Kubernetes have no persistent volumes, so data is lost if a pod is recreated.
- Auth returns a placeholder token, not a real JWT.

## What I learned

Building this taught me that most DevOps problems are configuration mismatches: a wrong port, the wrong cluster, or a name that doesn't match. I learned to read the last error line first and to change one thing at a time. The load test showed me that correctness under concurrency has to live in the database, not in application code.