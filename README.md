# Limited Drop Shop

A microservices e-commerce backend built to practice DevOps: Docker, Docker Compose, and GitHub Actions CI/CD.

## Pipeline status

![auth](https://github.com/NatchathraNagaraj/limited-drop-shop/actions/workflows/auth.yml/badge.svg)
![catalog](https://github.com/NatchathraNagaraj/limited-drop-shop/actions/workflows/catalog.yml/badge.svg)
![cart](https://github.com/NatchathraNagaraj/limited-drop-shop/actions/workflows/cart.yml/badge.svg)
![order](https://github.com/NatchathraNagaraj/limited-drop-shop/actions/workflows/order.yml/badge.svg)

## Services

| Service | Port | Data store | Purpose |
|---|---|---|---|
| auth | 8081 | PostgreSQL | Register and login |
| catalog | 8083 | PostgreSQL | Products and atomic stock reservation |
| cart | 8082 | Redis | Per-user cart |
| order | 8084 | PostgreSQL | Checkout across cart and catalog |

## Run locally

1. Copy `.env.example` to `.env` and set your values.
2. Start everything:

   ```bash
   docker compose up --build -d
   ```

3. Check health, for example: `curl http://localhost:8083/actuator/health`

## CI/CD

Each service has its own GitHub Actions workflow that runs only when that service's folder changes:

1. Run tests (with a throwaway Postgres or Redis container)
2. Build the Docker image
3. Scan it with Trivy (fails on critical vulnerabilities)
4. Push to GitHub Container Registry (master branch only)

## Design notes

- Each service owns its own database; no shared tables.
- Stock is reserved with a single atomic SQL update, so two buyers can't take the last item.
- Known gap: if checkout reserves item 1 but item 2 fails, item 1's stock isn't released yet. A `/release` endpoint in catalog is the planned fix.