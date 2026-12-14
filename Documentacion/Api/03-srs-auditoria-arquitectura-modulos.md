# 03 — Auditoría, SRS y arquitectura: Fases/Floración, Asesoría, E-commerce y Chatbot IA

> Rol aplicado: Arquitecto de Software + Analista SRS + dominio agrícola Piura.
> Alcance de esta entrega: **solo diseño** en `Documentacion/`. No se modifica código.
> Lo marcado **PROYECTADO** no existe hoy; lo marcado EXISTE/PARCIAL cita evidencia del repo.

## 1. Objetivos

1. Comprobar el estado real frente a cuatro módulos: (M1) fases y floración de mango, (M2) asesoría con agrónomos, (M3) e-commerce con cotizaciones/logística, (M4) chatbot IA con mejora continua.
2. Especificar requisitos, reglas de negocio, modelo de datos/DTOs/eventos y arquitectura modular reutilizando lo que ya funciona.
3. Fundamentar el manejo de floración Kent en Piura en una fuente técnica oficial (INIA) y en el catálogo ya sembrado, sin inventar umbrales numéricos.

## 2. Alcance

### Incluye
- A) Auditoría módulo por módulo con brecha explícita.
- B) SRS (funcionales, no funcionales, reglas `BR-*`, datos/DTOs/eventos).
- C) Arquitectura de módulos sobre el monolito Spring Boot/Angular existente.

### Excluye
- Código, migraciones, endpoints implementados.
- Umbrales climáticos/dosis cerrados: quedan como **parámetros versionados validados por un agrónomo** (ver §6, M1).
- P6 original (MVP publicable) va en `../04-plan-implementacion-mvp-publicable.md`.

### Fuente agronómica consultada
- INIA — *Manejo Integrado del Cultivo de Mango Kent* (2019-03), Arce Calle et al., 93 pp., guía para productor Kent en **Piura**: unidades de riego, fertilización, labores culturales y manejo fitosanitario; keywords incluyen floración. Repositorio INIA: `https://repositorio.inia.gob.pe/items/f420a985-8d1d-4199-991d-9cbf7b9cd9a1` · handle `https://hdl.handle.net/20.500.12955/966`.
  - Limitación declarada: el PDF institucional es **escaneado** (sin capa de texto extraíble); por eso este SRS **no fija temperaturas/umbrales numéricos** y exige cargarlos desde el manual con validación de agrónomo (BR-FLO02).

---

## A) Auditoría del estado actual y brechas

### M1 — Fases y floración del mango

| Estado | Evidencia | Brecha |
|---|---|---|
| **EXISTE (referencia)** | Etapas por variedad con `faseFisiologica` ∈ `ESTRES_NECESARIO/ENERGIA_BALANCE`, `diasDuracion`, `recomendacionesRiego` (`model/EtapaFenologica.java:21-43`); catálogos cerrados en `service/DominioAgronomico.java:20,27-58`. Kent sembrado: brotación→floración (estrés hídrico controlado)→cuajado→desarrollo→maduración/cosecha (`config/DataSeeder.java:147-161`). UI: línea de tiempo de referencia + enlace a insumos por `etapaId` (`features/asesoramiento/asesoramiento.page.ts:93-189`). | — |
| **PARCIAL** | La fase es de *catálogo*, no de una parcela/campaña real; la UI la calcula como suma de días de referencia (`asesoramiento.page.ts:294-296`). Las recomendaciones de riego son texto libre. | Sin parcela/campaña no hay "estoy en floración" verificable (ver `Api/01…`, `Api/02…`). |
| **NO EXISTE** | Sin entidades de fenología observada, clima, tareas ni alertas (grep en `model/`); sin etapa explícita `POSTCOSECHA_PODA` en el seed Kent. | Faltan: registro observado, ventana de inducción, checklist de transición, alertas por riego en inducción y por floración sin monitoreo. |

### M2 — Asesoría en línea con agrónomos

