# AgroCorp — Pedidos y pagos con QR

Plataforma de venta de insumos agrícolas para la campaña de mango en Piura: catálogo
técnico, pedidos, pagos conciliados y mensajería confiable.

**Stack:** Java 25 · Spring Boot 4 · PostgreSQL 18 · RabbitMQ 4 · Angular 22 · Docker

```
Angular (frontend/)  ──►  API REST (agricultura/)  ──►  PostgreSQL 18
                                   │
                                   └──►  RabbitMQ 4 (outbox + DLQ, opcional)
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
- **No hay doble cobro.** El código de operación es único a nivel de base de
  datos y la validación del monto es idempotente, con bloqueo pesimista sobre el
  pedido y el pago.

## Decisiones técnicas

| Decisión | Por qué |
|---|---|
| RabbitMQ en lugar de Kafka | Workflow transaccional por pasos, miles de mensajes/s, no millones. DLQ y reintentos nativos. |
| Transactional outbox | La base y el broker no comparten transacción; el outbox elimina la ventana de pérdida. |
| Bloqueo progresivo por cuenta **y** por IP | Por cuenta evita el ataque rotando IPs; por IP evita que un tercero bloquee a un usuario legítimo. |
| Webhook con firma HMAC del cuerpo crudo | El banco no envía credenciales en cada llamada; la firma prueba el origen. Solo se activa con `PAYMENT_VERIFICATION_PROVIDER=BANK_WEBHOOK`. |
| Migraciones Flyway con `ddl-auto: validate` | El esquema solo cambia por migración (`V1__esquema_inicial.sql`); la app falla al arrancar si la base no coincide. |
| Secretos y datos del comercio por entorno | `JWT_SECRET`, `PAYMENT_QR_SECRET` y `PAYMENT_WEBHOOK_SECRET` no tienen valor por defecto. Sin CCI/cuenta/nombre reales, la transferencia QR se deshabilita y solo queda pago en tienda. |

## Estructura

```
agricultura/     Backend Spring Boot (API, migraciones Flyway, Dockerfile)
frontend/        Angular 22 standalone con Signals y Tailwind v4
Documentacion/   Diseño funcional, UX/UI y dominio agrícola
render.yaml      Blueprint Render: API en Docker + web estático; BD Neon externa
AUTO-AUDITORIA.md Matriz histórica BR-* y actualización de remediación 2026-12-21
```

## Pruebas

```bash
# Backend: unitarias (las de integración usan Testcontainers y requieren Docker)
cd agricultura
./mvnw.cmd test
./mvnw.cmd verify

# Frontend
cd ../frontend
npm run build
```

Evidencia de la iteración del **2026-12-21**: **69 pruebas unitarias en 13 clases,
0 fallos**; la migración V1 se validó en una base PostgreSQL local y el arranque
del backend se verificó contra ella; `npm run build` del frontend finalizó sin
errores. Las pruebas de integración con Testcontainers compilan, pero **no se
ejecutaron en este entorno porque el daemon de Docker no estaba disponible**.
El detalle está en [`AUTO-AUDITORIA.md`](AUTO-AUDITORIA.md) §8.

## Arranque local

```bash
# 1. Infraestructura (PostgreSQL 18 + RabbitMQ 4)
cd agricultura
docker compose up -d

# 2. Backend con perfil dev (usa application-dev.yaml y PostgreSQL/RabbitMQ locales)
export SPRING_PROFILES_ACTIVE=dev
./mvnw.cmd spring-boot:run

# 3. Frontend
cd ../frontend && npm install && npm start
```

En desarrollo las cuentas demo solo se crean si además se define
`DEMO_PASSWORD` (mínimo 12 caracteres); no hay contraseñas fijas en el
repositorio. Las variables de entorno, las cuentas demo y las notas de Render
están documentadas en [`agricultura/README.md`](agricultura/README.md).

## Estado

Proyecto académico desarrollado para el curso de Desarrollo de Aplicaciones
Móviles II (Cibertec). El backend y el frontend implementan el flujo de compra,
pago por transferencia QR o en tienda, conciliación ADMIN y cobro en caja:

- Panel admin por roles (`/admin`): `ADMIN` (dashboard, catálogo, pagos, caja,
  pedidos, usuarios, calificaciones) y `AGRONOMO` (solo edición técnica del
  catálogo); `CAJERO` accede a `/admin/caja`.
- `/admin/pagos`: conciliación de transferencias (ADMIN).
- `/admin/caja`: cobros en tienda (ADMIN y CAJERO).
- Checkout con entrega (recojo/envío), comprobante (boleta/factura), IGV y envío
  calculados por el servidor.
- Imágenes y PDF almacenados en base de datos (`imagenes_archivo`).

Pendientes explícitos: integración bancaria real, envío real de correo,
pantallas admin de cuentas bloqueadas y DLQ, y páginas legales/RUC visible
(requieren datos reales del titular; no se inventan).
