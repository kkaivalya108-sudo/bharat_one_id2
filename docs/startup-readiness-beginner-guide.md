# Startup and readiness: beginner guide

## Why the page can fail during startup

When Docker rebuilds the app, it first builds the Java program, starts the container, connects it to PostgreSQL and Keycloak, and then Spring Boot starts its web server. During those steps, the container can exist before the website is ready to answer browser requests. Opening the site too early can show a connection error.

## What changed

Docker Compose now checks the app's Spring Boot **readiness endpoint** every 10 seconds. The check succeeds only when the app can answer the readiness health request. Docker shows the app as `Up (healthy)` after that check succeeds.

**Container running** means Docker started the process. **Healthy/ready** means the application answered its readiness check. Wait for `Up (healthy)` before opening the website.

## How to start and check

From PowerShell in the project folder, run:

```powershell
docker compose up --build -d
docker compose ps
```

Look at the `app` row. Wait until its status says `Up (healthy)`, then open `http://localhost:8080`. If it does not become healthy, inspect the app's startup messages with:

```powershell
docker compose logs --tail=100 app
```

The health page is `http://localhost:8080/actuator/health`; the readiness-only check is `http://localhost:8080/actuator/health/readiness`.

## New terms

- **Health check**: a repeated check Docker runs to see whether a service can respond.
- **Readiness**: whether the app is ready to receive normal requests.
- **Container**: a running packaged program, such as the Spring Boot app or PostgreSQL.
- **Compose**: the Docker tool that starts and checks the project's related containers.