| Estado | Evidencia | Brecha |
|---|---|---|
| **EXISTE (base)** | Rol `AGRONOMO` (`config/DataInitializer.java:24-25`); página de asesoramiento informativo con CTA al chat IA (`asesoramiento.page.ts:28-39`); WhatsApp/teléfono de contacto en header/footer (`layout/site-header.component.ts:60-80`). | — |
| **NO EXISTE** | No hay entidad de consulta/ticket, asignación ni mensajes (grep `asign/consulta/ticket` en backend solo devuelve el historial de chat). `HistorialChat` es del chatbot, no de un humano. | Faltan: consulta con estados, asignación a agrónomo, hilo de mensajes, adjuntos/fotos, recomendación y seguimiento por parcela/campaña. |

### M3 — E-commerce, cotizaciones y logística por ubicación

| Estado | Evidencia | Brecha |
|---|---|---|
| **EXISTE** | Catálogo con precio, stock decimal y factor de presentación (`model/ProductoQuimico.java:73-86`); pedido calcula en servidor subtotal→IGV→total y descuenta stock con lock (`service/impl/PedidoServiceImpl.java:43-45,104-135`); pago QR con reglas BR-P (`AUTO-AUDITORIA.md:13-42`). | — |
| **PARCIAL** | Zonas de Piura solo como contenido referencial hardcodeado en frontend (`core/config/catalogo.config.ts:176-233`), con nota "información referencial"; cultivos no-mango como fichas "en preparación" (`catalogo.config.ts:130-163`). | No son zonas logísticas: sin ubigeo, tarifa ni cobertura. |
| **NO EXISTE** | Sin cotización (grep `cotiz*` en backend solo halla la palabra "cotizada" en el seed); `Pedido` no tiene destino, distrito, envío ni descuento (campos en `model/Pedido.java:36-71`); sin promociones ni teléfono de envío. | Faltan: cotización formal→conversión a pedido, tarifa por zona, envío gratis por umbral, promociones, validación de cobertura/stock en la cotización. |

### M4 — Chatbot IA / mejora continua

| Estado | Evidencia | Brecha |
|---|---|---|
| **EXISTE** | Chatbot híbrido: (1) base local por palabras clave sobre plagas con score ≥4 y dosis **de BD**, 0 tokens (`service/impl/ChatbotServiceImpl.java:44-50,94-160`); (2) IA externa opcional deshabilitada por defecto (`config/ChatbotProperties.java:21-32`); (3) fallback guiado (`ChatbotServiceImpl.java:256-285`). Persiste todo intercambio (`model/HistorialChat.java:22-38`). Endpoints `POST /api/chat`, `GET /api/chat/historial` (`controller/ChatbotController.java:22-38`). | — |
| **PARCIAL / RIESGO** | La respuesta externa es texto libre de un LLM sin recuperación de contexto (parcela/campaña/pedido) ni validador: el prompt solo pide no inventar dosis (`ChatbotServiceImpl.java:210-220`). La respuesta por BD depende de matching por palabras de síntomas (`:166-190`). La DTO trae `fuente` (enum), tema, productos y tokens, **sin citas, confianza ni versión** (`dto/ChatResponseDto.java:20-32`), aunque la UI promete que "cita la fuente" (`asesoramiento.page.ts:263-266`). `HistorialChat` no guarda fuente/tema/puntaje (`model/HistorialChat.java:26-38`). | Precio, stock, estado de pedido, dosis por etapa/floración y cotizaciones **no** los puede responder hoy con datos en vivo; la IA externa puede inventarlos. |
| **NO EXISTE** | Sin feedback, validación por agrónomos, base de conocimiento versionada ni métricas (grep sin resultados de validación/métricas). | Falta el ciclo completo de mejora: feedback→validación→KB curada→evaluación→publicación. |

