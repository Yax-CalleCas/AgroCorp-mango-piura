# AgroCorp Mango — Plataforma agronómica (Piura, Perú)

Sistema de catálogo agronómico, pedidos y pagos con QR para la campaña de mango
en Piura. Backend Spring Boot 4.1.2 / Java 25 + PostgreSQL 18 + RabbitMQ 4.
Frontend Angular 22 standalone con Signals y Tailwind v4.

---

## 1. Arranque rápido

```bash
# 1. Infraestructura (PostgreSQL 18 + RabbitMQ 4; mailpit: --profile mail)
cd agricultura
docker compose up -d

# 2. Backend: el perfil dev usa application-dev.yaml (PostgreSQL/RabbitMQ locales
# y secretos SOLO de desarrollo). Flyway crea/migra el esquema; no borra datos.
# RabbitMQ del docker-compose usa por defecto agrocorp/agrocorp; expórtalos para
# sobrescribir los valores guest/guest de application-dev.yaml y que coincidan
# con el broker local.
export SPRING_PROFILES_ACTIVE=dev
export RABBITMQ_USER=agrocorp
export RABBITMQ_PASS=agrocorp
./mvnw.cmd spring-boot:run

# 3. Frontend
cd ../frontend
npm install
npm start          # http://localhost:4200
```

> En desarrollo el catálogo se siembra si está vacío. Las cuentas demo solo se
> crean si además se define `DEMO_PASSWORD` (mínimo 12 caracteres); sin esa
> variable no se crea ninguna cuenta.

Variables de entorno principales:

| Variable | Defecto / notas | Obligatoria en prod |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` en local; `prod` en Render | **sí** (`prod`) |
| `SPRING_DATASOURCE_URL` o `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | En `dev`: `jdbc:postgresql://localhost:5432/agricultura?sslmode=disable`, usuario/clave `postgres`/`p12345`. En `prod`: se usan `DB_*` (host directo de Neon, sin `-pooler`; `DB_SSLMODE=require`, `DB_CHANNEL_BINDING=require`). `SPRING_DATASOURCE_URL` tiene prioridad si se define. | **sí** (`DB_*` o URL) |
| `JWT_SECRET` | En `dev` hay valor de desarrollo en `application-dev.yaml`; en el perfil base está vacío | **sí, ≥32 chars**; se rechazan secretos de desarrollo conocidos |
| `PAYMENT_QR_SECRET` | En `dev` hay valor de desarrollo; en el perfil base está vacío | **sí, ≥32 chars**; no vale un secreto de desarrollo |
| `PAYMENT_WEBHOOK_SECRET` | En `dev` hay valor de desarrollo; en el perfil base está vacío | **sí, ≥32 chars**; no vale un secreto de desarrollo |
| `PAYMENT_MERCHANT_NAME`, `PAYMENT_MERCHANT_ACCOUNT`, `PAYMENT_MERCHANT_CCI` | En `dev` hay datos de ejemplo; en `prod` están vacíos. Si faltan o no son válidos (CCI de 20 dígitos, cuenta de 8–20 dígitos y nombre no vacío, sin relleno de ceros), `TRANSFERENCIA_QR` queda **DESHABILITADO** y solo se ofrece `PAGO_EN_TIENDA`. | No para arrancar; **sí** para habilitar QR |
| `PAYMENT_VERIFICATION_PROVIDER` | `MANUAL` (conciliación humana). Con `BANK_WEBHOOK` se registra el webhook firmado. | sí (`MANUAL` o `BANK_WEBHOOK`) |
| `PAYMENT_QR_BUILDER` | `HMAC_JSON` (o `MERCHANT_STATIC`) | no (tiene defecto) |
| `PAYMENT_QR_EXPIRACION_MINUTOS` | `15` | no |
| `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASS`, `RABBITMQ_VHOST` | En `dev`: `application-dev.yaml` usa por defecto `localhost/5672/guest/guest//`; `docker-compose.yml` crea el broker con `agrocorp/agrocorp` (o `RABBITMQ_USER`/`RABBITMQ_PASS` exportados). Para el quickstart, exporta `RABBITMQ_USER=agrocorp` y `RABBITMQ_PASS=agrocorp`, o cambia ambos lados. En Render gratuito el blueprint desactiva listeners y health de Rabbit; los listeners son opcionales. | no (necesarias para mensajería) |
| `PEDIDO_EXPIRACION_HORAS` | `24` (pedidos impagos) | no |
| `PEDIDO_EXPIRACION_QR_HORAS` | `2` (reserva con pago QR) | no |
| `PEDIDO_MAX_PENDIENTES` | `3` (máximo de pedidos `PENDIENTE` por cliente) | no |
| `PEDIDO_COSTO_ENVIO` | `15.00` (se suma cuando `modoEntrega=ENVIO`) | no |
| `APP_SEED_ENABLED` | `true` en base/dev; `false` por defecto en `prod` y fijado en `render.yaml` | no (recomendado `false`) |
| `DB_POOL_MAX`, `DB_POOL_MIN` | Hikari en `prod`: `5` y `1` (ajustado al plan gratuito de Neon); configurables por entorno | no |
| `DEMO_PASSWORD` | Vacío. Solo en desarrollo: si tiene ≥12 caracteres crea las cuentas demo; nunca debe definirse en producción. | no (nunca en prod) |
| `AUTH_MAX_INTENTOS` | `3` | no |
| `AUTH_BLOQUEO_NIVEL1_SEGUNDOS` | `60` | no |
| `AUTH_BLOQUEO_NIVEL2_SEGUNDOS` | `600` | no |
| `AUTH_IP_MAX_FALLOS` | `20` | no |
| `APP_IMAGENES_DIR` | `uploads` (respaldo en disco para archivos heredados; las subidas nuevas van a la tabla `imagenes_archivo`) | no |
| `APP_IMAGENES_MAX_MB` | `5` | no |
| `CORS_ORIGINS` | `http://localhost:4200` en dev; `https://agrocorp-web.onrender.com` en Render | sí (URL del frontend) |
| `TZ` | `America/Lima` (fijado en `render.yaml`) | recomendado |
| `CHATBOT_AI_ENABLED`, `CHATBOT_AI_KEY` | `false` / vacío; la IA externa es opcional, hay base local por palabras clave | no |

