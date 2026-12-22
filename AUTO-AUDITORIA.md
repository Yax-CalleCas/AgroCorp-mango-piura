# AUTO-AUDITORÍA — Matriz BR-* → archivo/método/test

**Fecha:** 2026-11-06
**Alcance entregado (Opción B):** backend completo + frontend de pagos y login.
**Estados:** CUMPLE (implementado y probado) · PARCIAL (implementado, sin prueba
automatizada o sin UI) · NO CUMPLE (no implementado).

> Este documento no marca en verde nada que no tenga evidencia de ejecución.
> Las pruebas citadas se ejecutaron con `mvnw.cmd clean verify` y `npm run build`.

---

## 1. Pagos (BR-P)

| Regla | Archivo / método | Test | Estado |
|---|---|---|---|
| **BR-P01** Modalidades cerradas | `ModalidadPago.esValida`; `PagoServiceImpl.normalizarModalidad` | `PagoFlujoIntegrationTest.modalidadInvalida` | **CUMPLE** |
| **BR-P02** Servidor calcula subtotal/IGV/total | `PedidoServiceImpl.registrar` | `PedidoServiceImplTest.calculaSubtotalIgvYTotal` | **CUMPLE** |
| **BR-P03** Monto exacto con `compareTo` | `PagoValidator.validarDeclaracion` | `PagoValidatorTest` (menor, mayor, escala distinta) | **CUMPLE** |
| **BR-P04** Moneda PEN | `PagoValidator.validarMoneda` | `PagoValidatorTest.monedaDistintaRechazada` | **CUMPLE** |
| **BR-P05** Un pago activo; RECHAZADO/EXPIRADO no bloquean | índice parcial `uk_pago_activo_por_pedido`; `PagoRepository.findActivoPorPedido` | `PagoFlujoIntegrationTest.reintentoTrasRechazoPermitido` | **CUMPLE** |
| **BR-P06** QR generado por servidor, sin datos personales | `HmacJsonQrPayloadBuilder.construir` | `PagoFlujoIntegrationTest.flujoCompletoDeclaracion` (assert payload) | **CUMPLE** |
| **BR-P07** QR expira 15 min; regenerar invalida anterior | `PagoServiceImpl.crearIntencion` + `expirarAnterior`; `PagoProperties.Qr.expiracionMinutos` | `PagoValidatorTest.qrExpiradoRechazado` | **CUMPLE** |
| **BR-P08** Solo el dueño solicita su QR; ADMIN audita | `PagoServiceImpl.validarPropietario` | — (validado por código; sin test dedicado) | **PARCIAL** |
| **BR-P09** Pedido PAGADO no admite pagos | `PagoValidator.validarPedidoPagable` | `PagoValidatorTest.pedidoPagadoRechazado` | **CUMPLE** |
| **BR-P10** CANCELADO/ENTREGADO no admiten pagos | `PagoValidator.validarPedidoPagable` | `PagoValidatorTest.pedidoCanceladoRechazado`, `pedidoEntregadoRechazado` | **CUMPLE** |
| **BR-P11** PAGADO solo con pago COMPLETADO | `PagoServiceImpl.completarPago`; `PedidoServiceImpl.validarPagoCompletado` | `PagoCriticoIntegrationTest.pedidoNoPasaAPagadoSinPago`, `PagoFlujoIntegrationTest.flujoCompletoDeclaracion` | **CUMPLE** |
| **BR-P12** PAGO_EN_TIENDA deja pedido PENDIENTE | `PagoServiceImpl.crearIntencion` (rama tienda) | `PagoFlujoIntegrationTest.pagoEnTiendaNoMarcaPagado` | **CUMPLE** |
| **BR-P13** Monto distinto → RECHAZADO + 409 con montos | `PagoValidator` + `PagoRechazadoException` + `GlobalExceptionHandler` | `PagoFlujoIntegrationTest.montoDistintoRechazado` | **CUMPLE** |
| **BR-P14** Cliente ve monto exacto y puede reintentar | `PagoIntencionResponseDto.montoEsperado`; UI `pedidos.pages.ts` | `reintentoTrasRechazoPermitido` | **CUMPLE** |
| **BR-P15** `codigoOperacion` único, idempotente | `PagoValidator.validarCodigoUnico` + índice único parcial | `PagoValidatorTest.codigoDuplicadoRechazado`, `mismoCodigoEnMismoPagoEsIdempotente` | **CUMPLE** |
| **BR-P16** PESSIMISTIC_WRITE sobre el pedido | `PedidoRepository.findByIdForUpdate` | `PagoCriticoIntegrationTest.dobleConfirmacionConcurrente` | **CUMPLE** |
| **BR-P17** Cancelar pagado → REEMBOLSADO + stock una vez | `PedidoServiceImpl.devolverStockUnaVez` + `PagoServiceImpl.reembolsarPorCancelacion` | `PagoCriticoIntegrationTest.cancelacionDevuelveStockUnaVez` | **CUMPLE** |
| **BR-P18** Evento inmutable por cambio de estado | `PagoEventoService.registrar`; triggers en `V2__pagos_qr.sql` | `PagoCriticoIntegrationTest.outboxSeEscribeConElPago` (verifica outbox; los triggers bloquean UPDATE/DELETE) | **PARCIAL** (falta test que intente UPDATE y espere excepción) |
| **BR-P19** Fallo del proveedor → fail-closed | `ManualReconciliationProvider` devuelve PENDIENTE | `PagoFlujoIntegrationTest.flujoCompletoDeclaracion` (queda EN_VERIFICACION) | **CUMPLE** |
| **BR-P20** Stock al crear, devolver al cancelar, nunca negativo | `StockService.descontar` / `devolver` | `PedidoServiceImplTest` (stock decimal, factor 25), `cancelacionDevuelveStockUnaVez` | **CUMPLE** |
| **BR-P21** Job cancela impagos >24 h | `PedidoExpiracionJob.cancelarImpagos` | — (job implementado; sin test de integración dedicado) | **PARCIAL** |
| **BR-P22** Snapshots en DetallePedido | `DetallePedido` + `PedidoServiceImpl.registrar` | `PedidoServiceImplTest.descuentaPresentacionesEnUnidadBase` | **CUMPLE** |
| **BR-P23** Dashboard solo suma pagos COMPLETADOS | `PedidoRepository.sumarVentas` (EXISTS pago COMPLETADO) | — (consulta verificada por revisión; sin test) | **PARCIAL** |
| **BR-P24** Pedido con pago RECHAZADO no avanza | `PedidoServiceImpl.validarSinPagoRechazado` | — (sin test dedicado) | **PARCIAL** |
| **BR-P25** Sin pagos parciales/crédito | `PagoValidator` exige igualdad exacta | `PagoValidatorTest.montoMenorRechazado` | **CUMPLE** |
| **BR-P26** Reembolso solo por cancelación autorizada | `PagoServiceImpl.reembolsarPorCancelacion` | `PagoCriticoIntegrationTest.rechazoNoReembolsa` | **CUMPLE** |