**Lectura global:** la base comercial y el catálogo de referencia están por encima del "10%"; lo que está en ~10% es el **dominio operativo** (M1 observado, M2 humano, M3 cotización/logística, M4 mejora continua). El diseño de abajo es aditivo.

---

## B) SRS — Requisitos, reglas, datos/DTOs/eventos

### B.1 Actores y permisos (reutiliza roles; ver `Api/01…` BR-CAM02)

`VISITANTE` (catálogo) · `CLIENTE/PRODUCTOR★` (su parcela, consultas, cotizaciones, pedidos) · `AGRONOMO` (asesorías asignadas, validación de respuestas/KB, parámetros de floración) · `CAJERO` (solo pagos/tienda, sin campo ni asesoría) · `ADMIN` (todo + auditoría). ★Decisión abierta heredada: rol `PRODUCTOR` nuevo o perfil sobre `CLIENTE`.

### B.2 Requisitos funcionales (resumen por módulo)

**M1 Fases/Floración (PROYECTADO sobre referencia existente)**
- RF-M1.1 Registrar fenología observada por campaña (etapa del catálogo, %, foto, nota) — extiende `Api/02…`.
- RF-M1.2 Registrar clima operativo (temp. mín./máx., humedad, fuente: manual/SENAMHI/estación) por campaña/día.
- RF-M1.3 Bandeja de alertas de manejo de floración (ver BR-FLO03) con confirmación/descartar con motivo.
- RF-M1.4 Checklist de transición inducción→floración→cuajado (reanudar riego, verificar cuajado, monitoreo).
- RF-M1.5 Parámetros de manejo versionados y aprobados por agrónomo (umbrales), nunca hardcodeados en código ni inventados por el chatbot.

**M2 Asesoría humana (PROYECTADO)**
- RF-M2.1 Crear consulta desde parcela/campaña/etapa o desde una respuesta de chat ("escalar a agrónomo").
- RF-M2.2 Bandeja del agrónomo: asignarme / asignar, filtrar por zona/cultivo/etapa, SLA visible.
- RF-M2.3 Hilo de mensajes con adjuntos; registrar recomendación técnica y tarea de seguimiento con fecha.
- RF-M2.4 Historial técnico por parcela/cultivo visible para productor y agrónomo asignado; cierre y valoración.

**M3 Cotización + logística (PROYECTADO sobre Pedido/Pago existentes)**
- RF-M3.1 Solicitar cotización formal (ítems, destino por ubigeo, vigencia) sin pago y **sin reservar stock** en MVP.
- RF-M3.2 Calcular en servidor: subtotal, descuento promocional, envío por zona/peso, IGV y total (snapshots).
- RF-M3.3 Envío gratis si el subtotal neto alcanza el umbral configurable de la zona (ejemplo del negocio: S/ 1,000) y la zona lo permite.
- RF-M3.4 Convertir cotización vigente a pedido reutilizando el cálculo y descuento de stock actuales; conversión idempotente (una cotización → un pedido).
- RF-M3.5 Cobertura: zona sin tarifa ⇒ cotización no entregable con mensaje claro y alternativa de recojo en tienda.

**M4 Chatbot con mejora continua (EVOLUCIÓN del híbrido actual)**
- RF-M4.1 Responder con recuperación: KB curada versionada + datos en vivo por herramientas (producto/precio/stock, estado de pedido, etapa de la campaña del usuario).
- RF-M4.2 Toda respuesta guarda fuente-cita, tema, confianza, versión de KB/prompt/modelo y vía (BD/IA/fallback).
- RF-M4.3 Feedback del productor (útil/no útil + motivo) y cola de validación del agrónomo (acertada/parcial/incorrecta/peligrosa) con corrección propuesta.
- RF-M4.4 Panel de métricas: tasa de fallback, costo en tokens, % validado, incidentes de dosis/precio inventado (objetivo cero), tiempos de validación.
- RF-M4.5 Escalamiento a M2: si la respuesta es incorrecta/peligrosa o el tema es floración/dosis sin KB aprobada, ofrecer derivar a consulta humana.

