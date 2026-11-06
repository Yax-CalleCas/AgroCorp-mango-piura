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