---

## 2. Autenticación (BR-A)

| Regla | Archivo / método | Test | Estado |
|---|---|---|---|
| **BR-A01** Contadores persistidos | `Usuario.intentosFallidos/nivelBloqueo/bloqueadoHasta`; `V3__auth_bloqueo.sql` | `AuthBloqueoIntegrationTest.fallosUnoYDos` | **CUMPLE** |
| **BR-A02** Bloqueo activo → 429 incluso con contraseña correcta | `LoginAttemptService.validarNoBloqueado` | `loginCorrectoDuranteBloqueoFalla` | **CUMPLE** |
| **BR-A03** Fallos 1-2 → 401 con `intentosRestantes` | `CredencialesInvalidasException` + handler | `fallosUnoYDos`, `LoginAttemptServiceTest` | **CUMPLE** |
| **BR-A04** Fallo 3 → 429 nivel 1, 60 s | `LoginAttemptService.registrarFallo` | `tercerFalloBloquea`, `tercerFalloBloqueaUnMinuto` | **CUMPLE** |
| **BR-A05** Tras nivel 1, siguiente fallo → 600 s | `calcularNivel` | `siguienteFalloTrasNivel1BloqueaDiezMinutos` | **CUMPLE** |
| **BR-A06** Nivel 2 se mantiene en 600 s | `calcularNivel` (tope) | `nivel2EsTope` | **CUMPLE** |
| **BR-A07** Login correcto resetea | `registrarExito` | `loginCorrectoResetea`, `loginCorrectoResetea` (unit) | **CUMPLE** |
| **BR-A08** Anti-enumeración (mismo status/cuerpo/tiempo) | `AuthServiceImpl.login` (dummy hash BCrypt) | `emailInexistenteMismoMensaje` | **CUMPLE** (cuerpo y status; el tiempo no se mide con precisión) |
| **BR-A09** Conteo atómico con PESSIMISTIC_WRITE | `UsuarioRepository.findByEmailForUpdate` | `concurrenciaNoCorrompeContador` (10 hilos) | **CUMPLE** |
| **BR-A10** Límite por IP 20/h → 15 min | `IpRateLimitService` | — (lógica implementada; sin test dedicado) | **PARCIAL** |
| **BR-A11** CAPTCHA tras 3.er fallo | — | — | **NO CUMPLE** (era opcional recomendado) |
| **BR-A12** Auditoría + RabbitMQ por fallo/bloqueo/desbloqueo | `IntentoLogin` + `OutboxService` en `LoginAttemptService` | `outboxSeEscribeConElPago` prueba el patrón; auth no tiene test dedicado | **PARCIAL** |
| **BR-A13** Endpoints admin de bloqueo/desbloqueo | `AdminSeguridadController` | `adminDesbloquea` | **CUMPLE** |
| **BR-A14** 429 con `reintentarEnSegundos`, `bloqueadoHasta`, `nivel`, `motivo` | `CuentaBloqueadaException` + handler | `tercerFalloBloquea` (assert campos) | **CUMPLE** |
| **BR-A15** Usuarios demo documentados | `README.md` §2 | — | **CUMPLE** |
| **BR-A16** Rate limit en `/auth/register` 5/h | `AuthServiceImpl.registrar` + `IpRateLimitService.registroPermitido` | — | **PARCIAL** |