### B.3 Reglas de negocio

**M1 — Floración (fundamento: INIA 2019 + seed `DataSeeder.java:147-161`)**
| Código | Regla |
|---|---|
| BR-FLO01 | La etapa operativa usa `etapaCodigo` estable (`POSTCOSECHA_PODA`, `BROTACION`, `INDUCCION_FLORAL`, `FLORACION`, `CUAJADO`, `DESARROLLO_FRUTO`, `MADURACION_COSECHA`) mapeado a la fase legada `ESTRES_NECESARIO/ENERGIA_BALANCE`. La referencia no se renombra. |
| BR-FLO02 | **Ningún umbral numérico (temp/humedad/días) va fijo en código ni en prompts.** Todo umbral vive en `ParametroManejo` versionado con `fuente` (manual INIA, ficha de etiqueta, criterio de agrónomo), `aprobadoPor` y fecha. Sin parámetro aprobado, la alerta no afirma un valor: pide registro/validación en campo. |
| BR-FLO03 | Alertas MVP: (a) riego registrado durante `INDUCCION_FLORAL` ⇒ advertencia con motivo; (b) floración observada sin monitoreo en la ventana paramétrica ⇒ tarea de monitoreo; (c) etapa observada vencida vs. estimada ⇒ aviso de desfase; (d) próximo cambio de etapa en ≤ param días ⇒ preparación; (e) clima registrado fuera de rango paramétrico ⇒ aviso para revisión agronómica. |
| BR-FLO04 | Transición a cuajado sugiere checklist (reanudar riego según registro, verificar retención de fruto) alineada al seed Kent (`DataSeeder.java:153-155`); **no** recomienda dosis: solo enlaza insumos del catálogo "para esta etapa" o deriva a asesoría. |
| BR-FLO05 | Toda recomendación mostrada al productor lleva leyenda "referencia; valida en campo con tu agrónomo" cuando proviene de parámetro/catálogo. El sistema nunca aplica riego ni insumos por sí solo. |

**M2 — Asesoría**
| Código | Regla |
|---|---|
| BR-ASE01 | Estados: `ABIERTA→ASIGNADA→EN_REVISION→RESUELTA→EN_SEGUIMIENTO→CERRADA` (+`RECHAZADA` con motivo). Sin saltos: resuelve solo el agrónomo asignado. |
| BR-ASE02 | Una consulta nace con contexto (parcela/campaña/etapa si existen) y queda en el historial técnico; sin contexto se marca "sin parcela registrada". |
| BR-ASE03 | La recomendación del agrónomo es un registro propio (no un mensaje más): texto, vigencia y fecha de seguimiento; aceptarla puede proponer una tarea de campo, nunca ejecutarla automáticamente. |
| BR-ASE04 | SLA visible por prioridad; vencida ⇒ aviso a ADMIN y al agrónomo. El chat IA no cierra ni resuelve consultas humanas. |

