# AgroCorp Mango — Plataforma agronómica (Piura, Perú)

Sistema de catálogo agronómico, pedidos y pagos con QR para la campaña de mango
en Piura. Backend Spring Boot 4.1.2 / Java 25 + PostgreSQL 18 + RabbitMQ 4.
Frontend Angular 22 standalone con Signals y Tailwind v4.

---

## 1. Arranque rápido

```bash
# 1. Infraestructura
cd agricultura
docker compose up -d

# 2. Backend (Flyway crea/migra el esquema; NO borra datos)
export JWT_SECRET="tu-secreto-de-desarrollo-de-32-caracteres-minimo"
export PAYMENT_QR_SECRET="secreto-qr-de-desarrollo-de-32-caracteres"
./mvnw.cmd spring-boot:run

# 3. Frontend
cd ../frontend
npm install
npm start          # http://localhost:4200
```

Variables de entorno principales (todas tienen valor de desarrollo excepto en `prod`):

| Variable | Defecto dev | Obligatoria en prod |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/agricultura` | sí |
| `JWT_SECRET` | valor de desarrollo | **sí, ≥32 chars** |
| `PAYMENT_QR_SECRET` | valor de desarrollo | **sí, ≥32 chars** |
| `PAYMENT_WEBHOOK_SECRET` | valor de desarrollo | **sí, ≥32 chars** |
| `RABBITMQ_HOST/PORT/USER/PASS/VHOST` | `localhost/5672/agrocorp/agrocorp//` | sí |
| `PEDIDO_EXPIRACION_HORAS` | `24` | no |
| `PAYMENT_QR_EXPIRACION_MINUTOS` | `15` | no |
| `AUTH_MAX_INTENTOS` | `3` | no |
| `AUTH_BLOQUEO_NIVEL1_SEGUNDOS` | `60` | no |
| `AUTH_BLOQUEO_NIVEL2_SEGUNDOS` | `600` | no |
| `AUTH_IP_MAX_FALLOS` | `20` | no |
| `PAYMENT_VERIFICATION_PROVIDER` | `MANUAL` | sí (`MANUAL` o `BANK_WEBHOOK`) |
| `PAYMENT_QR_BUILDER` | `HMAC_JSON` | sí |

En el perfil `prod` la aplicación **falla al arrancar** si falta un secreto
(`ConfiguracionObligatoria`). No hay secretos hardcodeados en `application-prod.yaml`.

---

## 2. Cuentas iniciales

El repositorio **no incluye contraseñas ni crea cuentas demo en producción**.
En Render el seed está desactivado (`APP_SEED_ENABLED=false`); el administrador
crea las cuentas desde **Panel → Usuarios → Nuevo usuario**.

Para desarrollo local, si se levanta con `app.seed.enabled=true`, las cuentas
demo solo se crean cuando se define `DEMO_PASSWORD` (mínimo 12 caracteres). Todas
usan esa contraseña y nunca se escriben en los logs.

| Email | Rol |
|---|---|
| `admin@agrocorp.com` | ADMIN |
| `cajero@agrocorp.com` | CAJERO |
| `agronomo@agrocorp.com` | AGRONOMO |
| `cliente@agrocorp.com` | CLIENTE |
| `maria@agrocorp.com` | CLIENTE |
| `juan@agrocorp.com` | CLIENTE |

> Si `DEMO_PASSWORD` está vacía no se crea ninguna cuenta. El seeder es
> idempotente: si el email ya existe no lo modifica.

---

## 3. Decisiones de diseño

### 3.1 Por qué RabbitMQ y no Kafka

| Característica | RabbitMQ (elegido) | Kafka (fuera de alcance) |
|---|---|---|
| Caso ideal | Workflow paso a paso (pago → verificar → aprobar → notificar) | Streaming masivo / Big Data / IA |
| Mensajes | Se borran tras procesar | Registro histórico permanente |
| Volumen | Miles/s | Millones/s |
| Complejidad | Baja en un monolito | Alta, más infraestructura |
| Reintentos + DLQ | Nativo (TTL + DLX) | Requiere tooling adicional |

**Decisión vinculante: RabbitMQ.** El caso de uso es un workflow transaccional
por pasos, el volumen esperado es de miles (no millones) por segundo, ya existe
un monolito Spring Boot y necesitamos enrutamiento por tipo de evento,
reintentos con backoff y DLQ.

