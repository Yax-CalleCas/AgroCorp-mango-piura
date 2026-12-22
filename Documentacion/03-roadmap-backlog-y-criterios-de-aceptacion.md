# 03 — Roadmap, backlog priorizado y criterios de aceptación

> Orden de construcción del dominio de campo sobre la base comercial existente.
> Cada ítem referencia su documento de diseño; nada aquí autoriza tocar código
> sin pasar antes por su criterio de aceptación.
>
> **Actualización 2026-12-21:** de la Fase 0 ya están implementados el login
> 401/429, el panel por roles, la conciliación de pagos (`/admin/pagos`) y la
> caja (`/admin/caja`). Quedan pendientes las pantallas de cuentas bloqueadas y
> DLQ, además de las fases de dominio de campo. Evidencia en
> `AUTO-AUDITORIA.md` §8.

## 1. Objetivos

1. Poner en manos del productor piurano el registro de campo de mango lo antes posible, reutilizando catálogo, pedidos y pagos ya construidos.
2. Secuenciar para no romper lo que hoy funciona (pagos BR-P, auth BR-A, mensajería BR-M con evidencia en `AUTO-AUDITORIA.md`).

## 2. Alcance

### Incluye
- Fases 0–4 con backlog, dependencias y criterios de aceptación por hito.
- Deuda UI admin/auth ya verificada como fase previa (es barata y desbloquea soporte).

### Excluye
- Cronograma en fechas calendario: las ventanas dependen de campaña agrícola y disponibilidad; se ordena por hitos, no por meses.

## 3. Modelo/flujos (orden de dependencias)

```
Fase 0  Cultivo>Variedad (migra seed mango) ──┐
        UI deuda: login 401/429, admin pagos/  ├─► Fase 1  Parcela+Campaña (mango)
        bloqueos/DLQ ─────────────────────────┘        │
                                                       ▼
                              Fase 2  Fenología observada + Riego + Aplicación
                                                       │
                                                       ▼
                              Fase 3  Monitoreo + Cosecha + Resumen + avisos
                                                       │
                                                       ▼
                              Fase 4  Banano/Limón operativos · offline/PWA ·
                                      arroz/algodón cuando haya demanda
```

## 4. Pantallas/componentes por fase

| Fase | Entrega UI | Backend (diseño) |
|---|---|---|
| 0 | Login con bloqueo visible; panel por roles; admin: conciliación y caja implementados; pendientes bloqueados y DLQ | Sin cambios de dominio; solo consumir endpoints existentes |
| 1 | `/campo`: parcelas, campañas, selector de campaña | `Cultivo`, `Variedad` generalizada, `Parcela`, `Campana` (doc Api/01) |
| 2 | Línea de tiempo; formularios riego y aplicación | `FenologiaObservada`, `RegistroRiego`, `AplicacionInsumo` (doc Api/02) |
| 3 | Monitoreo, cosecha, resumen de campaña, semáforos | `Monitoreo`, `Cosecha`, agregados de resumen (doc Api/02) |
| 4 | Plantillas banano/limón; instalable PWA; borrador offline sincronizado | Cultivos nuevos, sincronización idempotente por UUID de cliente |

## 5. Reglas de negocio rectoras del roadmap

| Código | Regla |
|---|---|
| BR-R01 | Ninguna fase reabre lo cerrado: pagos (BR-P01…26), bloqueo de login (BR-A01…16) y mensajería (BR-M01…16) solo se tocan si un criterio de aceptación de campo lo exige por escrito. |
| BR-R02 | Mango es el cultivo operativo hasta cerrar la Fase 3; banano/limón se modelan desde la Fase 0 pero no se operan hasta la Fase 4. |
| BR-R03 | Todo registro nuevo es aditivo: si mañana se desactiva campo, pedidos/pagos/catálogo siguen funcionando solos. |
| BR-R04 | Cada fase se acepta con datos reales del seed (san Lorenzo/Medio Piura) y un usuario demo por rol (admin, cajero, agrónomo, cliente según `agricultura/README.md:55-61`). |

## 6. Backlog priorizado