**M3 — Cotización / envío / promociones**
| Código | Regla |
|---|---|
| BR-ECO01 | Servidor calcula todo: `total = subtotal − descuento + envío + IGV`. El navegador nunca envía precios ni tarifas (extiende BR-P02: `PedidoServiceImpl.java:44,129-135`). |
| BR-ECO02 | Cotización no descuenta ni reserva stock; la conversión recalcula precio/stock en ese instante. Si el precio cambió sobre la tolerancia paramétrica, exige reconfirmación. Conversión idempotente: `convertedPedidoId` único. |
| BR-ECO03 | Envío gratis: `subtotalNeto(tras descuento) ≥ umbral( zona )` y zona con `permiteEnvioGratis`. El umbral es dato por zona (ejemplo de negocio S/ 1,000), nunca constante en código. |
| BR-ECO04 | Peso de cotización: Σ cantidad × factor de presentación cuando la unidad es de masa (`unidadesPorPresentacion`, `ProductoQuimico.java:81-86`); si el producto no permite derivarlo, la tarifa se calcula por bulto/SIN_PESO con advertencia. |
| BR-ECO05 | Una promoción por cotización/pedido (código o automática), con vigencia, zona y condiciones; no acumulable salvo flag explícito. Se guarda snapshot (tipo, valor, código) en la cotización/pedido. |
| BR-ECO06 | Zona sin tarifa vigente o destino fuera de cobertura ⇒ HTTP 422 `ZONA_SIN_COBERTURA` con alternativa de recojo; nunca se asume tarifa por defecto inferior. |
| BR-ECO07 | La cotización guarda snapshots de nombre/precio/unidad y de tarifa/umbral/descuento: cambiar el catálogo después no reescribe cotizaciones emitidas (mismo patrón que `DetallePedido` snapshots). |
| BR-ECO08 | Tratamiento tributario del envío/descuento: el sistema guarda los componentes por separado (`subtotal`, `descuento`, `envio`, `igv`, `total`); la base de IGV es parámetro contable validado por el negocio, no una suposición del código. |

**M4 — Chatbot / mejora continua**
| Código | Regla |
|---|---|
| BR-IA01 | **Precios, stock y estado de pedidos solo salen de herramientas/datos en vivo del backend.** El LLM jamás los afirma de memoria; sin dato en vivo, deriva a catálogo/pedido o a un humano (M2). |
| BR-IA02 | **Dosis solo desde BD/KB aprobada** (dosis de etiqueta del producto o ítem de KB publicado) con cita visible. Si la IA externa menciona una dosis no sustentada, el guardrail la bloquea y responde con fallback/KB o deriva a asesoría. |
| BR-IA03 | Temas de floración/inducción sin parámetro aprobado (BR-FLO02) ⇒ respuesta de checklist y derivación, nunca umbrales inventados. |
| BR-IA04 | "Entrenamiento" = mejora supervisada, no reentrenar modelos: feedback→validación agronómica→candidato a KB/prompt→evaluación con set de regresión→publicación versionada. Nada aprendido entra a producción sin aprobación humana. |
| BR-IA05 | Toda interacción persiste (extiende `HistorialChat`): `fuente`, `tema`, `confianza`, `kbItemId`, `kbVersion`, `promptVersion`, `modelo`, tokens y cita. Sin estos campos no hay respuesta "con fuente" en UI. |
| BR-IA06 | Incidente de dosis/precio inventado = severidad alta: se registra, se muestra en métricas y bloquea la promoción de esa versión de KB/prompt hasta revisión. |
| BR-IA07 | Datos personales/sensibles fuera de logs y respuestas; el historial visible es solo del dueño (patrón actual `ChatbotServiceImpl.java:79-88`). |

### B.4 Modelo de datos / DTOs / eventos (proyectados)

