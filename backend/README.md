# Secure Notes API

A secure, containerized REST API for managing personal notes.

## Technology Stack

- Java 21
- Spring Boot 4
- Spring Security
- JWT authentication
- PostgreSQL 17
- Spring Data JPA
- Flyway migrations
- Maven
- Docker and Docker Compose
- Kubernetes (K3s)
- Kustomize
- Traefik Ingress
- Testcontainers
- OpenAPI / Swagger

## Architecture

```text
Client
  |
  v
Traefik Ingress (HTTPS)
  |
  v
Secure Notes API
  |
  v
Spring Security + JWT
  |
  v
Service / Repository
  |
  v
PostgreSQL
  |
  v
Persistent Volume
```

## Prerequisites

- JDK 21
- Docker
- Maven (optional; Maven Wrapper is included)
- kubectl
- Kubernetes cluster for deployment

## Local Development

Configure the required environment variables:

```bash
export JWT_SECRET="$(openssl rand -base64 48)"
```

Start the application with a local PostgreSQL instance:

```bash
./mvnw spring-boot:run
```

The API runs on:

`http://localhost:8080`

## Run Tests

```bash
TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock ./mvnw clean test
```

Tests use Testcontainers and require Docker.

## Docker Compose

Start PostgreSQL and the API:

```bash
docker compose up --build -d
```

Check application health:

```bash
curl http://localhost:8082/actuator/health
```

Stop containers:

```bash
docker compose down
```

Persistent PostgreSQL data is stored in a Docker volume.

## Kubernetes Deployment

The Kubernetes manifests are maintained under `k8s/`.

Required resources created separately:

- `postgres-secrets`
  - POSTGRES_DB
  - POSTGRES_USER
  - POSTGRES_PASSWORD
- `secure-notes-secrets`
  - DB_USERNAME
  - DB_PASSWORD
  - JWT_SECRET
- `secure-notes-tls`
  - tls.crt
  - tls.key

The ConfigMap and application resources are managed through Kustomize.

Build manifests:

```bash
kubectl kustomize k8s
```

Preview changes:

```bash
kubectl diff -k k8s
```

Deploy:

```bash
kubectl apply -k k8s
```

Check resources:

```bash
kubectl get pods,services,pvc,ingress -n secure-notes
```

## Local Kubernetes Image

Build the API image:

```bash
docker build -t secure-notes-api:1.0 .
```

For Rancher Desktop K3s, import the image:

```bash
docker save secure-notes-api:1.0 | nerdctl \
  --address /var/run/docker/containerd/containerd.sock \
  --namespace k8s.io load
```

## Health Checks

API health:

```bash
curl -k https://secure-notes.local/actuator/health
```

Swagger UI:

`https://secure-notes.local/swagger-ui/index.html`

## Important Security Notes

- Never commit `.env`, Kubernetes Secrets, or TLS private keys.
- Kubernetes Secret values are not automatically encrypted at rest.
- The local TLS certificate is self-signed.
- Local-path persistent volumes are intended for development, not highly available production deployments.
- Production deployments require secure secret management, trusted TLS certificates, backups, monitoring, and appropriate access controls.