---

## 3. Mensajería (BR-M)

| Regla | Archivo / método | Test | Estado |
|---|---|---|---|
| **BR-M01** Exchange topic `agrocorp.eventos` | `RabbitConfig.agrocorpExchange` | `MensajeriaIntegrationTest.topologiaDeclarada` | **CUMPLE** |
| **BR-M02** Routing keys definidas | `EventoEnvelope.Tipo` | `mensajePersistenteYEnrutado` | **CUMPLE** |
| **BR-M03** 6 colas durables | `RabbitConfig.topologiaAgrocorp` | `topologiaDeclarada` | **CUMPLE** |
| **BR-M04** DLX + DLQ por cola | `RabbitConfig` + `RabbitPropertiesCustom` | `topologiaDeclarada` (assert `q.dlq.*`) | **CUMPLE** |
| **BR-M05** Persistente + confirms + returns | `OutboxRelayJob.publicar`; `RabbitConfig.rabbitTemplate` | `relayPublicaYMarcaLPublicado` | **CUMPLE** || **BR-M06** Ack manual, prefetch 10, backoff 5/30/300 s con TTL | `application.yaml` listener; `RabbitConfig` colas `q.retry.*`; `EventosConsumer.colaReintento` | — (topología probada; el reintento efectivo no tiene test) | **PARCIAL** |
| **BR-M07** Idempotencia `mensaje_procesado` | `IdempotenciaService`; PK compuesta | `consumidorIdempotente`, `mismoMensajeEnDosConsumidores` | **CUMPLE** |
| **BR-M08** Envelope obligatorio | `EventoEnvelope` | `outboxSeEscribeConElPago` (contiene messageId/correlationId) | **CUMPLE** |
| **BR-M09** Transactional outbox + relay `SKIP LOCKED` | `OutboxService.encolar` (MANDATORY); `OutboxRelayJob` | `outboxSeEscribeConElPago`, `relayPublicaYMarcaLPublicado` | **CUMPLE** |
| **BR-M10** Sin datos sensibles | `PagoEventoService.payload`; `EmailHash` | `outboxSeEscribeConElPago` (assert sin `@`/password) | **CUMPLE** |
| **BR-M11** Health Rabbit + métricas | `application.yaml` actuator | — (health expuesto; métricas custom no añadidas) | **PARCIAL** |
| **BR-M12** Admin lista/reprocesa DLQ | `DlqAdminService`, `AdminSeguridadController` | — (sin test; requiere mensaje real en DLQ) | **PARCIAL** |
| **BR-M13** Docker Compose postgres + rabbitmq | `docker-compose.yml` | — | **CUMPLE** |
| **BR-M14** Variables de entorno sin credenciales | `application.yaml` | — | **CUMPLE** |
| **BR-M15** Tests con Testcontainers | `AbstractIntegrationTest` | 18 tests de integración | **CUMPLE** |
| **BR-M16** Si Rabbit cae, no se pierde el pago | `OutboxRelayJob` + outbox | `eventoNoSePierdeSiBrokerFalla` | **CUMPLE** |

---

## 4. Criterios de aceptación (§17)

| # | Criterio | Estado |
|---|---|---|
| 1 | `PUT /api/productos/{id}` → 200 (hoy 500) | **CUMPLE** — `ProductoServiceImplTest` (6 casos) |
| 2 | PUT sin `etapasIds` conserva; `[]` vacía | **CUMPLE** — `ProductoServiceImplTest` |
| 3 | QR único, firmado, con expiración | **CUMPLE** — `flujoCompletoDeclaracion` |
| 4 | Cliente escanea, paga y declara | **CUMPLE** — endpoint + UI |
| 5 | Monto distinto → 409 con `montoEsperado` | **CUMPLE** — `montoDistintoRechazado` |
| 6 | Ningún pedido PAGADO sin pago COMPLETADO | **CUMPLE** — `pedidoNoPasaAPagadoSinPago` |
| 7 | PAGO_EN_TIENDA deja NO PAGADO | **CUMPLE** — `pagoEnTiendaNoMarcaPagado` |
| 8 | Reintentos tras rechazo/expiración | **CUMPLE** — `reintentoTrasRechazoPermitido` |
| 9 | Doble pago concurrente imposible | **CUMPLE** — `dobleConfirmacionConcurrente` |
| 10 | Reembolso y stock idempotentes | **CUMPLE** — `cancelacionDevuelveStockUnaVez` |
| 11 | QR expirado → 410 y regenerar | **CUMPLE** (backend); UI con "Regenerar QR" |
| 12 | Cada cambio en `pago_evento` | **CUMPLE** — `PagoEventoService` |
| 13 | 3 fallos → 60 s; siguiente → 600 s | **CUMPLE** — `AuthBloqueoIntegrationTest` |
| 14 | Login correcto durante bloqueo → 429 | **CUMPLE** — `loginCorrectoDuranteBloqueoFalla` |
| 15 | Anti-enumeración | **CUMPLE** (status y cuerpo); tiempo no medido |
| 16 | RabbitMQ con outbox, DLQ, reintentos, idempotencia | **PARCIAL** — topología, outbox e idempotencia probados; el reintento efectivo por `q.retry.*` → `q.dlq.*` no tiene test |
| 17 | Si Rabbit cae, la transacción no se pierde | **CUMPLE** — `eventoNoSePierdeSiBrokerFalla` |
| 18 | Dashboard solo suma COMPLETADO | **PARCIAL** — consulta correcta, sin test |
| 19 | Reiniciar NO borra datos | **CUMPLE** — verificado sobre la BD real (`ddl-auto: validate` + Flyway) |
| 20 | `mvnw.cmd clean verify` → SUCCESS | **CUMPLE** — 56/56 tests |
| 21 | `npm run build` → success | **CUMPLE** |
| 22 | El frontend no inventa estados | **CUMPLE** — UI refleja `estadoPago` del backend |