```
M1  ParametroManejo   id, variedadId?, zona?, clave (TEMP_NOCT_MIN_DIAS…),
                      valorNumerico?, unidad?, fuente, fuenteRef, aprobadoPor,
                      vigenciaDesde/Hasta, version
    RegistroClima     id, campanaId, fecha, tempMinC?, tempMaxC?, humedadPct?,
                      lluviaMm?, fuente (MANUAL|SENAMHI|ESTACION), registradoPor
    FenologiaObservada / AlertaManejo  → ver Api/02 (se agrega: tipoAlerta
                      FENOLOGIA_VENCIDA|RIEGO_EN_INDUCCION|SIN_MONITOREO|
                      PROXIMA_ETAPA|CLIMA_FUERA_RANGO, estado, motivoConfirmacion)
M2  ConsultaAsesoria  id, solicitanteId, parcelaId?, campanaId?, etapaId?,
                      categoria, descripcion, prioridad, estado, asignadoA?,
                      slaVenceEn, origenChatId?, creadaEn/cerradaEn
    MensajeConsulta   id, consultaId, autorId, texto, adjuntoUrl?, creadoEn
    RecomendacionTecnica id, consultaId, agronomoId, texto, vigenteHasta?,
                      fechaSeguimiento?, aceptadaPorProductorEn?
M3  Cotizacion        id, codigo, clienteId, destinoUbigeo, direccionTexto,
                      estado, subtotal, descuento, envio, igv, total,
                      promoCodigo?, zonaSnapshot…, vigenciaHasta, convertedPedidoId?
    CotizacionDetalle id, cotizacionId, productoId, nombreSnapshot,
                      precioSnapshot, cantidad, unidadSnapshot, subtotalLinea
    ZonaEnvio         id, ubigeo, departamento, provincia, distrito, nombreZona,
                      tarifaBase, tarifaKgAdicional?, umbralEnvioGratis?,
                      permiteEnvioGratis, plazoDias?, permiteRecojo, activo
    Promocion         id, codigo, tipo (PORCENTAJE|MONTO|ENVIO_GRATIS),
                      valor, vigenciaDesde/Hasta, zonaId?, acumulable, activa
    Pedido (evolución) + envio, descuento, destinoUbigeo, cotizacionId?
M4  BaseConocimiento  id, tema, titulo, contenido, tipoFuente, fuenteRef,
                      estado (BORRADOR|PUBLICADO|RETIRADO), version,
                      aprobadoPor, vigencia
    HistorialChat (+ext) fuente, temaDetectado, confianza, kbItemId?,
                      kbVersion?, promptVersion?, modelo?, derivadoConsultaId?
    ChatFeedback      id, historialId, clienteId, util (bool), motivo?, comentario?
    RevisionRespuesta id, historialId, agronomoId, veredicto
                      (ACERTADA|PARCIAL|INCORRECTA|PELIGROSA), correccion?,
                      creaKbItemId?
```

DTOs clave: `CotizarRequestDto{items[], destinoUbigeo, direccion, promoCodigo?}` → `CotizacionDto{snapshots…, envio{tarifa, gratis, umbral, zona}, …}`; `ConsultaAsesoriaRequestDto{…}`; `ChatFeedbackRequestDto{historialId, util, motivo}`; respuesta de chat extendida con `citas[{titulo,fuenteRef}]`, `confianza`, `derivarAsesoria: bool`.

Eventos (proyectados sobre outbox/RabbitMQ existente): `campo.fenologia.registrada`, `campo.alerta.generada`, `asesoria.asignada`, `asesoria.resuelta`, `comercio.cotizacion.convertida`, `comercio.envio.calculado`, `chat.respuesta.validada`, `chat.incidente_guardrail`.

### B.5 Requisitos no funcionales
- **Seguridad/privacidad:** permisos por rol y propiedad (BR-CAM02); fotos de campo/asesoría solo visibles para dueño y agrónomo asignado; sin datos sensibles en eventos (criterio tipo BR-M10 ya adoptado en el proyecto).
- **Consistencia monetaria:** todo monto en `BigDecimal`, escala 2, calculado en servidor; conversiones idempotentes.
- **Auditoría:** cambios de estado de consulta/cotización/alerta y validaciones de chat quedan trazados con usuario, fecha y motivo cuando aplica.
- **Observabilidad:** `X-Correlation-Id` y métricas de negocio (SLA vencidos, conversión de cotizaciones, fallback de chat) reutilizando el patrón existente.
- **Rendimiento/SEO público:** catálogo y cotización pública (sin login) deben ser rápidos y cacheables; las zonas/tarifas públicas se publican sin datos personales.

---

## C) Arquitectura de módulos (sobre el monolito existente)