En **todos** los perfiles la aplicación **falla al arrancar** si falta `JWT_SECRET`,
`PAYMENT_QR_SECRET` o `PAYMENT_WEBHOOK_SECRET`, o si tienen menos de 32 caracteres
(`ConfiguracionObligatoria`). Con el perfil `prod` además se rechazan los valores de
desarrollo conocidos. No hay secretos ni credenciales hardcodeados en el perfil base
ni en `application-prod.yaml`.

**Render:** `render.yaml` versiona la API (Docker) y el frontend estático; la base
es PostgreSQL de Neon (externa). El blueprint no sustituye las variables
`sync: false` del servicio ya creado: verifica en el dashboard `SPRING_PROFILES_ACTIVE=prod`,
`DB_*` (host directo de Neon), `CORS_ORIGINS`, `APP_SEED_ENABLED=false`,
`TZ=America/Lima` y, si quieres habilitar QR, los `PAYMENT_MERCHANT_*` reales.
Si el servicio no tiene los secretos, Render los genera al aplicar el blueprint; si
ya existía, confirma que siguen definidos y rota cualquier valor que haya estado
expuesto.

> **Plan gratuito de Render (pendiente manual):** el servicio se suspende tras
> 15 minutos sin tráfico y el primer acceso tarda en despertar. Es una limitación
> del plan, no del código; para cobrar pagos reales se necesita un plan de pago o
> un monitor externo que mantenga la instancia activa.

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

- `ManualReconciliationProvider` (defecto, `PAYMENT_VERIFICATION_PROVIDER=MANUAL`):
  **no simula un banco**. El pago declarado queda `EN_VERIFICACION` y un humano
  lo aprueba desde el panel viendo el abono real. La aprobación solo se permite
  sobre pagos `EN_VERIFICACION` (o `PENDIENTE` de caja) y pedidos `PENDIENTE`
  no vencidos.
