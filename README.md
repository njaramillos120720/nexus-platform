# 🚀 Nexus Commerce & Pay — Distributed Event-Driven Microservices Platform

![Java](https://shields.io)
![Spring Boot](https://shields.io)
![Spring Cloud](https://shields.io)
![RabbitMQ](https://shields.io)
![PostgreSQL](https://shields.io)
![MongoDB](https://shields.io)
![Redis](https://shields.io)
![Keycloak](https://shields.io)
![Zipkin](https://shields.io)
![Docker](https://shields.io)

Plataforma financiera y de comercio electrónico distribuida construida bajo **Arquitectura Hexagonal (Ports & Adapters)**, **Domain-Driven Design (DDD)** y **Event-Driven Architecture (EDA)**. Diseñada para garantizar transacciones financieras idempotentes, tolerancia a fallos ante proveedores externos legacy (SOAP/XML), auditoría inmutable en tiempo real y seguridad Zero-Trust en el perímetro.

---

## 🏛️ Arquitectura del Sistema

```text
                                  ┌─────────────────────────┐
                                  │     Keycloak (IdP)      │
                                  │   OAuth2 / OIDC / JWT   │
                                  └────────────▲────────────┘
                                               │ 1. Token Validation
┌──────────────┐   2. HTTPS / JWT   ┌──────────┴──────────┐
│  API Client  ├───────────────────►│     API Gateway     │
│  (Postman)   │                    │    (Port :8080)     │
└──────────────┘                    └──┬───┬───┬───┬──────┘
                                       │   │   │   │
           ┌───────────────────────────┘   │   │   └───────────────────────────┐
           ▼                               ▼   ▼                               ▼
┌─────────────────────┐         ┌─────────────────────┐             ┌─────────────────────┐
│    Order Service    │         │  Payment Engine Svc │             │ Supplier Gateway Svc│
│    (Port :8081)     │         │    (Port :8082)     │             │    (Port :8083)     │
│                     │         │                     │             │                     │
│ • Hexagonal + DDD   │         │ • Redis Idempotency │             │ • SOAP/XML Adapter  │
│ • Outbox / Commands │         │ • DLQ & Retries     │             │ • Resilience4j CB   │
└──────────┬──────────┘         └──────┬───────┬──────┘             └──────────┬──────────┘
           │                           │       │                               │
           ▼                           ▼       │                               ▼
    ┌─────────────┐             ┌─────────────┐│                        ┌─────────────┐
    │ PostgreSQL  │             │    Redis    ││                        │ Legacy SOAP │
    │ (Orders DB) │             │ (Locks/TTL) ││                        │  Providers  │
    └──────┬──────┘             └─────────────┘│                        └─────────────┘
           │                                   │
           │ 3. order.created                  │ 4. payment.processed / failed
           └───────────────────►┌──────────────┴──────────────┐
                                │          RabbitMQ           │
                                │  Topic Exchange + DLX/DLQ   │
                                └──────────────┬──────────────┘
                                               │ 5. Wildcard '#' Event Capture
                                               ▼
                                    ┌─────────────────────┐
                                    │ Audit Batch Service │
                                    │    (Port :8084)     │
                                    │                     │
                                    │ • Immutable Ledger  │
                                    │ • Spring Batch Jobs │
                                    └──────────┬──────────┘
                                               ▼
                                        ┌─────────────┐
                                        │   MongoDB   │
                                        │ (Audit Logs)│
                                        └─────────────┘

  ═══════════════════════════════════════════════════════════════════════════════════════
   🔭 OBSERVABILIDAD TRANSVERSAL: Spring Boot Actuator + Micrometer + Zipkin (:9411)
      Propagación de TraceID y SpanID de extremo a extremo (HTTP + AMQP RabbitMQ + Redis)
  ═══════════════════════════════════════════════════════════════════════════════════════
```

---

## 🧩 Catálogo de Microservicios

| Módulo | Puerto | Responsabilidad Principal | Persistencia / Infraestructura | Patrones Clave |
| :--- | :---: | :--- | :--- | :--- |
| **`api-gateway`** | `8080` | Punto único de entrada, validación de tokens JWT (OAuth2 Resource Server) y enrutamiento dinámico. | Keycloak (`:8090`) | Zero-Trust Perimeter, Edge Routing |
| **`order-service`** | `8081` | Gestión del ciclo de vida de órdenes (`PENDING`, `PAID`, `FAILED`) y publicación de eventos de dominio. | PostgreSQL (`:5432`), RabbitMQ | Arquitectura Hexagonal, Saga Coreografiada |
| **`payment-engine-service`** | `8082` | Procesamiento asíncrono de cobros con protección contra doble gasto y manejo de errores fatales. | Redis (`:6379`), RabbitMQ (`DLQ`) | Idempotency Key (TTL), Dead Letter Queue, Retry |
| **`supplier-integration-gateway`** | `8083` | Integración desacoplada con sistemas externos legacy (SOAP/XML) expuesta como API REST moderna. | Servicios SOAP Externos | Anti-Corruption Layer (ACL), Circuit Breaker, Fallback |
| **`audit-batch-service`** | `8084` | Captura inmutable de todos los eventos del bus (`#`) y conciliación masiva por lotes. | MongoDB (`:27017`), RabbitMQ | Event Sourcing Audit, Spring Batch |
| **`common-events`** | — | Librería compartida con contratos de eventos inmutables (`Java Records`). | Maven Shared Module | Contract-First Events |

---

## 🧠 Decisiones Arquitectónicas Destacadas

1. **Idempotencia Financiera Distribuida (`Redis` + `TTL`):**
   Cada solicitud de compra exige una cabecera `Idempotency-Key`. Tanto `order-service` como `payment-engine-service` emplean operaciones atómicas en Redis (`SETNX`) para garantizar que reintentos de red o duplicados en cola jamás generen cobros dobles.
2. **Tolerancia a Fallos y Aislamiento de Errores (`RabbitMQ DLQ` + `Resilience4j`):**
   - Los eventos de pago que fallan tras agotar sus reintentos exponenciales son enrutados automáticamente a una **Dead Letter Queue (`payments.dlq`)** para análisis forense sin bloquear el flujo principal.
   - Las llamadas a proveedores legacy están protegidas mediante **Circuit Breaker, TimeLimiter y Fallback** (`Resilience4j`), evitando fallos en cascada.
3. **Desacoplamiento Legacy mediante Anti-Corruption Layer (ACL):**
   `supplier-integration-gateway` traduce contratos XML/SOAP hacia modelos de dominio limpios en Java 25, permitiendo migrar proveedores externos a REST o gRPC sin impactar al resto del ecosistema.
4. **Seguridad Zero-Trust con Keycloak (OAuth2 / OIDC):**
   El `api-gateway` valida la firma criptográfica de cada JWT emitido por Keycloak antes de enrutar cualquier petición hacia la red interna de microservicios.
5. **Trazabilidad Distribuida de Extremo a Extremo (`Zipkin` + `Micrometer`):**
   Propagación automática de encabezados W3C (`traceparent`) a través de peticiones HTTP síncronas y mensajes asíncronos en RabbitMQ, permitiendo inspeccionar la latencia de cada salto en Zipkin (`:9411`) bajo un único `traceId`.

---

## 🛠️ Stack Tecnológico

- **Lenguaje & Runtime:** Java 25, Maven Multi-Módulo
- **Frameworks:** Spring Boot 4.2.0, Spring Cloud Gateway (WebMVC), Spring Security OAuth2, Spring AMQP, Spring Batch, Spring Data JPA / MongoDB / Redis
- **Resiliencia & Observabilidad:** Resilience4j, Spring Boot Actuator, Micrometer Tracing, OpenZipkin
- **Mensajería & Seguridad:** RabbitMQ 3 (Management), Keycloak 26
- **Bases de Datos:** PostgreSQL 16, MongoDB 7, Redis 7
- **Contenedores:** Docker & Docker Compose

---

## 🚀 Guía de Arranque Rápido

### 1. Prerrequisitos
- **Java 25 JDK** instalado
- **Maven 3.9+**
- **Docker & Docker Compose** activos

### 2. Levantar la Infraestructura Base
Desde la raíz del proyecto, inicia PostgreSQL, MongoDB, Redis, RabbitMQ, Keycloak y Zipkin:

```bash
docker compose -f infrastructure/docker-compose.yml up -d
```

| Herramienta / Panel | URL Local | Credenciales por defecto |
| :--- | :--- | :--- |
| **Zipkin Tracing UI** | `http://localhost:9411` | — |
| **RabbitMQ Management** | `http://localhost:15672` | `nexus_admin` / `nexus_password` |
| **Keycloak Admin Console** | `http://localhost:8090` | `admin` / `admin` |

### 3. Compilar el Proyecto Multi-Módulo
```bash
mvn clean install -DskipTests
```

### 4. Ejecutar los Microservicios
Inicia cada aplicación Spring Boot desde tu IDE o mediante Maven en terminales separadas:
1. `order-service` (`:8081`)
2. `payment-engine-service` (`:8082`)
3. `supplier-integration-gateway` (`:8083`)
4. `audit-batch-service` (`:8084`)
5. `api-gateway` (`:8080`)

---

## 🧪 Flujo de Prueba End-to-End (Postman)

Importa la colección incluida en `docs/Nexus-Commerce-Pay.postman_collection.json` y ejecuta los siguientes pasos para validar toda la arquitectura:

### Paso 1: Autenticación Zero-Trust (`Keycloak`)
Obtén un token JWT válido antes de interactuar con el API Gateway:

* **Método y URL:** `POST http://localhost:8090/realms/nexus-realm/protocol/openid-connect/token`
* **Body (`x-www-form-urlencoded`):**
  * `grant_type`: `password`
  * `client_id`: `nexus-client`
  * `username`: `nicolas`
  * `password`: `123456`

### Paso 2: Crear una Orden y Disparar la Saga (`API Gateway`)
Envía una petición protegida con el `access_token` obtenido y una llave de idempotencia única:

* **Método y URL:** `POST http://localhost:8080/api/orders`
* **Headers:**
  * `Authorization`: `Bearer <access_token>`
  * `Idempotency-Key`: `order-e2e-001`
  * `Content-Type`: `application/json`
* **Body (`raw JSON`):**
  ```json
  {
    "customerId": "CUST-001",
    "amount": 450.00,
    "currency": "USD"
  }
  ```

### Paso 3: Verificar Resultados en Cada Capa
1. **PostgreSQL (`nexus_orders`):** La orden nace en estado `PENDING` y, tras recibir el evento `payment.processed`, cambia automáticamente a `PAID`.
2. **Idempotencia (`Redis`):** Si reenvías exactamente la misma petición con `Idempotency-Key: order-e2e-001`, el sistema bloquea el doble cobro al instante.
3. **Resiliencia y Dead Letter Queue (`RabbitMQ`):** Si envías una orden con monto superior al límite permitido (ej. `amount: 15000.00`), el motor de pagos rechaza el cobro, ejecuta sus reintentos y enruta el evento fallido a `payments.dlq`, marcando la orden como `FAILED`.
4. **Auditoría Inmutable (`MongoDB`):** En la colección de auditoría de `nexus_audit_db` quedan registrados cronológicamente todos los eventos (`order.created`, `payment.processed`, `payment.failed`).
5. **Trazabilidad Visual (`Zipkin` — `http://localhost:9411`):** Al ejecutar `RUN QUERY`, se visualiza la cascada completa de **14 Spans** bajo un mismo `traceId` cruzando:
   `api-gateway` → `order-service` → `rabbitmq` → `payment-engine-service` → `redis` → `audit-batch-service`.

---

## 👨‍💻 Autor

**Nicolás Jaramillo**  
*Senior Java Backend & Microservices Architect*

* **Especialidad:** Java (8-11-17-21–25), Spring Boot, Spring Cloud, Arquitecturas Orientadas a Eventos (EDA), Arquitectura Hexagonal (DDD), Integraciones Legacy (SOAP/REST) y Sistemas Financieros de Alta Disponibilidad.
* **Contacto / Portafolio:** Disponible en [GitHub](https://github.com/njaramillos120720) y [LinkedIn](https://www.linkedin.com/in/nicolas-jaramillo-sanchez).