**Umbral de migración a Kafka:** replantear solo si se requiere replay
histórico de eventos, analítica en tiempo real sobre el stream, o más de
**100.000 msg/s sostenidos**. En ese escenario: Kafka + Kafka Connect + esquema
en Schema Registry, manteniendo el outbox como origen.

### 3.2 Por qué la verificación está desacoplada del proveedor

`PaymentVerificationProvider` es un puerto con dos adaptadores:

- `ManualReconciliationProvider` (defecto): **no simula un banco**. El pago
  declarado queda `EN_VERIFICACION` y un humano lo aprueba viendo el abono real.
- `BankWebhookProvider`: la evidencia llega por webhook firmado.

La regla de negocio (`PagoValidator`) es idéntica en ambos casos. Integrar un
banco real no toca pedidos, stock ni estados: solo se añade un adaptador.

**Regla de oro:** ningún camino marca `COMPLETADO` sin evidencia verificable.
Si el proveedor falla o no responde → fail-closed → `EN_VERIFICACION`.

### 3.3 Cómo se conectaría un banco real

1. El banco entrega credenciales y un secreto HMAC.
2. Se configura `PAYMENT_VERIFICATION_PROVIDER=BANK_WEBHOOK` y
   `PAYMENT_WEBHOOK_SECRET`.
3. El banco hace `POST /api/pagos/webhook` con `X-Signature: <HMAC-SHA256 hex
   del cuerpo crudo>` y body:
   ```json
   { "referencia": "QR-...", "transactionId": "TX-...",
     "monto": 258.00, "moneda": "PEN" }
   ```
4. `WebhookFirmaService` valida la firma (403 si no coincide, sin efectos).
5. `PagoService.confirmarDesdeWebhook` aplica la regla única, es idempotente por
   `transactionId` y responde 409 con montos si no cuadra.
6. La conciliación manual sigue disponible como respaldo.

### 3.4 Bloqueo progresivo: interpretación y por qué cuenta + IP

```
ACTIVA --fallo 1--> 401 (quedan 2)
ACTIVA --fallo 2--> 401 (queda 1)
ACTIVA --fallo 3--> 429 BLOQUEO nivel 1 (60 s)
        --60 s--> ACTIVA (nivel 1 conservado)
ACTIVA --1 fallo--> 429 BLOQUEO nivel 2 (600 s)
        --600 s--> ACTIVA (nivel 2 conservado, tope)
Cualquier estado --login OK o admin unlock--> ACTIVA (reset total)
```

- **Por cuenta (global):** impide que un atacante rote IPs y siga probando la
  misma cuenta. Se cuenta con `PESSIMISTIC_WRITE` sobre `usuarios` para que 10
  peticiones concurrentes no corrompan el contador ni generen dos bloqueos.
- **Por IP (throttling):** 20 fallos/hora → 15 min de espera. **No bloquea la
  cuenta**, solo la IP, para evitar que un tercero pueda dejar fuera a un
  usuario legítimo (DoS).
- **Anti-enumeración:** email inexistente ejecuta BCrypt contra un hash dummy y
  devuelve el mismo status, cuerpo y tiempo.
- Durante un bloqueo activo, una contraseña correcta también recibe 429.

### 3.5 Riesgos residuales

| Riesgo | Estado |
|---|---|
| **No hay integración bancaria real** | `ManualReconciliationProvider` por defecto. Requiere credenciales del banco. |
| **Webhook sin probar contra un banco real** | Firma HMAC validada y cubierta por diseño; falta el contrato exacto del proveedor. |
| **CAPTCHA (BR-A11)** | No implementado (era "opcional recomendado"). |
| **Reembolso** | Se registra `REEMBOLSADO`; la devolución efectiva de dinero es manual/contable. |
| **Lock distribuido** | Se usan locks de BD (`FOR UPDATE SKIP LOCKED`, `PESSIMISTIC_WRITE`), no ShedLock. Correcto para una instancia o varias con la misma BD. |
| **Frontend admin** | Ver §7 (pendiente). |
| **SLA de notificaciones** | Los consumidores registran el evento; el envío real de correo no está conectado. |

---

## 4. API