- `BankWebhookProvider`: la evidencia llega por webhook firmado. El controlador
  `POST /api/pagos/webhook` **solo se registra** cuando
  `PAYMENT_VERIFICATION_PROVIDER=BANK_WEBHOOK` (S2); en modo manual el endpoint
  no existe.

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
5. `PagoService.confirmarDesdeWebhook` bloquea primero el pedido y luego el pago,
   aplica la regla única, es idempotente por `transactionId` y responde 409 con
   montos si no cuadra. Si el pedido está `CANCELADO` (o no está `PENDIENTE`),
   rechaza con 409 `ORDEN_INVALIDA` y registra el pago como `RECHAZADO` con nota
   de reembolso manual; **nunca** revive el pedido a `PAGADO` (N4).
6. La conciliación manual sigue disponible como respaldo para pagos válidos.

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
  devuelve el mismo status (401), mensaje y campo `intentosRestantes` que una
  contraseña incorrecta (H15). Limitación residual: una cuenta inexistente no
  llega a 429 porque no hay fila de usuario que bloquear.
- **Auditoría de intentos:** los fallos se guardan en `intento_login` dentro de
  una transacción `REQUIRES_NEW`, de modo que el rollback del 401 no borra la
  fila (H14). Los registros usan la tabla `intento_registro` y una cuota separada
  (H16).
- Durante un bloqueo activo, una contraseña correcta también recibe 429.

### 3.5 Riesgos residuales

| Riesgo | Estado |
|---|---|
| **No hay integración bancaria real** | `ManualReconciliationProvider` por defecto. Requiere credenciales del banco. |
| **Webhook sin probar contra un banco real** | Firma HMAC validada y cubierta por diseño; solo se registra con `PAYMENT_VERIFICATION_PROVIDER=BANK_WEBHOOK`; falta el contrato exacto del proveedor. |
| **CAPTCHA (BR-A11)** | No implementado (era "opcional recomendado"). |
| **Reembolso** | Se registra `REEMBOLSADO`; la devolución efectiva de dinero es manual/contable. |
| **Lock distribuido** | Se usan locks de BD (`FOR UPDATE SKIP LOCKED`, `PESSIMISTIC_WRITE`), no ShedLock. Correcto para una instancia o varias con la misma BD. |
| **Frontend admin** | Implementado: panel por roles (ADMIN, AGRONOMO, CAJERO), `/admin/pagos`, `/admin/caja`, `/admin/bloqueados` y `/admin/dlq`. |
| **Datos del comercio para QR** | Sin `PAYMENT_MERCHANT_CCI` (20 dígitos), cuenta y nombre reales, la transferencia QR se deshabilita y solo queda `PAGO_EN_TIENDA`. No hay CCI ni cuentas inventadas. |
| **Páginas legales / RUC visible** | Pendiente: libro de reclamaciones, política de privacidad y aviso con RUC/cuentas oficiales requieren textos y datos reales del titular. |
| **SLA de notificaciones** | Los consumidores registran el evento; el envío real de correo no está conectado. |
| **RabbitMQ en Render gratuito** | El blueprint desactiva listeners y health de Rabbit; el outbox se publica cada 24 h mientras el servicio está despierto. Aceptable para demo, no para cobrar pagos reales. |

---

## 4. API

