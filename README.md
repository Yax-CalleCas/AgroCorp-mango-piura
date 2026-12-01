# AgroCorp — Pedidos y pagos con QR

Plataforma de venta de insumos agrícolas para la campaña de mango en Piura: catálogo
técnico, pedidos, pagos conciliados y mensajería confiable.

**Stack:** Java 25 · Spring Boot · PostgreSQL 18 · RabbitMQ 4 · Angular · SwiftUI · Docker

```
Angular / iOS  ──►  API REST (Spring Boot)  ──►  PostgreSQL
                            │
                            └──►  RabbitMQ (outbox + DLQ)
```

---

## Lo que resuelve

El pago de un pedido no puede "perderse" ni pasar a pagado sin evidencia. La
plataforma garantiza tres cosas:

- **Ningún pago se pierde si el broker cae.** Los eventos se escriben en una
  tabla `outbox_evento` dentro de la misma transacción del pago y un relay los
  publica en RabbitMQ. Si Rabbit no responde, el evento queda pendiente y se
  reintenta; la transacción ya está confirmada.
- **Un pago no se marca como completado sin evidencia verificable.** La
  verificación está detrás de un puerto con dos adaptadores (conciliación manual
  o webhook bancario firmado con HMAC). Ante la duda, el pago queda
  `EN_VERIFICACION`, nunca aprobado.
- **No hay doble cobro.** El código de operación es único y la validación del
  monto es idempotente, con bloqueo pesimista sobre el pedido.

## Decisiones técnicas

| Decisión | Por qué |
|---|---|
| RabbitMQ en lugar de Kafka | Workflow transaccional por pasos, miles de mensajes/s, no millones. DLQ y reintentos nativos. |
| Transactional outbox | La base y el broker no comparten transacción; el outbox elimina la ventana de pérdida. |
| Bloqueo progresivo por cuenta **y** por IP | Por cuenta evita el ataque rotando IPs; por IP evita que un tercero bloquee a un usuario legítimo. |
| Webhook con firma HMAC del cuerpo crudo | El banco no envía credenciales en cada llamada; la firma prueba el origen. |
| Migraciones Flyway con `ddl-auto: validate` | El esquema solo cambia por migración; la app falla al arrancar si la base no coincide. |

## Estructura

```
Backend API/    Spring Boot: pedidos, pagos, auth, mensajería, QR
frontend/       Angular 22 standalone con Signals y Tailwind
ios-mango/      App iOS nativa en SwiftUI
```

## Pruebas

```bash
cd "Backend API"
./mvnw clean verify
```

56 pruebas entre unitarias y de integración con Testcontainers contra
PostgreSQL 18 y RabbitMQ 4 reales: flujo de pago, doble confirmación
concurrente, reembolso idempotente, bloqueo de cuenta y topología de colas.

## Arranque local

```bash
# 1. Infraestructura
docker compose up -d

# 2. Backend
cd "Backend API"
export JWT_SECRET="..." PAYMENT_QR_SECRET="..." PAYMENT_WEBHOOK_SECRET="..."
export DEMO_PASSWORD="..."          # solo si siembras usuarios demo
./mvnw spring-boot:run

# 3. Frontend
cd ../frontend && npm install && npm start
```

Las variables de entorno y los usuarios demo están documentados en
[`Backend API/README.md`](Backend%20API/README.md). No hay credenciales en el
repositorio.

## Estado

Proyecto académico desarrollado para el curso de Desarrollo de Aplicaciones
Móviles II (Cibertec). El backend y el flujo de pagos están completos y probados;
las pantallas de administración de pagos en Angular están pendientes.