### Público / autenticado

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/auth/login` | Login con bloqueo progresivo |
| `POST` | `/api/auth/register` | Registro (rate limit 5/h por IP) |
| `GET` | `/api/auth/me` | Perfil del token |
| `POST` | `/api/pedidos` | Crea pedido, descuenta stock |
| `GET` | `/api/pedidos` | Lista pedidos del usuario (admin ve todos) |
| `GET` | `/api/pedidos/{id}` | Detalle con pago activo |
| `PATCH` | `/api/pedidos/{id}/estado?estado=` | Transición validada |
| `POST` | `/api/pedidos/{id}/pago/intencion` | **Crea/reutiliza intención (QR o tienda)** |
| `GET` | `/api/pedidos/{id}/pago/qr` | PNG del QR (`image/png`, `no-store`) |
| `GET` | `/api/pedidos/{id}/pago` | Estado + eventos |
| `POST` | `/api/pedidos/{id}/pago/confirmar` | Declara el pago (409 con montos) |
| `POST` | `/api/pedidos/{id}/pago` | **@Deprecated** wrapper legacy |
| `PATCH` | `/api/pedidos/{id}/pago/confirmar` | **@Deprecated** wrapper legacy |

### ADMIN / CAJERO

| Método | Ruta |
|---|---|
| `GET` | `/api/admin/pagos/pendientes?estado=` |
| `GET` | `/api/admin/pagos/{pagoId}` |
| `POST` | `/api/admin/pagos/{pagoId}/aprobar` |
| `POST` | `/api/admin/pagos/{pagoId}/rechazar` |
| `POST` | `/api/admin/pagos/pedidos/{id}/tienda/confirmar` |
| `GET` | `/api/admin/usuarios/{id}/bloqueo` |
| `GET` | `/api/admin/usuarios/bloqueados` |
| `POST` | `/api/admin/usuarios/{id}/desbloquear` |
| `GET` | `/api/admin/mensajes/dlq` |
| `POST` | `/api/admin/mensajes/dlq/{id}/reprocesar` |
| `GET` | `/api/admin/dashboard` |

### Webhook

`POST /api/pagos/webhook` con `X-Signature` (HMAC-SHA256 hex del cuerpo crudo).

### Códigos

`400` validación · `401` sin sesión/credenciales · `403` no es el dueño/firma
inválida · `404` no existe · `409` conflicto de estado/monto/duplicado · `410`
QR expirado · `422` no verificable · `429` bloqueo/rate limit · `502` proveedor
caído.

---

## 5. Ejemplos curl

```bash
BASE=http://localhost:8081/api

# Credenciales de cuentas creadas en tu entorno local
: "${ADMIN_EMAIL:?}" "${ADMIN_PASSWORD:?}" "${CLIENTE_EMAIL:?}" "${CLIENTE_PASSWORD:?}"

# Login admin
TOKEN=$(curl -s -X POST $BASE/auth/login -H 'Content-Type: application/json' \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" | jq -r .accessToken)

# Login cliente
CTOKEN=$(curl -s -X POST $BASE/auth/login -H 'Content-Type: application/json' \
  -d "{\"email\":\"$CLIENTE_EMAIL\",\"password\":\"$CLIENTE_PASSWORD\"}" | jq -r .accessToken)

# BR-P01: modalidad inválida -> 400
curl -s -X POST $BASE/pedidos/1/pago/intencion -H "Authorization: Bearer $CTOKEN" \
  -H 'Content-Type: application/json' -d '{"modalidadPago":"YAPE"}'

# BR-P06: crear QR (monto lo pone el servidor)
curl -s -X POST $BASE/pedidos/1/pago/intencion -H "Authorization: Bearer $CTOKEN" \
  -H 'Content-Type: application/json' -d '{"modalidadPago":"TRANSFERENCIA_QR"}'

# BR-P07: descargar PNG
curl -s -o qr.png -D - $BASE/pedidos/1/pago/qr -H "Authorization: Bearer $CTOKEN"

# BR-P13: monto distinto -> 409 MONTO_NO_COINCIDE
curl -s -X POST $BASE/pedidos/1/pago/confirmar -H "Authorization: Bearer $CTOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"codigoOperacion":"OP-1","montoDeclarado":250.00,"referenciaQr":"QR-..."}'

# BR-P03: monto exacto -> 200 EN_VERIFICACION (manual) o COMPLETADO (proveedor)
curl -s -X POST $BASE/pedidos/1/pago/confirmar -H "Authorization: Bearer $CTOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"codigoOperacion":"OP-2","montoDeclarado":258.00,"referenciaQr":"QR-..."}'

# BR-P12: pago en tienda -> pedido sigue PENDIENTE
curl -s -X POST $BASE/pedidos/1/pago/intencion -H "Authorization: Bearer $CTOKEN" \
  -H 'Content-Type: application/json' -d '{"modalidadPago":"PAGO_EN_TIENDA"}'

# Conciliación admin: aprobar
curl -s -X POST $BASE/admin/pagos/1/aprobar -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"montoRecibido":258.00,"codigoOperacion":"OP-2"}'