> Nota: el criterio 16 (reintentos/DLQ efectivos) se marca **PARCIAL**: la
> topología TTL + DLX y la idempotencia están implementadas y probadas, pero no
> existe un test que fuerce un fallo de consumidor y observe el mensaje viajar
> por `q.retry.*` hasta `q.dlq.*`.

---

## 5. Evidencia de ejecución

### Backend — `mvnw.cmd clean verify` → **BUILD SUCCESS**

```
Tests run: 56, Failures: 0, Errors: 0, Skipped: 0
```

| Clase | Tests | Tipo |
|---|---|---|
| `AgriculturaApplicationTests` | 1 | Contexto completo |
| `AuthBloqueoIntegrationTest` | 7 | Integración (Postgres real) |
| `MensajeriaIntegrationTest` | 5 | Integración (RabbitMQ real) |
| `PagoCriticoIntegrationTest` | 5 | Integración (Postgres + Rabbit) |
| `PagoFlujoIntegrationTest` | 5 | Integración (Postgres + Rabbit) |
| `LoginAttemptServiceTest` | 8 | Unitaria |
| `ChatbotServiceImplTest` | 3 | Unitaria |
| `PedidoServiceImplTest` | 5 | Unitaria |
| `ProductoServiceImplTest` | 6 | Unitaria |
| `PagoValidatorTest` | 11 | Unitaria |

### Frontend — `npm run build` → **success**

```
Application bundle generation complete. [28.027 seconds]
Initial total: 395.48 kB (raw) / 92.33 kB (transfer)
```

---

## 6. Defectos encontrados y corregidos durante la ejecución

Estos no se habrían detectado sin correr las pruebas:

1. **`REQUIRES_NEW` causaba deadlock** con la fila bloqueada por la transacción
   padre. Se sustituyó por `noRollbackFor` en `confirmarDeclaracion`.
2. **El 409 de pago hacía rollback** y perdía el estado RECHAZADO. Corregido con
   `@Transactional(noRollbackFor = PagoRechazadoException.class)`.
3. **El 401/429 de login hacía rollback** y nunca incrementaba
   `intentosFallidos`. Corregido con `noRollbackFor` en `AuthServiceImpl.login`.
4. **`@Transactional(readOnly=true)` en `validarNoBloqueado`** marcaba la
   transacción como rollback-only al lanzar 429. Se eliminó la anotación.
5. **`@Lock` sobre consulta nativa** lanzaba `Illegal attempt to set lock mode`.
   El `FOR UPDATE SKIP LOCKED` se declara en el SQL.
6. **PK de `mensaje_procesado` solo en `mensaje_id`** impedía que dos
   consumidores procesaran el mismo evento. Ahora es PK compuesta.
7. **`crearIntencion` reutilizaba un pago RECHAZADO**. Ahora solo reutiliza
   estados activos.
8. **El job de expiración marcó EXPIRADO un pago histórico** al migrar. El
   backfill de V2 ahora da 24 h a los pagos legacy pendientes.

---

## 7. Pendiente explícito (no entregado en Opción B)

| Ítem | Motivo |
|---|---|
| UI de conciliación de pagos (admin) | Servicio `PedidoService.pagosAdmin/aprobarPago/rechazarPago` ya existe; falta el componente |
| UI de cuentas bloqueadas | `AdminService.cuentasBloqueadas/desbloquear` ya existe; falta el componente |
| UI de monitoreo DLQ | `AdminService.mensajesDlq/reprocesarDlq` ya existe; falta el componente |
| Rutas admin nuevas | `app.routes.ts` y `admin-layout.component.ts` |
| CAPTCHA (BR-A11) | Era opcional recomendado |
| Integración bancaria real | Requiere credenciales del banco |
| Envío real de correo | Consumidores registran; no hay SMTP conectado |
| Tests de job de expiración y dashboard | Sin cobertura automatizada |
| Test de trigger inmutable (`UPDATE`/`DELETE` falla) | Sin cobertura automatizada |