### Público / autenticado

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/api/auth/login` | Login con bloqueo progresivo |
| `POST` | `/api/auth/register` | Registro neutro (H15): responde `201` con el mismo mensaje exista o no el correo y no devuelve token; rate limit 5/h por IP |
| `GET` | `/api/auth/me` | Perfil del token |
| `GET` | `/api/pagos/metodos` | **Público (S1/C4):** `{transferenciaQrDisponible, metodos:[{codigo,disponible,descripcion}]}`; orden `PAGO_EN_TIENDA`, `TRANSFERENCIA_QR` |
| `POST` | `/api/pedidos` | Crea pedido, valida stock y datos N10, calcula IGV/envío/total |
| `GET` | `/api/pedidos` | Lista pedidos del usuario (ADMIN ve todos) |
| `GET` | `/api/pedidos/{id}` | Detalle con pago activo |
| `PATCH` | `/api/pedidos/{id}/estado?estado=` | Transición validada; cancelar con pago `EN_VERIFICACION` se bloquea al cliente |
| `POST` | `/api/pedidos/{id}/pago/intencion` | Crea/reutiliza intención (`TRANSFERENCIA_QR` o `PAGO_EN_TIENDA`) |
| `GET` | `/api/pedidos/{id}/pago/qr` | PNG del QR (`image/png`, `no-store`); solo pagos QR |
| `GET` | `/api/pedidos/{id}/pago` | Estado + eventos |
| `POST` | `/api/pedidos/{id}/pago/confirmar` | Declara el pago (409 con montos si no coincide) |
| `GET` | `/api/calificaciones/mias` | Calificaciones propias; exige JWT y se evalúa antes del `GET /api/calificaciones/**` público (S5) |

**N10 — cuerpo de `POST /api/pedidos`:** además de `items` (`productoId`,
`cantidad`, `presentacionId`), exige `modoEntrega` (`RECOJO` o `ENVIO`),
`tipoComprobante` (`BOLETA` o `FACTURA`) y `documentoReceptor`. `presentacionId`
es **obligatorio** (H01): sin presentación se responde `400 PRESENTACION_INVALIDA`
y el precio sale siempre de la presentación, nunca del precio heredado del
producto. Con `ENVIO` es
obligatoria `direccionEntrega` (≤255), se suma `costoEnvio` y el pedido debe
estar dentro de `maxPendientesPorCliente`. Con `BOLETA` el documento es un DNI de
8 dígitos; con `FACTURA` es un RUC de 11 dígitos y `razonSocial` (≤200) es
obligatoria. Los importes siempre los calcula el servidor.

### Catálogo e imágenes

| Método | Ruta | Roles / descripción |
|---|---|---|
| `GET` | `/api/productos` | Público. Filtros `nombre`, `tipo`, `categoria`, `plagaId`, `etapaId`, `faseFisiologica`, `tipoAplicacion`, `soloConStock`. Cada presentación incluye `disponibles`; el producto incluye campos técnicos/regulatorios (Bloque 4) |
| `GET` | `/api/productos/{id}` | Público. Detalle con presentaciones y documentos |
| `POST` | `/api/productos` | Solo ADMIN; AGRONOMO recibe 403 `SIN_PERMISOS` |
| `PUT` | `/api/productos/{id}` | ADMIN o AGRONOMO. AGRONOMO solo puede cambiar datos técnicos/regulatorios/documentos; modificar `precio`, `stock`, `unidadesPorPresentacion` o `presentaciones` devuelve 403 `SIN_PERMISOS` |
| `DELETE` | `/api/productos/{id}` | Solo ADMIN |
| `POST` | `/api/imagenes/{carpeta}` | ADMIN/AGRONOMO. `multipart/form-data` campo `archivo`. Carpetas: `etapas`, `productos`, `variedades`, `plagas` (JPG/PNG/WEBP/GIF) y `documentos` (solo PDF). Máx. 5 MB, validación por magic bytes, sin SVG. Responde `201 {url, nombre, bytes, tipo}` |
| `GET` | `/img/{carpeta}/{archivo}` | Público. Sirve desde `imagenes_archivo` (BD), con respaldo de classpath/disco heredado; PDFs como adjunto y SVG heredado con CSP restrictiva |

### ADMIN / CAJERO

| Método | Ruta | Rol | Detalle |
|---|---|---|---|
| `GET` | `/api/admin/pagos/pendientes?estado=` | ADMIN | Cola de conciliación; por defecto `EN_VERIFICACION` (`TODOS` o un estado concreto) |
| `GET` | `/api/admin/pagos/caja/pendientes` | ADMIN, CAJERO | Cola de caja (`PagoCajaDto`): pagos `PAGO_EN_TIENDA` pendientes de pedidos `PENDIENTE` |
| `GET` | `/api/admin/pagos/{pagoId}` | ADMIN | Detalle del pago con eventos |
| `POST` | `/api/admin/pagos/{pagoId}/aprobar` | ADMIN | Body `{codigoOperacion?, montoRecibido, observacion?}`. Solo pagos `EN_VERIFICACION` o de caja `PENDIENTE` |
| `POST` | `/api/admin/pagos/{pagoId}/rechazar` | ADMIN | Body `{motivo, observacion?}`; motivos válidos en `MotivoRechazo` |
| `POST` | `/api/admin/pagos/pedidos/{pedidoId}/tienda/confirmar` | ADMIN, CAJERO | Body opcional `{observacion?}`; confirma el cobro en caja y pasa el pedido a `PAGADO` |
| `GET` / `POST` | `/api/admin/usuarios` | ADMIN | Listado y alta de usuarios |
| `PATCH` | `/api/admin/usuarios/{id}/rol`, `/api/admin/usuarios/{id}/estado` | ADMIN | Cambio de rol / activación |
| `GET` | `/api/admin/usuarios/{id}/bloqueo`, `/api/admin/usuarios/bloqueados` | ADMIN | Consulta de bloqueos |
| `POST` | `/api/admin/usuarios/{id}/desbloquear` | ADMIN | Desbloqueo con motivo |
| `GET` | `/api/admin/mensajes/dlq` | ADMIN | Listado de mensajes en DLQ |
| `POST` | `/api/admin/mensajes/dlq/{id}/reprocesar` | ADMIN | Reproceso de un mensaje |
| `GET` | `/api/admin/dashboard` | ADMIN | KPIs y stock bajo |

> **N6/N7/S4:** el cliente no puede cancelar mientras su pago está en
> `EN_VERIFICACION` (se rechaza con `PEDIDO_CANCELADO`/conflicto). Si un ADMIN o
> el sistema cancela el pedido, el pago activo se actualiza en la misma
> transacción (`COMPLETADO→REEMBOLSADO`, `EN_VERIFICACION→RECHAZADO` con motivo
> `PEDIDO_CANCELADO` y nota de reembolso manual, `PENDIENTE→EXPIRADO`). El CAJERO
> solo confirma cobros en caja; aprobar/rechazar transferencias es exclusivo de
> ADMIN.

### Webhook

`POST /api/pagos/webhook` con `X-Signature` (HMAC-SHA256 hex del cuerpo crudo).
Solo está disponible cuando `PAYMENT_VERIFICATION_PROVIDER=BANK_WEBHOOK` (S2).
Un pedido cancelado o no pendiente responde 409 `ORDEN_INVALIDA` y el pago se
registra `RECHAZADO` con nota de reembolso manual; nunca pasa el pedido a
`PAGADO` (N4).

### Códigos

`400` validación (incluye `DATOS_ENTREGA_INVALIDOS`, `COMPROBANTE_INVALIDO`) ·
`401` sin sesión/credenciales · `403` sin permisos (`SIN_PERMISOS`), no es el
dueño o firma inválida · `404` no existe · `409` conflicto de estado/monto/
duplicado (`MONTO_NO_COINCIDE`, `CODIGO_DUPLICADO`, `ORDEN_INVALIDA`,
`ESTADO_PAGO_INVALIDO`, `TRANSFERENCIA_QR_NO_DISPONIBLE`, etc.) · `410` QR
expirado · `422` no verificable · `429` bloqueo/rate limit · `502` proveedor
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

# S1/C4: métodos de pago disponibles (público). Si transferenciaQrDisponible=false,
# solo se ofrece PAGO_EN_TIENDA y /pago/intencion con TRANSFERENCIA_QR da 409.
curl -s $BASE/pagos/metodos

# N10: crear pedido con entrega y comprobante (IDs de ejemplo; usa los reales)
curl -s -X POST $BASE/pedidos -H "Authorization: Bearer $CTOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"items":[{"productoId":1,"cantidad":1,"presentacionId":1}],"modoEntrega":"RECOJO","tipoComprobante":"BOLETA","documentoReceptor":"12345678"}'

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

# Conciliación admin: aprobar (solo pagos EN_VERIFICACION)
curl -s -X POST $BASE/admin/pagos/1/aprobar -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"montoRecibido":258.00,"codigoOperacion":"OP-2"}'

# S4: cola de caja (ADMIN o CAJERO) y confirmación de cobro en tienda
curl -s $BASE/admin/pagos/caja/pendientes -H "Authorization: Bearer $TOKEN"
curl -s -X POST $BASE/admin/pagos/pedidos/1/tienda/confirmar -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"observacion":"Efectivo, ticket 001"}'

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

Hay **dos** migraciones versionadas, en este orden:

1. [`V1__esquema_inicial.sql`](src/main/resources/db/migration/V1__esquema_inicial.sql),
   consolidada e **idempotente** (`IF NOT EXISTS` / `CREATE OR REPLACE`):
2. [`V2__checks_integridad.sql`](src/main/resources/db/migration/V2__checks_integridad.sql),
   también idempotente, añade lo siguiente:
   - tabla `intento_registro` (cuota de registro separada de `intento_login`, H16);
   - `CHECK ... NOT VALID` para precios, stock, cantidades, subtotales, totales,
     envío y montos de pago (H18); se puede validar luego con
     `ALTER TABLE <tabla> VALIDATE CONSTRAINT <nombre>;`;
   - sustitución de las URLs sembradas de fotos de marcas de terceros por
     `/img/productos/insumo-generico.svg` (H28).

   **No se edita `V1`** una vez aplicada (checksum de Flyway). Los cambios de
   esquema nuevos van en `V2` o posteriores.

`V1` contiene:

- Todas las tablas y columnas del modelo actual (roles, usuarios, catálogo,
  presentaciones, pedidos/detalles, pagos, eventos, outbox, bloqueos y
  parámetros).
- Campos N10 en pedidos (`modoEntrega`, `direccionEntrega`, `tipoComprobante`,
  `documentoReceptor`, `razonSocial`, `costoEnvio`).
- Campos del Bloque 4 en `productos_quimicos` (`ingredienteActivo`,
  `registroSenasa`, `categoriaToxica`, `periodoCarenciaDias`,
  `fichaTecnicaUrl`, `hojaSeguridadUrl`, `tipoAplicacion`).
- Tabla `imagenes_archivo` para imágenes y PDF (R3/R4).
- Garantías C1 en base de datos: índice único parcial de un solo pago activo
  por pedido (`PENDIENTE`, `EN_VERIFICACION`, `COMPLETADO`), índice único
  case-insensitive de `codigo_operacion` no nulo y triggers de inmutabilidad
  sobre `pago_evento` e `intento_login`.

Configuración (`application.yaml`): `spring.flyway.enabled: true`,
`baseline-on-migrate: true`, `baseline-version: 0`, `validate-on-migrate: true`;
en **todos** los perfiles `spring.jpa.hibernate.ddl-auto: validate`. Sobre una
base existente sin historial Flyway, Flyway registra el baseline en la versión
0 y aplica `V1` (los `IF NOT EXISTS` no destruyen datos). Sobre una base vacía
aplica `V1` desde cero. La aplicación falla al arrancar si el esquema no
coincide con las entidades.

### Validación local y estado en Neon

- La migración se validó en una base PostgreSQL local de prueba (esquema
  resultante con 20 tablas, índices y triggers verificados).
- El backend arrancó contra esa base migrada: Flyway aplicó `V1`, Hibernate
  validó el esquema y se comprobaron `/api/pagos/metodos`, la imagen JPEG del
  catálogo, el fallback de un SVG heredado con CSP y el `404` de un PDF
  inexistente.
- **Neon (producción) aún no tenía aplicadas estas migraciones al cerrar esta
  iteración.** `V1` y `V2` se aplicarán en el siguiente despliegue del backend;
  antes de desplegar, tomar un respaldo. El procedimiento no borra datos.
  Antes de aplicar el índice único de `pagos.codigo_operacion` conviene revisar
  duplicados históricos.

### Rollback documentado

Flyway Community no usa migraciones `undo`. El rollback seguro consiste en
**detener la aplicación, respaldar y restaurar** el estado anterior de la base
(nunca ejecutar `flyway clean` sobre producción; `clean-disabled: true` está
fijado en `dev` y `prod`):

```bash
# Respaldo previo (antes de migrar o antes de revertir)
pg_dump -Fc -d "$DATABASE_URL" > backup_antes.dump

# Revertir: detener la API y restaurar el respaldo en una base vacía/controlada
pg_restore --clean --if-exists --no-owner -d "$DATABASE_URL" backup_antes.dump
```

Si el rollback se hace en local sobre una base de pruebas, puede recrearse la
base y volver a aplicar `V1` y `V2`; en producción, la restauración del respaldo
es el procedimiento documentado. **Nunca** ejecutar un rollback con la aplicación
en marcha.

---

## 7. Estado del frontend

### Implementado y compilando (`npm run build` → success)

- **Panel por roles (F4):** `/admin` solo para `ADMIN`, `AGRONOMO` o `CAJERO`
  según `roleGuard`/`adminInicioGuard`; cada ruta declara sus roles y el backend
  los vuelve a exigir. `ADMIN` ve dashboard, catálogo, caja, pagos, pedidos,
  usuarios y calificaciones; `AGRONOMO` solo catálogo (insumos, variedades,
  etapas, plagas); `CAJERO` solo caja.
- **Conciliación de pagos (N7):** `/admin/pagos` lista pagos por estado, muestra
  detalle/eventos y permite aprobar o rechazar transferencias `EN_VERIFICACION`.
- **Caja (N7/S4):** `/admin/caja` consume `GET /api/admin/pagos/caja/pendientes`
  y confirma cobros en tienda (`POST /api/admin/pagos/pedidos/{pedidoId}/tienda/confirmar`).
- **Checkout (N10):** modo `RECOJO`/`ENVIO` con dirección obligatoria en envíos,
  comprobante `BOLETA` (DNI de 8 dígitos) o `FACTURA` (RUC de 11 dígitos y razón
  social), y desglose `Subtotal (sin IGV)`, `IGV (18 %)`, envío y total
  calculados por el servidor.
- **Métodos de pago (S1/C4):** la UI consulta `GET /api/pagos/metodos`, oculta o
  deshabilita `TRANSFERENCIA_QR` cuando `transferenciaQrDisponible=false` y
  degrada a `PAGO_EN_TIENDA` si el backend responde `TRANSFERENCIA_QR_NO_DISPONIBLE`.
  Nunca muestra “Pagado” antes de `COMPLETADO`.
- **Carrito por usuario (F3):** clave `agrocorp_carrito_<userId>` (o
  `agrocorp_carrito_anon`), limpieza al cerrar sesión y recarga/reconciliación de
  precios, stock y productos retirados al entrar con otro usuario o al checkout.
- **Disponibilidad real (F2):** catálogo, detalle y carrito usan
  `presentacion.disponibles` en lugar de dividir stock en el cliente; los precios
  se rotulan `+ IGV`.
- **Catálogo técnico y archivos (Bloque 4 / R3-R4):** formulario y detalle de
  insumos con campos técnicos/regulatorios y adjuntos; `app-subir-imagen` sube
  imágenes (JPG/PNG/WEBP/GIF) o PDF según carpeta; edición de `AGRONOMO` mantiene
  en solo lectura precio, stock y presentaciones.
- **Login (BR-A03/A04/A14):** muestra intentos restantes en 401 y cuenta
  regresiva con botón bloqueado en 429.
- **Registro neutro (H15):** muestra el mensaje genérico del backend y redirige
  al login; ya no inicia sesión automáticamente.
- **Cuentas bloqueadas (H12):** `/admin/bloqueados` lista, detalla y desbloquea
  con motivo (solo ADMIN).
- **DLQ (H12):** `/admin/dlq` lista los mensajes muertos y permite reprocesarlos
  (solo ADMIN).
- **404 real (H27):** página propia dentro del shell para rutas inexistentes.
- **Carrito en móvil (H27):** el botón de contacto flotante se oculta en
  `/carrito` para no tapar el subtotal a 375 px.
- **Portada liviana (H26):** imagen optimizada a 1600×620 (≈337 KB) y eliminados
  los PNG duplicados no usados.
- **Pipes y modelos:** `estadoPago`, `modalidadPago`, `motivoRechazo` y
  `cuentaRegresiva`; DTOs alineados con el backend.

### Pendiente (documentado, no implementado)

| Pantalla | Estado |
|---|---|
| Páginas legales / RUC visible (libro de reclamaciones, privacidad, aviso de cuentas oficiales) | **Pendiente:** requieren textos y datos reales del titular; no se inventan |
| Portada en WebP/AVIF | **Pendiente:** no había herramienta de conversión en el entorno; se dejó JPEG optimizado (1600×620, ~337 KB) |
| Fotos propias de productos | **Pendiente:** se usa una ilustración genérica (`insumo-generico.svg`); las fotos reales deben aportarse |
| Reembolso automático / integración bancaria real / envío real de correo | **Pendiente:** fuera del alcance del frontend; el backend registra estados y notas manuales |

---

## 8. Pruebas

### Evidencia ejecutada (2026-12-22)

- **Unitarias: 89 pruebas en 18 clases, 0 fallos/errores** (`mvn test`; el
  plugin surefire excluye expresamente las Testcontainers, que corren con
  `mvn verify`):

  | Clase | Pruebas |
  |---|---|
  | `PagoValidatorTest` | 18 |
  | `PedidoServiceImplTest` | 10 |
  | `LoginAttemptServiceTest` | 8 |
  | `ImagenStorageServiceTest` | 7 |
  | `ProductoServiceImplTest` | 6 |
  | `ProductoPresentacionTest` | 6 |
  | `CatalogoCampanaTest` | 4 |
  | `ChatbotServiceImplTest` | 4 |
  | `AuthServiceImplTest` | 4 |
  | `DataSeederTest` | 3 |
  | `AdminServiceImplTest` | 3 |
  | `ClientIpResolverTest` | 3 |
  | `IpRateLimitServiceTest` | 3 |
  | `EventosConsumerTest` | 3 |
  | `PresentacionesSeederTest` | 2 |
  | `ImagenControllerTest` | 2 |
  | `GlobalExceptionHandlerTest` | 2 |
  | `ParametroManejoServiceImplTest` | 1 |

- **Compilación/empaquetado:** `mvn -o -q test-compile` (incluye las clases de
  integración) y `mvn -o -q -DskipTests package` finalizaron correctamente.
- **Migraciones `V1` y `V2`:** `V1` se validó antes en PostgreSQL local; `V2`
  se revisó contra los nombres reales de columnas de `V1` (este entorno no tiene
  un PostgreSQL disponible para ejecutarla). **Ninguna se aplicó en Neon.**
- **Frontend:** `npm run build` (Angular 22.3.4) finalizó correctamente; bundle
  inicial aproximado de 426 kB sin comprimir. `npm audit` → **0 vulnerabilidades**
  tras alinear Angular en 22.3.4 y `@angular/build` en 22.3.2.

### Integración (compila, no ejecutada en esta iteración)

Los archivos de integración con Testcontainers PostgreSQL 18 + RabbitMQ 4
(`AgriculturaApplicationTests`, `PagoFlujoIntegrationTest`,
`PagoCriticoIntegrationTest`, `AuthBloqueoIntegrationTest`,
`MensajeriaIntegrationTest`) **compilan** con el código actual, pero **no se
ejecutaron en este entorno porque el daemon de Docker no estaba disponible**.
No se afirma que hayan pasado en esta iteración; deben correrse con Docker
activo:

```bash
cd agricultura
./mvnw.cmd clean verify
```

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
  Dockerfile                 Imagen del backend para Render
  docker-compose.yml         PostgreSQL 18 + RabbitMQ 4 (+ Mailpit opcional)
  src/main/java/com/mango/agricultura/
    config/        SecurityConfig, ConfiguracionObligatoria, RabbitConfig,
                   App/Jwt/Cors/Pago/PedidoProperties, DataSeeder, filtros
    controller/    Auth, Pedido, Pago, PagoMetodos, Webhook, AdminPago,
                   AdminSeguridad, Admin, Producto, Imagen, ArchivoPublico
    dto/           contratos de la API (incluye PagoCajaDto, ImagenSubidaDto)
    exception/     BusinessException + GlobalExceptionHandler
    job/           OutboxRelayJob, PagoExpiracionJob, PedidoExpiracionJob
    mapper/        PedidoMapper, ProductoMapper
    model/         entidades JPA + EstadoPago/ModalidadPago/MotivoRechazo
    repository/    Spring Data JPA
    service/
      auth/        LoginAttemptService, IpRateLimitService
      impl/        Pedido, Auth, Admin, Producto, Calificacion, Chatbot,
                   ImagenStorageService
      messaging/   OutboxService, EventosConsumer, DlqAdminService
      payment/     PagoValidator, PagoServiceImpl, providers
      qr/          QrPayloadBuilder, generador PNG
  src/main/resources/db/migration/V1__esquema_inicial.sql
  src/main/resources/db/migration/V2__checks_integridad.sql
  src/main/resources/static/img/productos/insumo-generico.svg
  src/test/java/...           18 clases unitarias + integración Testcontainers
frontend/src/app/...         Angular 22 standalone
Documentacion/               Diseño funcional, UX/UI y dominio
render.yaml                  Blueprint Render (API Docker + web estático)
```