# BR-P15: mismo codigoOperacion en otro pago -> 409 CODIGO_DUPLICADO
curl -s -X POST $BASE/pedidos/2/pago/confirmar -H "Authorization: Bearer $CTOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"codigoOperacion":"OP-2","montoDeclarado":100.00,"referenciaQr":"QR-..."}'

# BR-A03/A04: 3 fallos -> 4.º 429
for i in 1 2 3; do
  curl -s -o /dev/null -w "%{http_code} " -X POST $BASE/auth/login \
    -H 'Content-Type: application/json' \
    -d '{"email":"cliente@agrocorp.com","password":"mala"}'
done
curl -s -D - -X POST $BASE/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"cliente@agrocorp.com","password":"mala"}' | grep -i retry-after

# BR-A13: admin desbloquea
curl -s -X GET $BASE/admin/usuarios/4/bloqueo -H "Authorization: Bearer $TOKEN"
curl -s -X POST $BASE/admin/usuarios/4/desbloquear -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"motivo":"Verificado por soporte"}'
```

---

## 6. Migraciones Flyway y rollback

| Versión | Contenido |
|---|---|
| `V1__baseline.sql` | Esquema original (se marca como baseline si la BD ya existe) |
| `V2__pagos_qr.sql` | `pago_evento`, columnas de pago, índices únicos parciales, backfill |
| `V3__auth_bloqueo.sql` | Campos de bloqueo en `usuarios`, tabla `intento_login`, triggers inmutables |
| `V4__outbox_mensajeria.sql` | `outbox_evento`, `mensaje_procesado` (PK compuesta) |
| `V5__stock_unidades.sql` | Stock decimal, factor de presentación, snapshots, borrado lógico |

`spring.jpa.hibernate.ddl-auto: validate` en **todos** los perfiles. Flyway es
la única fuente de esquema.

### Rollback documentado

No se usan migraciones `undo` (Flyway Community). El rollback es un
procedimiento manual por versión, **siempre con backup previo**:

```bash
pg_dump -U postgres -d agricultura -Fc > backup_antes_rollback.dump