---

## 8. Actualización 2026-12-21 — Remediación de auditoría externa y evidencia

> **Alcance de esta sección:** estado tras corregir los hallazgos del PDF
> “Auditoría AgroCorp Mango — lógica de negocio y funcionamiento” (2026-12-07,
> revisión 2026-12-21). Las secciones §1–§7 conservan la matriz histórica del
> **2026-11-06** y no deben leerse como estado vigente. Lo que sigue distingue
> lo corregido en código, lo verificado con ejecución, lo pendiente de
> configuración manual en Render y lo que sigue sin implementarse.

### 8.1 Balance por hallazgo

| Código | Estado | Cambio / evidencia | Límite o acción pendiente |
|---|---|---|---|
| **R1** | **Corregido en repo y Neon** | Se eliminaron contraseñas públicas del README y los valores por defecto; las cuentas demo solo se crean en desarrollo con `app.seed.enabled=true` **y** `DEMO_PASSWORD` (≥12 caracteres). En Neon se rotó la contraseña del ADMIN y se desactivaron las cuentas demo. | Confirmar en el dashboard de Render que el servicio existente tiene `APP_SEED_ENABLED=false`; no existe aún pantalla de cambio de contraseña. |
| **R2** | **Corregido en repo y Neon** | Se eliminó `normalizarStock` del arranque; el stock ya no se multiplica al reiniciar. En Neon se corrigió el stock inflado (nitrato 45, urea 8, DAP 25, azufre 85). Pruebas de seeders en la suite unitaria. | Verificar el stock real antes de abrir ventas. |
| **R3** | **Corregido por diseño** | Imágenes y PDF se guardan en PostgreSQL (`imagenes_archivo`), con respaldo de solo lectura para archivos heredados en classpath/disco. No se depende del disco efímero de Render. | No se usa Cloudinary/S3; la persistencia depende de Neon (ya usada por la app). |
| **R4** | **Corregido** | Se rechaza SVG en subidas nuevas; validación por magic bytes; tamaño máximo 5 MB; PDF solo en carpeta `documentos`, servido como adjunto; SVG heredado se sirve con CSP restrictiva. Pruebas en `ImagenStorageServiceTest` e `ImagenControllerTest`. | — |
| **R5** | **Riesgo aceptado / documentado** | El blueprint de Render gratuito desactiva listeners y health de RabbitMQ y publica el outbox cada 24 h. La app arranca sin broker. | No es apto para cobrar pagos reales con SLA; requiere plan con worker/broker. |
| **N1** | **Corregido** | `PedidoServiceImpl.cancelarPorSistema` sin control de propietario, ejecutado por pedido en transacción propia (`REQUIRES_NEW`); el job consulta IDs y no cancela pedidos con pago `EN_VERIFICACION`. | — |
| **N2 / N3** | **Corregido** | Solo se expiran pagos `PENDIENTE` de `TRANSFERENCIA_QR`; un pago `EN_VERIFICACION` espera revisión humana; el pago de caja vence con el pedido, no a los 15 min; el QR solo se genera para pagos QR. | — |
| **N4** | **Corregido** | El webhook bloquea pedido y pago y aplica `PagoValidator.validarAprobacion`; si el pedido no está `PENDIENTE` responde 409 `ORDEN_INVALIDA` y registra el pago `RECHAZADO` con nota de reembolso manual, sin pasar el pedido a `PAGADO`. | — |
| **N5** | **Corregido** | Aprobar solo permite pago `EN_VERIFICACION` o caja `PENDIENTE` de pedido no vencido; otros estados → `ESTADO_PAGO_INVALIDO`. Solo PEN. | — |
| **N6** | **Corregido** | El cliente no puede cancelar un pedido con pago `EN_VERIFICACION`; si ADMIN/sistema cancela, el pago activo se actualiza en la misma transacción (`COMPLETADO→REEMBOLSADO`, `EN_VERIFICACION→RECHAZADO`, `PENDIENTE→EXPIRADO`). | La devolución del dinero es manual/contable. |
| **N7 / S4** | **Corregido** | `requirePropietarioPago` valida el estado del pago. `CAJERO` solo lista caja (`GET /api/admin/pagos/caja/pendientes`) y confirma cobros en tienda; aprobar/rechazar transferencias queda para `ADMIN`. Frontend: `/admin/pagos` y `/admin/caja`. | — |
| **N8 / F5** | **Corregido por rótulo** | Catálogo, detalle y carrito muestran `+ IGV`; el resumen muestra `Subtotal (sin IGV)`, `IGV (18 %)`, envío y total. El servidor sigue calculando `total = subtotal + igv + costoEnvio`. | No se cambió el significado del precio ni se emitió comprobante electrónico. |
| **N9** | **Corregido** | Máximo configurable de pedidos `PENDIENTE` por cliente (`PEDIDO_MAX_PENDIENTES`, 3); expiración QR configurable (`PEDIDO_EXPIRACION_QR_HORAS`, 2); costo de envío configurable (`PEDIDO_COSTO_ENVIO`). | — |
| **N10** | **Corregido** | Checkout/backend con `modoEntrega` (`RECOJO`/`ENVIO`), dirección obligatoria ≤255 en envíos, `tipoComprobante` (`BOLETA` con DNI de 8 dígitos / `FACTURA` con RUC de 11 + razón social ≤200), envío sumado por el servidor. | No hay integración tributaria/SUNAT ni emisión de PDF; solo se capturan y validan los datos. |
| **N11** | **Corregido** | Se fusionan líneas repetidas por `(productoId, presentacionId)` sumando cantidad y se ordenan por `productoId` antes de bloquear stock. | — |
| **S1** | **Corregido en código; verificar Render** | Sin secretos por defecto en `application.yaml`; valores de desarrollo solo en `application-dev.yaml`; `ConfiguracionObligatoria` exige JWT/QR/webhook ≥32 caracteres en todos los perfiles y `prod` rechaza secretos de desarrollo conocidos. Credenciales de BD/Rabbit sin valores por defecto en el perfil base. | El servicio ya creado en Render debe revisarse/rotarse manualmente; el blueprint no actualiza solo un servicio existente. |
| **S2** | **Corregido** | `WebhookController` solo se registra con `PAYMENT_VERIFICATION_PROVIDER=BANK_WEBHOOK`; en modo manual el endpoint no existe. | — |
| **S3** | **Corregido** | `AGRONOMO` solo modifica datos técnicos/regulatorios/documentos; `POST /api/productos` exige ADMIN y cambios de `precio`, `stock`, `unidadesPorPresentacion` o presentaciones por no-ADMIN devuelven 403 `SIN_PERMISOS`. El frontend conserva/omite esos campos. | — |
| **S5** | **Corregido** | `/api/calificaciones/mias` exige autenticación antes de la regla pública `GET /api/calificaciones/**`. | — |
| **C1** | **Corregido en repo; Neon pendiente de despliegue** | `V1__esquema_inicial.sql` idempotente con todas las tablas/columnas, índices únicos parciales (un pago activo por pedido), unicidad case-insensitive de `codigo_operacion`, triggers de inmutabilidad y tabla `imagenes_archivo`. `ddl-auto: validate`; Flyway con baseline 0. Validada en PostgreSQL local. | Se aplica en Neon en el siguiente despliegue; tomar respaldo previo. Ver §8.2. |
| **C2** | **Corregido** | `render.yaml` y `agricultura/Dockerfile` versionados, sin secretos; variables `sync: false`/`generateValue` documentadas. | Confirmar valores reales en el dashboard de Render. |
| **C3** | **Corregido en repo** | `render.yaml` fija `TZ=America/Lima` para la API. | Confirmar que el servicio existente tiene `TZ`; el blueprint no reconfigura uno ya creado. |
| **C4** | **Corregido documentalmente; legales pendientes** | Se actualizaron README raíz, `frontend/README.md`, `agricultura/README.md`, `Documentacion/README.md` y esta sección. Se eliminaron CCI/cuenta inventados de `render.yaml` (`sync: false`). | Libro de reclamaciones, política de privacidad y aviso con RUC/cuentas oficiales **siguen pendientes**: requieren datos y textos reales del titular. No se inventan. |
| **C5** | **Parcial: unitarias ejecutadas; integración no** | 69 pruebas unitarias en 13 clases pasaron (0 fallos). Las pruebas Testcontainers compilan, pero **no se ejecutaron** en este entorno porque el daemon de Docker no estaba disponible. `npm run build` finalizó correctamente. | Correr `./mvnw.cmd clean verify` con Docker activo antes de producción. No se afirma el “56/56” histórico. |
| **F1** | **Corregido** | `/admin/pagos` (ADMIN) y `/admin/caja` (ADMIN/CAJERO) consumen los endpoints existentes; rutas, enlaces de menú y guards por rol. | — |
| **F2** | **Corregido** | La API expone `disponibles` por presentación y catálogo/detalle/carrito lo usan para mostrar, filtrar y limitar cantidades. | — |
| **F3** | **Corregido** | Carrito por usuario (`agrocorp_carrito_<userId>` / anon), limpieza al cerrar sesión y recarga/reconciliación de precios y stock al iniciar sesión/checkout. | — |
| **F4** | **Corregido** | `/admin` con roles `ADMIN`, `AGRONOMO` y `CAJERO`; el inicio redirige a cada rol (`/admin`, `/admin/insumos`, `/admin/caja`) y cada ruta exige su rol; backend revalida. | — |
| **Bloque 4** | **Implementado** | Campos técnicos/regulatorios del insumo, filtro `tipoAplicacion`, carga de PDF solo en `documentos`, enlaces de ficha/hoja de seguridad en detalle, formulario admin y documentación. | — |
| **Ideas de producto / legales** | **Parcial** | Se implementaron ficha técnica/PDF, guías por etapa, panel de agrónomo y carrito por usuario. | Páginas legales/RUC, pantallas admin de cuentas bloqueadas/DLQ, integración bancaria/correo real y automatización de reembolsos siguen pendientes. |

