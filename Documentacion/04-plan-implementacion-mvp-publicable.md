# 04 — Plan incremental hacia un MVP publicable y monetizable

> Continúa a `Api/03-srs-auditoria-arquitectura-modulos.md` (auditoría A, SRS B, arquitectura C).
> Este documento es la parte D: orden de construcción. Solo diseño; sin cambios de código.

## 1. Objetivos

1. Llegar a un MVP publicable (Piura, mango primero) sin rehacer pagos/catálogo ya verificados.
2. Monetizar con lo que ya genera valor: venta de insumos + envío/promociones + asesoría, dejando la IA como canal seguro, no como vendedor autónomo.

## 2. Alcance

### Incluye
- Fases P0–P5 con dependencias, entregables y criterios de salida por fase.
- Puertas de publicación (legales/operativas/técnicas) previas a abrir el servicio.

### Excluye
- Fechas calendario y precios de mercado: las ventanas dependen de campaña, courier y validación agronómica/contable.
- Cultivos operativos distintos del mango hasta las fases finales (el modelo los soporta desde `Api/01…`).

## 3. Modelo / flujos (orden de dependencias)

```
P0 Parámetros+citas base ─► P1 M1 Fases/Floración ─► P2 M2 Asesoría humana
        │                                                  │ (valida M4)
        └────────► P3 M3 Cotización+Envío ────────────────► P4 M4 Chatbot seguro
                                                              │
                                                              ▼
                                                   P5 Publicación endurecida
Base intacta en todo momento: catálogo · Pedido/Stock/Pago QR · auth · outbox
```

## 4. Pantallas/componentes por fase

| Fase | Pantallas/componentes de salida |
|---|---|
| P0 | Cita/fuente visible en chat; campos `fuente/confianza/versión` en DTO (diseño) |
| P1 | Ficha de campaña: etapa observada, clima, alertas de floración, checklist |
| P2 | Mis consultas, Bandeja del agrónomo, detalle con recomendación y seguimiento |
| P3 | Cotizar/checkout con destino, Mis cotizaciones, admin Zonas/ Promociones |
| P4 | Chat con feedback y derivación; admin Validación de respuestas + Métricas/KB |
| P5 | Textos legales/soporte visibles; dashboard operativo (SLA, conversión, fallback) |

## 5. Reglas de negocio rectoras

| Código | Regla |
|---|---|
| BR-PUB01 | Ninguna fase regresiona BR-P/BR-A/BR-M verificados (`AUTO-AUDITORIA.md`): si una fase toca pedido/pago, se acepta solo con sus tests existentes en verde. |
| BR-PUB02 | La IA externa permanece deshabilitada por defecto hasta cerrar P4 (guardrails + validación). En P0–P3 manda la base local/KB. |
| BR-PUB03 | Publicar = además de código: textos legales, política de privacidad, términos de asesoría ("referencia; valida en campo"), canal de soporte y procedimiento de reembolso ya existentes operativos. |
| BR-PUB04 | Cada fase se acepta con datos del seed y usuarios demo por rol; ningún umbral/tarifa se publica sin dueño (agronomo/contable) registrado en el propio sistema. |

## 6. Backlog por fases (D)

### P0 — Cimientos de confianza (barato, desbloquea todo)
1. Códigos de etapa estables + parámetro `ParametroManejo` (vía diseño `Api/01/02`): cargar desde INIA 2019 **solo** lo verificable, con fuente y aprobador; el resto queda "pendiente de validación".
2. Chat: persistir/exponer `fuente`, citas reales, confianza y versión (cierra la promesa UI de `asesoramiento.page.ts:263-266`).
3. Zonas logísticas de Piura como **datos** (partir de `catalogo.config.ts:176-233`, pero con ubigeo/tarifa/umbral dueño contable).
**Salida:** sin umbrales inventados; chat cita fuentes reales; zonas con tarifa y umbral (ej. S/ 1,000) cargados y aprobados.

### P1 — M1 Fases y floración operativa (mango Kent)
1. Parcela + campaña + fenología observada/clima (depende de `Api/01` y `Api/02`).
2. Alertas BR-FLO03 + checklist de transición; tarea de monitoreo en floración.
**Salida:** campaña Kent en San Lorenzo/Chira pasa brotación→inducción→floración con alertas; riego en inducción pide motivo; cero dosis automáticas.