### Fase 0 — Saneamiento y deuda UI (quick wins)
1. UI login 401/429 (`Front/01 §5.2`). **Aceptación:** countdown visible; login correcto en bloqueo ⇒ 429 pintado. *(Implementado; verificación E2E manual pendiente.)*
2. UI admin conciliación de pagos y caja. *(Implementado: `/admin/pagos`, `/admin/caja`.)* Cuentas bloqueadas y DLQ: **pendientes de UI**. **Aceptación:** las acciones completan contra la API existente.
3. Generalización `Cultivo → Variedad` migrando el seed mango sin perder etapas. **Aceptación:** Kent/Edward/Haden intactos bajo `MANGO` (BR-CAM05).

### Fase 1 — Parcela y campaña de mango (MVP campo)
1. ABM parcela por productor/agronomo asignado. 2. ABM campaña con estados y ventana. 3. `/campo` con selector y tarjetas.
**Aceptación:** productor crea campaña Kent 2026-2027 y la activa; otro productor no la ve (BR-CAM02); transiciones inválidas ⇒ 400/409 (BR-CAM03).

### Fase 2 — Fenología, riego y aplicación
1. Fenología observada sobre línea de tiempo. 2. Registro de riego con advertencias por etapa. 3. Aplicación de insumo con dosis snapshot, vía, carencia y origen.
**Aceptación:** BR-CAM09…16 de `Api/02`: advertencias en inducción floral, 400 por unidad incompatible, fecha segura de cosecha visible.

### Fase 3 — Monitoreo, cosecha y resumen
1. Monitoreo con foto e incidencia/severidad. 2. Cosecha con destino/calibre/°Brix. 3. Resumen de campaña con totales y rendimiento kg/ha.
**Aceptación:** severidad ALTA avisada al agrónomo (BR-CAM17); campaña cerrada rechaza registros (BR-CAM12); rendimiento con área explícita (BR-CAM18).

### Fase 4 — Extensión
1. Banano orgánico y limón Tahití operativos (etapas, plagas propias: sigatoka negra en banano; manejo de floraciones en limón).
2. Offline-first/PWA con cola de borradores e idempotencia.
3. Arroz y algodón **solo** si hay productores/juntas de riego que los pidan: exigen lógica de turnos de agua distinta (gravedad por comisión), fuera del MVP por diseño (doc Api/01 §2).

## 7. Riesgos y decisiones abiertas

| # | Riesgo / decisión | Tratamiento propuesto |
|---|---|---|
| R1 | Continuidad del negocio: confundir "10%" con "no hay nada" y rehacer pagos | Este paquete parte de la base verificada; Fase 0 es UI, no reescritura |
| R2 | Rol PRODUCTOR nuevo vs. perfil sobre CLIENTE | Decisión abierta: se recomienda rol nuevo + migración de productores demo; nunca renombrar `CLIENTE` |
| R3 | Descuento de stock al aplicar | MVP: registrar sin descontar; flag `origenInsumo=STOCK_PROPIO` con descuento opt-in en Fase 2 tardía |
| R4 | Conectividad en campo (tranqueras, fundos alejados) | Borrador local desde Fase 2; sincronización automática recién en Fase 4 |
| R5 | Umbrales SENASA/exportación (mosca de la fruta) | Umbral configurable por campaña (BR-CAM17); el sistema avisa, no sanciona ni bloquea exportación por sí solo |
| R6 | Fotos y datos personales en monitoreo | Sin datos sensibles en eventos (mismo criterio BR-M10); fotos al almacenamiento propio del backend, no terceros |

## 8. Criterios de aceptación globales del producto

- [ ] Un productor de mango Kent en San Lorenzo puede: crear su parcela y campaña, registrar riego/aplicación/monitoreo/cosecha desde el celular, y ver su rendimiento kg/ha al cerrar.
- [ ] El agrónomo ve las campañas asignadas con semáforos de carencia y severidad sin entrar una por una.
- [ ] Comprar un insumo por la tienda/heredar el flujo de pago QR no cambió: ningún criterio BR-P regresiona.
- [ ] Ningún registro de campo inventa datos: lámina, carencia y rendimiento nulos cuando falta el dato fuente (BR-CAM14, BR-CAM16, BR-CAM18).
- [ ] La documentación de diseño quedó solo en `Documentacion/`; el código no fue tocado por este paquete.