### 8.2 Evidencia ejecutada en esta iteración

- **Pruebas unitarias:** 69 pruebas en 13 clases (`PagoValidatorTest`,
  `LoginAttemptServiceTest`, `ImagenStorageServiceTest`,
  `ProductoServiceImplTest`, `ProductoPresentacionTest`,
  `PedidoServiceImplTest`, `CatalogoCampanaTest`, `ChatbotServiceImplTest`,
  `DataSeederTest`, `AdminServiceImplTest`, `PresentacionesSeederTest`,
  `ImagenControllerTest`, `ParametroManejoServiceImplTest`), **0 fallos/errores**,
  ejecutadas en una copia temporal del backend.
- **Empaquetado:** `mvn -o -DskipTests test-compile` y
  `mvn -q -o -DskipTests package` correctos en la copia temporal.
- **Migración Flyway:** `V1__esquema_inicial.sql` validada en PostgreSQL local
  (20 tablas, índices y triggers verificados); el backend arrancó contra la base
  migrada con Flyway + Hibernate `validate`. Se comprobaron
  `GET /api/pagos/metodos`, una imagen JPEG del catálogo, un SVG heredado con
  CSP y el 404 de un PDF inexistente. La prueba se hizo sobre una base local de
  scratch, no sobre Neon.