### P2 — M2 Asesoría humana (escalamiento y validación)
1. Consulta con contexto, bandeja/asignación/SLA, hilo, recomendación y seguimiento.
2. Botón "derivar a agrónomo" desde chat y desde ficha de etapa.
**Salida:** el productor escala una duda de floración y recibe recomendación registrada con fecha de seguimiento; el agrónomo ve su cola por SLA.

### P3 — M3 Cotización, envío y promociones
1. `Cotizacion` + conversión idempotente a pedido reutilizando `PedidoServiceImpl`.
2. `ZonaEnvio`/`Promocion`: cobertura, tarifa por peso, envío gratis por umbral, una promo por operación.
3. Checkout con destino (ubigeo) y desglose subtotal/descuento/envío/IGV/total en servidor.
**Salida:** cotización de insumos para Tambogrande/Sullana con envío gratis sobre el umbral de su zona; zona sin cobertura responde 422 con recojo alternativo; la conversión descuenta stock una sola vez.

### P4 — M4 Chatbot con mejora continua (antes de habilitar IA externa en serio)
1. KB versionada + recuperación con citas; herramientas en vivo para precio/stock/pedido.
2. Guardrails BR-IA01/02/03 + registro extendido; feedback y cola de validación del agrónomo.
3. Métricas y set de regresión alimentado con respuestas validadas; incidente = bloqueo de publicación de versión.
**Salida:** pregunta con dosis inventada por la IA es bloqueada; pregunta de precio de catálogo responde con dato en vivo y cita; agrónomo valida/corrige desde admin y la corrección aprobada entra a KB.

### P5 — Publicación y monetización endurecidas
1. Cierre de la deuda UI restante: pantallas admin de cuentas bloqueadas y DLQ (servicios backend existentes, sin UI al 2026-12-21). Login 401/429, panel por roles, conciliación de pagos (`/admin/pagos`) y caja (`/admin/caja`) ya están implementados (`AUTO-AUDITORIA.md` §8).
2. Legales/soporte operativos: términos, privacidad, disclaimer agronómico, SLA de asesoría publicado, procedimiento de devoluciones.
3. Observabilidad de negocio: conversión cotización→pedido, SLA de asesoría, fallback/incidentes de chat, DLQ.
4. Monetización MVP (sin inventar precios en este documento): margen de insumos + tarifa de envío/promociones; asesoría incluida como servicio de postventa y, solo si el negocio lo valida, planes premium posteriores.
**Salida:** checklist de publicación firmado por rol dueño (agronomo, contable, soporte) y build/tests en verde.

## 7. Riesgos y decisiones abiertas

| # | Riesgo/decisión | Tratamiento |
|---|---|---|
| R1 | Umbrales INIA no extraíbles (PDF escaneado) | P0: transcripción manual validada por agrónomo; hasta entonces, alertas sin números (BR-FLO02) |
| R2 | Courier real, tarifas y plazos fuera de Piura | P3 arranca con zonas de Piura cargadas por el negocio; courier = datos/tarea manual, integración después |
| R3 | IGV sobre envío/descuento | BR-ECO08: componentes separados + criterio contable registrado como parámetro |
| R4 | IA externa inventa dosis/precios | BR-PUB02 + guardrails P4 antes de escalar IA; starts en BD/KB |
| R5 | Rol PRODUCTOR vs CLIENTE; validación de asesorías paga | Decisiones de negocio abiertas de `Api/01…`; no bloquean P0–P1 si se decide perfil sobre CLIENTE |

## 8. Criterios de aceptación del MVP publicable

- [ ] Un productor de mango Kent registra su campaña, recibe alertas de floración útiles y escala una consulta a un agrónomo que responde con seguimiento.
- [ ] Cotiza insumos con destino en Piura, ve envío gratis al superar el umbral de su zona (o tarifa exacta si no), convierte la cotización en pedido y paga por el flujo QR existente sin regresiones.
- [ ] El chatbot responde floración/plagas con cita y sin dosis inventadas; lo incorrecto se deriva a un humano y entra a validación.
- [ ] Ningún umbral agronómico, tarifa, umbral de envío gratis ni base de IGV existe sin fuente/dueño registrado en el sistema.
- [ ] Este plan se ejecutó solo como diseño en `Documentacion/`; el código no fue modificado.