```
┌──────────────────────────────────────────────────────────────┐
│ Frontend Angular (público + campo + admin)                    │
│  inicio · catálogo · cotizar/checkout · asesoramiento        │
│  mis consultas · chat IA · admin (asesoría/KB/métricas)      │
├──────────────────────────────────────────────────────────────┤
│ Backend Spring Boot — módulos (paquetes, mismo monolito)      │
│  campo/      fases, floración, clima, alertas (M1)            │
│  asesoria/   consultas, asignación, recomendaciones (M2)      │
│  comercio/   cotización, zonas/envío, promociones (M3)        │
│              └─ reutiliza Pedido/Stock/Pago (BR-P intactas)   │
│  chatbot/    KB versionada, guardrails, feedback/validación, │
│              métricas (M4) — evoluciona ChatbotServiceImpl    │
│  mensajeria  outbox RabbitMQ existente (eventos §B.4)         │
└──────────────────────────────────────────────────────────────┘
Dependencias: M1→campaña/parcela (Api/01) · M2→M1 (contexto) ·
M3→catálogo/stock · M4→KB+ M3-datos-vivos + M2 (escalamiento)
```

| Módulo | Responsabilidad | Reutiliza | No hace |
|---|---|---|---|
| M1 Fases y Floración | Etapa observada vs. referencia, clima, parámetros y alertas de inducción/floración | `EtapaFenologica` (catálogo), `DominioAgronomico`, seed Kent | No fija umbrales sin parámetro aprobado; no aplica labores |
| M2 Asesoría | Tickets, asignación, hilo, recomendación, seguimiento, historial técnico | Rol `AGRONOMO`, historial por campaña (`Api/02`), WhatsApp actual como canal manual transitorio | No sustituye visita de campo; no prescribe dosis fuera de su recomendación registrada |
| M3 Comercio | Cotización, zonas/tarifas, promociones, conversión a pedido | `PedidoServiceImpl` (cálculo/stock), snapshots de `DetallePedido`, pago QR | No cobra ni reserva en la cotización; no inventa tarifas por defecto |
| M4 Chatbot IA | Recuperación KB + herramientas en vivo + guardrails + mejora continua supervisada | Híbrido actual (BD primero, IA opcional, fallback), `HistorialChat` | No afirma precio/stock/pedido sin dato en vivo; no "aprende" sin validación |

Flujo cruzado clave: pregunta de floración en chat → KB/parámetro aprobado ⇒ checklist con cita · sin parámetro o dosis dudosa ⇒ deriva a M2 · agrónomo resuelve en M2 ⇒ su recomendación validada puede convertirse (con aprobación) en ítem de KB de M4.

## 6. Pantallas o componentes clave

| Pantalla | Módulo | Estado |
|---|---|---|
| Timeline de fases + alertas de floración en ficha de campaña | M1 | Proyectada (referencia actual en `asesoramiento.page.ts`) |
| Mis consultas / Bandeja del agrónomo / detalle con hilo y recomendación | M2 | Proyectada |
| Cotizar (destino+ítems+promo) y Mis cotizaciones; admin de zonas/promociones | M3 | Proyectada |
| Chat con cita visible, botones útil/no útil y "derivar a agrónomo" | M4 | Evolución de `chat.page.ts` |
| Admin: cola de validación de respuestas + dashboard de métricas/KB | M4 | Proyectada |

## 7. Criterios de aceptación (este documento)

- [ ] Cada afirmación EXISTE/PARCIAL cita archivo:línea; cada propuesta se marca PROYECTADO.
- [ ] Ningún umbral agronómico numérico se afirma sin fuente: INIA 2019 queda citado con su limitación de PDF escaneado y BR-FLO02 exige validación.
- [ ] M3 no rompe BR-P: el servidor sigue calculando IGV/total y el stock se descuenta solo al crear el pedido (conversión), no al cotizar.
- [ ] M4 no puede responder precio/stock/pedido sin dato en vivo ni dosis sin BD/KB aprobada (BR-IA01/02), verificable con un caso de dosis inventada que el guardrail bloquea.
- [ ] El plan de construcción de estos módulos está en `../04-plan-implementacion-mvp-publicable.md`.