- **Producción/Neon:** en esta iteración no se desplegó ni se ejecutó la
  migración `V1` en Neon; queda para el siguiente despliegue con respaldo
  previo.
- **Integración Testcontainers:** `PagoFlujoIntegrationTest`,
  `PagoCriticoIntegrationTest`, `AuthBloqueoIntegrationTest`,
  `MensajeriaIntegrationTest` y `AgriculturaApplicationTests` **compilan pero no
  se ejecutaron** (daemon de Docker no disponible). No hay evidencia de
  ejecución de estas pruebas en esta fecha.
- **Frontend:** `npm run build` (Angular 22) correcto; bundle inicial aproximado
  de 419 kB sin comprimir.

### 8.3 Pendientes explícitos al 2026-12-21

1. Configurar/verificar en el dashboard de Render: `SPRING_PROFILES_ACTIVE=prod`,
   `DB_*` (host directo de Neon), secretos rotados (`JWT_SECRET`,
   `PAYMENT_QR_SECRET`, `PAYMENT_WEBHOOK_SECRET` ≥32 chars), `TZ=America/Lima`,
   `APP_SEED_ENABLED=false` y, solo si existen datos reales del comercio,
   `PAYMENT_MERCHANT_*` (si faltan, QR queda deshabilitado y solo funciona caja).
2. Desplegar el backend para aplicar `V1` en Neon y ejecutar las pruebas de
   integración con Docker activo.
3. Implementar UI admin de cuentas bloqueadas y DLQ (servicios ya existen).
4. Publicar páginas legales/RUC con datos reales: libro de reclamaciones,
   política de privacidad, aviso de cuentas oficiales junto al QR y términos.
5. Integración bancaria real, envío real de correo y automatización contable de
   reembolsos.

---

## 9. Actualización 2026-12-22 — Correcciones de la auditoría (H01–H32)

Esta sección **reemplaza** los estados de §8.3 en lo que corresponde; §8 se
conserva como evidencia histórica.

### 9.1 Balance de hallazgos corregidos

