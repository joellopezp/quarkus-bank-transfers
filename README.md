# Bank Transfers Service · Quarkus

[![CI](https://github.com/joellopezp/quarkus-bank-transfers/actions/workflows/ci.yml/badge.svg)](https://github.com/joellopezp/quarkus-bank-transfers/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Quarkus 3.40 LTS](https://img.shields.io/badge/Quarkus-3.40%20LTS-4695EB)
![License MIT](https://img.shields.io/badge/license-MIT-green)

Microservicio de **transferencias bancarias** construido con Quarkus sobre **arquitectura hexagonal**, **CQRS** y **Transactional Outbox**, protegido con **OAuth 2.0 / OpenID Connect (Microsoft Entra ID)**.

> *Bank transfers microservice: hexagonal architecture, CQRS, idempotent API, transactional outbox to Kafka, Entra ID authentication, observability and GraalVM native build.*

**Proyecto de demostración con datos ficticios.** No contiene código, nombres, datos ni marca de ninguna entidad financiera real.

## Qué resuelve

| Problema real en banca | Cómo lo resuelve el servicio |
|---|---|
| El cliente reintenta y se cobra dos veces | `Idempotency-Key` obligatoria: el reintento devuelve la transferencia original; si cambia el importe, responde 409 |
| Dos transferencias simultáneas dejan saldo negativo | Bloqueo pesimista de ambas cuentas **siempre en el mismo orden** (sin deadlocks) + `CHECK (balance >= 0)` en la base de datos |
| Se guarda la transferencia pero el evento se pierde (o al revés) | **Transactional Outbox**: el evento se escribe en la misma transacción y un relay lo publica en Kafka |
| Kafka cae y arrastra al servicio | Reintentos con jitter y **circuit breaker**; las transferencias siguen funcionando y los eventos se publican al recuperarse |
| Un cliente ve o mueve cuentas ajenas | Roles `customer` / `operator` desde Entra ID y validación de titularidad en el caso de uso |
| Límite diario | Se calcula sobre lo transferido desde la medianoche en **hora de Lima** |
| Dinero con decimales | `BigDecimal` con dos decimales; nunca `double` |

## Arquitectura

```mermaid
flowchart LR
    subgraph Entrada["Adaptadores de entrada"]
        REST["REST API<br/>AccountResource · TransferResource"]
        SCH["Scheduler<br/>OutboxRelay"]
    end

    subgraph App["Aplicación (Java puro)"]
        direction TB
        CMD["Comandos<br/>OpenAccount · TransferMoney"]
        QRY["Consultas<br/>Saldo · Movimientos"]
    end

    subgraph Dom["Dominio (Java puro)"]
        AGG["Account · Transfer · Money<br/>TransferService"]
    end

    subgraph Salida["Adaptadores de salida"]
        JPA[("PostgreSQL<br/>accounts · transfers<br/>outbox_events")]
        KAFKA[["Kafka<br/>bank.transfers.events"]]
    end

    IDP["Microsoft Entra ID<br/>(Keycloak en local)"] -. "JWT: roles, oid" .-> REST
    REST --> CMD & QRY
    CMD --> AGG
    CMD -- "puertos out" --> JPA
    QRY -- "read model" --> JPA
    SCH --> JPA
    SCH -- "@Retry · @CircuitBreaker" --> KAFKA
```

- **Dominio y aplicación no dependen de Quarkus.** Se prueban con JUnit puro en milisegundos, y una prueba con **ArchUnit** hace fallar el build si alguien rompe esa regla.
- **CQRS:** los comandos cargan agregados y los bloquean; las consultas proyectan directamente a vistas, sin bloquear filas.
- **Composición en un solo lugar:** `UseCaseConfiguration` conecta los casos de uso con los adaptadores, y `TransactionalUseCases` define el límite transaccional y las métricas.

```
src/main/java/com/joellopez/banking/transfers
├── domain/          Account, Money, Transfer, TransferService, eventos y excepciones
├── application/     puertos in/out, comandos (escritura) y consultas (lectura)
└── infrastructure/  rest · persistence · messaging · security · config
```

### Flujo de una transferencia

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant API as TransferResource
    participant UC as TransferMoneyHandler
    participant DB as PostgreSQL
    participant R as OutboxRelay
    participant K as Kafka

    C->>API: POST /transfers + Bearer JWT + Idempotency-Key
    API->>UC: comando (titular = claim oid)
    UC->>DB: ¿existe la clave? → si existe, devuelve la original
    UC->>DB: SELECT … FOR UPDATE (orden fijo de cuentas)
    UC->>UC: reglas: titularidad, moneda, saldo, límite diario
    UC->>DB: UPDATE saldos + INSERT transfer + INSERT outbox_event
    Note over UC,DB: una sola transacción
    API-->>C: 201 Created
    loop cada 2 s
        R->>DB: pendientes FOR UPDATE SKIP LOCKED
        R->>K: publica (acks=all, idempotente)
        R->>DB: marca published_at
    end
```

## Seguridad

| Rol | Puede |
|---|---|
| `customer` | Abrir cuentas propias (en cero), ver sus saldos y movimientos, transferir desde sus cuentas |
| `operator` | Abrir cuentas a nombre de un cliente con depósito inicial y consultar cualquier cuenta. **No puede mover dinero.** |

- En **producción**, Microsoft Entra ID: App Roles en el claim `roles` y `oid` como identidad del titular. Guía paso a paso en **[docs/entra-id.md](docs/entra-id.md)**.
- En **local**, Keycloak emite tokens con la misma forma, así que el código no cambia; solo la configuración.
- Errores con formato **Problem Details (RFC 9457)**; catálogo en [docs/errors.md](docs/errors.md).

## Ejecutar en local

Requisitos: Docker, y además `curl` y `jq` para el script de demostración.

```bash
docker compose up --build -d     # PostgreSQL, Kafka, Keycloak, Jaeger y el servicio
./scripts/demo.sh                # recorrido completo: cuentas, transferencia, reintento, 403, eventos
```

| Recurso | URL |
|---|---|
| API y Swagger UI | http://localhost:8080/q/swagger-ui |
| Health | http://localhost:8080/q/health |
| Métricas Prometheus | http://localhost:8080/q/metrics |
| Trazas (Jaeger) | http://localhost:16686 |
| Keycloak (admin / admin) | http://localhost:8180 |

Usuarios de prueba (la contraseña es igual al usuario): `alice` y `bob` (customer), `olivia` (operator).

```bash
TOKEN=$(curl -s http://localhost:8180/realms/bank-demo/protocol/openid-connect/token \
  -d grant_type=password -d client_id=transfers-cli -d username=alice -d password=alice | jq -r .access_token)

curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/accounts
```

### Modo desarrollo

Con Keycloak del compose levantado, `mvn quarkus:dev` arranca el servicio con *Dev Services*: PostgreSQL y Kafka efímeros en contenedores, recarga en caliente y Dev UI en http://localhost:8080/q/dev-ui.

## API

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `POST` | `/accounts` | customer, operator | Abre una cuenta |
| `GET` | `/accounts` | customer, operator | Cuentas del usuario autenticado |
| `GET` | `/accounts/{id}/balance` | titular u operator | Saldo y límite diario |
| `GET` | `/accounts/{id}/statement?limit=50` | titular u operator | Últimos movimientos (DEBIT / CREDIT) |
| `POST` | `/transfers` | customer | Transferencia idempotente (`Idempotency-Key` obligatoria) |

Evento publicado en `bank.transfers.events`, con el `aggregateId` como clave para conservar el orden por transferencia:

```json
{
  "eventId": "8a1c…",
  "eventType": "TransferCompleted",
  "version": 1,
  "aggregateId": "f3d2…",
  "occurredAt": "2026-12-12T15:00:00Z",
  "data": { "transferId": "f3d2…", "sourceAccountId": "…", "targetAccountId": "…", "amount": "120.50", "currency": "PEN" }
}
```

La entrega es **al menos una vez**: los consumidores deben deduplicar por `eventId`.

## Observabilidad

- **Métricas (Micrometer + Prometheus):** `bank_transfers_seconds` etiquetada por `outcome` (completed, replayed, rejected, error) y `reason` (INSUFFICIENT_FUNDS, DAILY_LIMIT_EXCEEDED…), más `bank_accounts_opened_total`, `bank_outbox_published_total` y `bank_outbox_failed_total`, además de las métricas HTTP, JVM, del pool de conexiones y de Kafka.
- **Trazas (OpenTelemetry):** cada solicitud genera spans HTTP y JDBC exportados por OTLP; el `traceId` aparece en cada línea de log.
- **Health (SmallRye Health):** `/q/health/live` y `/q/health/ready` comprueban PostgreSQL y Kafka.

## Pruebas

```bash
mvn verify
```

| Nivel | Qué cubre |
|---|---|
| Unitarias (sin framework) | `Money`, reglas de `TransferService`, casos de uso con adaptadores en memoria: idempotencia, titularidad, límite diario que se reinicia a medianoche en Lima |
| Arquitectura (ArchUnit) | Dependencias solo hacia adentro; dominio y aplicación sin Quarkus, JPA ni Jackson |
| Integración (`@QuarkusTest`) | API REST con roles (`@TestSecurity`), Problem Details, PostgreSQL y Kafka reales (Dev Services) y publicación del Outbox |
| Concurrencia | 20 transferencias simultáneas de S/ 100 contra S/ 1,000: pasan exactamente 10 y el saldo termina en cero |

## Ejecutable nativo (GraalVM)

```bash
mvn package -Dnative -Dquarkus.native.container-build=true
docker build -f src/main/docker/Dockerfile.native-micro -t bank-transfers:native .
```

Arranca en milisegundos y usa una fracción de la memoria de la JVM, lo que conviene para escalar en Kubernetes o en contenedores serverless. El pipeline de CI compila el nativo en cada push a `main`.

## Stack

Java 21 · Quarkus 3.40 LTS (REST, Hibernate ORM con Panache, Flyway, OIDC, SmallRye Fault Tolerance, Health y OpenAPI, Micrometer, OpenTelemetry, Messaging Kafka, Scheduler) · PostgreSQL 16 · Apache Kafka (KRaft) · Keycloak · Microsoft Entra ID · JUnit 5, REST Assured, ArchUnit y Awaitility · Docker Compose · GitHub Actions · GraalVM / Mandrel

## Decisiones de diseño

- **Bloqueo pesimista en vez de optimista** en la transferencia: en cuentas con mucha concurrencia, el optimista genera reintentos en cascada. El orden fijo de bloqueo (por UUID) evita deadlocks entre A→B y B→A.
- **Outbox con relay propio en vez de CDC (Debezium):** menos piezas para una demo. En producción, Debezium leyendo la tabla `outbox_events` es la evolución natural, sin cambiar el dominio.
- **Contrato de evento separado del evento de dominio:** el dominio puede evolucionar sin romper a los consumidores (campo `version`).
- **El operador no transfiere:** segregación de funciones; quien administra cuentas no mueve dinero.

## Autor

**Joel López** · [LinkedIn](https://www.linkedin.com/in/joel-lopezp/) · [GitHub](https://github.com/joellopezp)

Licencia [MIT](LICENSE).