# V5 → V4
psql -U postgres -d agricultura <<'SQL'
ALTER TABLE detalle_pedido DROP COLUMN IF EXISTS unidades_por_presentacion;
ALTER TABLE detalle_pedido DROP COLUMN IF EXISTS presentacion_snapshot;
ALTER TABLE detalle_pedido DROP COLUMN IF EXISTS unidad_medida_snapshot;
ALTER TABLE detalle_pedido DROP COLUMN IF EXISTS nombre_producto_snapshot;
DROP INDEX IF EXISTS uk_producto_nombre_ci;
ALTER TABLE productos_quimicos DROP COLUMN IF EXISTS actualizado_en;
ALTER TABLE productos_quimicos DROP COLUMN IF EXISTS creado_en;
ALTER TABLE productos_quimicos DROP COLUMN IF EXISTS version;
ALTER TABLE productos_quimicos DROP COLUMN IF EXISTS activo;
ALTER TABLE productos_quimicos DROP COLUMN IF EXISTS unidades_por_presentacion;
ALTER TABLE productos_quimicos ALTER COLUMN stock TYPE integer USING stock::integer;
DELETE FROM flyway_schema_history WHERE version = '5';
SQL
```

Para V4, V3 y V2 el procedimiento equivalente está en el historial de cada
script (cada `ADD` tiene su `DROP` simétrico). **Nunca** ejecutar rollback con
la aplicación en marcha.

---

## 7. Estado del frontend

### Implementado y compilando (`npm run build` → success)

- `core/models/api.models.ts`: `EstadoPago` con `EN_VERIFICACION|EXPIRADO`,
  `ModalidadPago`, `PagoEvento`, `BloqueoCuenta`, `DlqMensaje`, campos nuevos
  del pago y del pedido, y `ApiError` extendido.
- `core/services/pedido.service.ts`: intención, QR blob, confirmación, cola de
  conciliación, aprobar/rechazar, cobro en tienda.
- `core/services/chat.service.ts` (`AdminService`): bloqueos y DLQ.
- `shared/pipes/formato.pipes.ts`: `estadoPago`, `modalidadPago`,
  `motivoRechazo`, `cuentaRegresiva`.
- `features/pedidos/pedidos.pages.ts`: modal de **2 opciones** (QR / tienda),
  QR con monto grande y referencia, cuenta regresiva, "Regenerar QR",
  formulario de comprobante, polling cada 5 s, banner de rechazo con
  `montoEsperado` vs `montoRecibido`, aviso de NO PAGADO en tienda.
- Checkout sin marcas de pago falsas.

### Pendiente (documentado, no implementado)

| Pantalla | Estado |
|---|---|
| `auth.pages.ts`: 401 con intentos restantes y 429 con countdown | **Pendiente** |
| Vista admin "Conciliación de pagos" | **Pendiente** (el servicio ya existe) |
| Vista admin "Cuentas bloqueadas" | **Pendiente** (el servicio ya existe) |
| Vista admin "Monitoreo DLQ" | **Pendiente** (el servicio ya existe) |
| Rutas y enlaces en `admin-layout.component.ts` | **Pendiente** |

El backend expone todos los endpoints necesarios; falta solo la UI.

---

## 8. Pruebas

```bash
cd agricultura
./mvnw.cmd clean verify
```

Cubre:

- **Unitarias (33):** `PagoValidator` (montos, moneda, QR, duplicados, estados),
  `LoginAttemptService` (escalada completa), `ProductoServiceImpl` (regresión
  P0 del PUT), `PedidoServiceImpl` (IGV, stock decimal, factor de presentación).
- **Integración con Testcontainers PostgreSQL 18 + RabbitMQ 4:**
  - `PagoFlujoIntegrationTest` (5): flujo QR, monto distinto, tienda, reintento,
    modalidad inválida.
  - `PagoCriticoIntegrationTest` (5): doble confirmación concurrente, reembolso
    idempotente, outbox en la misma transacción, rechazo sin reembolso, pedido
    no pasa a PAGADO sin pago.
  - `AuthBloqueoIntegrationTest` (7): 3 fallos → 60 s, login correcto durante
    bloqueo, reset, anti-enumeración, concurrencia, desbloqueo admin.
  - `MensajeriaIntegrationTest` (6): relay, idempotencia, topología, DLQ,
    persistencia.

---

## 9. Observabilidad

- `X-Correlation-Id` en todas las respuestas y en los logs (MDC).
- Todo 500 se loguea con método, URI, correlationId y stacktrace.
- `/actuator/health` (db, rabbit, disco) público; `/actuator/metrics` y
  `/actuator/prometheus` solo ADMIN.
- Alertas recomendadas: `DLQ > 0`, `outbox estado=FALLIDO`, tasa de rechazos.

---

## 10. Estructura

```
agricultura/
  src/main/java/com/mango/agricultura/
    config/        SecurityConfig, RabbitConfig, *Properties, filtros
    controller/    Pedido, Pago, Webhook, AdminPago, AdminSeguridad, Auth
    dto/           contratos de la API
    exception/     BusinessException + GlobalExceptionHandler
    job/           OutboxRelayJob, PagoExpiracionJob, PedidoExpiracionJob
    mapper/        PedidoMapper, ProductoMapper
    model/         entidades JPA + EstadoPago/ModalidadPago/MotivoRechazo
    repository/    Spring Data JPA
    service/
      auth/        LoginAttemptService, IpRateLimitService
      impl/        Pedido, Auth, Admin, Producto, Calificacion, Chatbot
      messaging/   OutboxService, EventosConsumer, DlqAdminService
      payment/     PagoValidator, PagoServiceImpl, providers
      qr/          QrPayloadBuilder, generador PNG
    resources/db/migration/  V1..V5
  src/test/java/...          unitarias + integración
frontend/src/app/...         Angular 22 standalone
docker-compose.yml           postgres 18 + rabbitmq 4 + mailpit
```