| Hallazgo | Estado | Cambio principal |
|---|---|---|
| **H01** precio heredado | **Corregido** | `presentacionId` obligatorio (`@NotNull`); se eliminó el fallback a `producto.precio`; presentación ajena/inexistente → `400 PRESENTACION_INVALIDA`; la fusión N11 agrupa solo por `(productoId, presentacionId)`. |
| **H08** doble bolsa JPA | **Corregido** | Se eliminó `findByIdConPagos` (dos `JOIN FETCH` de `List`); detalle y estado de pago usan `findByIdConDetalles` y cargan `pagos` dentro de la transacción. |
| **H14** IP y rollback | **Corregido** | Nuevo `ClientIpResolver` (último salto de `X-Forwarded-For`, nunca el primero); `IpRateLimitService.registrar` corre en `REQUIRES_NEW`, así el 401 no borra `intento_login`. |
| **H16** cuota de registro | **Corregido** | Tabla/entidad `intento_registro`; la cuota de registro ya no cuenta logins ni al revés. Cada intento (éxito o rechazo) se guarda en `REQUIRES_NEW`. |
| **H15** enumeración | **Corregido** | Registro: siempre `201` + `RegistroResponseDto` neutro, sin token ni auto-login. Login: usuario inexistente devuelve `CredencialesInvalidasException` con `intentosRestantes` calculado por `emailHash`. |
| **H13** ack/nack Rabbit | **Corregido** | Los `@RabbitListener` reciben `Channel`; `basicAck` tras procesar y `basicNack(tag,false,false)` ante error (DLQ, sin requeue infinito). |
| **H19** stock bajo lock | **Corregido** | `registrar` carga el producto con `findByIdForUpdate` antes de precio/stock; ya no usa `findById`. |
| **H10** rutas legacy | **Corregido** | Eliminados `POST /api/pedidos/{id}/pago`, `PATCH /api/pedidos/{id}/pago/confirmar`, `registrarPago`/`confirmarPago`, `crearIntencionLegacy`/`confirmarLegacy`, `PagoRequestDto` y los wrappers del frontend. |
| **H09** código duplicado | **Corregido** | `GlobalExceptionHandler` traduce la violación de `uk_pago_codigo_operacion_ci` a `409 CODIGO_DUPLICADO`. |
| **H18** CHECK de BD | **Corregido** | `V2__checks_integridad.sql` con `CHECK ... NOT VALID` idempotentes sobre las columnas reales de `V1`. |
| **H12** UI bloqueados/DLQ | **Corregido** | Rutas `/admin/bloqueados` y `/admin/dlq` (solo ADMIN), enlaces en el sidebar, reutilizando el estilo del panel. |
| **H25** pruebas/CI/Docker | **Corregido** | Surefire excluye integración; failsafe la ejecuta en `verify`; `.github/workflows/ci.yml` (JDK 25 + Node 22); el Dockerfile corre pruebas unitarias. |
| **H26** peso de portada | **Corregido** | Portada reducida a 1600×620 (~337 KB) y PNG no usados eliminados. |
| **H27** detalles UI | **Corregido** | Página 404 real; “Cancelar” solo en `PENDIENTE`/`PAGADO`/`EN_PROCESO`; contacto flotante oculto en `/carrito`. |
| **H28** fotos de marcas | **Corregido (parcial)** | Ilustración propia `insumo-generico.svg`, `DataSeeder` actualizado, `V2` reemplaza solo URLs sembradas conocidas y se borraron los JPG de terceros. Fotos reales propias: pendientes. |
| **H30** pool/TZ | **Corregido** | Hikari de `prod` `5/1` por `DB_POOL_MAX`/`DB_POOL_MIN`; `TZ=America/Lima` en Dockerfile y `-Duser.timezone`. Suspensión del plan gratuito de Render: pendiente manual. |
| **H32** npm audit | **Corregido** | Angular alineado en 22.3.4 y `@angular/build` 22.3.2: `npm audit` → 0 vulnerabilidades. |

### 9.2 Evidencia ejecutada (real)

- `JAVA_HOME` = JDK 26, proyecto con `release 25`.
- **`mvn -o -q test`** → **89 pruebas unitarias en 18 clases, 0 fallos**
  (surefire excluye `*IntegrationTest` y `AgriculturaApplicationTests`).
- **`mvn -o -q test-compile`** → compila también las clases de integración.
- **`mvn -o -q -DskipTests package`** → jar generado.
- **Frontend:** `npm run build` con Angular 22.3.4 → correcto;
  `npm audit` → **0 vulnerabilidades**.
- **Migraciones:** `V1` no se modificó; `V2` se revisó contra los nombres reales
  de `V1` (tabla `producto_presentaciones`, columna `factor_base`, etc.). No se
  ejecutó contra PostgreSQL/Neon en este entorno.
- **Testcontainers:** compilan, pero **no se ejecutaron** (Docker no disponible
  aquí). Los reportes de integración que hubiera en `target/` son de una corrida
  anterior y no se usan como evidencia de esta iteración.

### 9.3 Pendientes manuales al 2026-12-22

1. **Neon:** aplicar `V1` y `V2` con respaldo previo; revisar duplicados en
   `pagos.codigo_operacion` antes del índice único.
2. **Render:** verificar/rotar variables y secretos; confirmar
   `SPRING_PROFILES_ACTIVE=prod`, `DB_*`, `JWT_SECRET`, `PAYMENT_QR_SECRET`,
   `PAYMENT_WEBHOOK_SECRET`, `TZ=America/Lima`, `APP_SEED_ENABLED=false`.
3. **Datos legales/comerciales:** libro de reclamaciones, términos, privacidad,
   RUC visible, boleta/factura SUNAT, recuperación de contraseña real, CCI/cuenta
   y QR pagable real. Sin datos reales se mantiene QR deshabilitado.
4. **Fotos propias** de productos y **correo real**.
5. **Docker/CI:** ejecutar `mvn verify` con Docker activo (la CI lo hace en cada
   push).
6. **Plan gratuito de Render:** suspensión a los 15 min y arranque en frío; se
   resuelve con plan de pago o monitor externo, no en código.
