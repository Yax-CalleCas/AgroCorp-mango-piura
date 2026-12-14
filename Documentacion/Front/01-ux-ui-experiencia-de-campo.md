# Front 01 — UX/UI y experiencia de campo

> Estado: diseño. Las pantallas marcadas *existente* ya están en
> `frontend/src/app/app.routes.ts`; las marcadas **proyectada** no existen aún.
> Este documento no modifica código: describe qué construir y con qué contratos.

## 1. Objetivos

1. Que un productor en campo (celular, sol, conectividad intermitente) registre un riego/aplicación en <1 minuto.
2. Que el agrónomo revise varias campañas y detecte riesgos (carencia, severidad ALTA, estrés hídrico) sin abrir cada ficha.
3. Cerrar la deuda UI ya documentada: conciliación de pagos, cuentas bloqueadas, DLQ y login 401/429.

## 2. Alcance

### Incluye
- Mapa de pantallas por rol y componentes reutilizables sobre la base actual (`frontend/src/app/shared/ui/*`: modal, spinner, empty-state, toast, rating-bar).
- Reglas UX de formularios de campo: offline-tolerant, unidades, confirmaciones con motivo, fotos.
- Deuda UI admin existente (pendiente verificado, no inventado).

### Excluye
- Rediseño de marca/logo/tipografía global.
- App nativa: se diseña **web responsive primero**; PWA/offline va por fases (roadmap).

## 3. Estado actual verificado

| Pantalla | Estado |
|---|---|
| Inicio, variedades (+detalle), insumos (+detalle), asesoramiento | Existe — `app.routes.ts:75-109` |
| Login / registro | Existe (falta reflejar 401 con intentos y 429 con cuenta regresiva) — `agricultura/README.md:336` |
| Carrito, mis pedidos + flujo pago QR, perfil, chat IA | Existe — `app.routes.ts:122-148` |
| Admin: dashboard, insumos, variedades, etapas, plagas, pedidos, usuarios, calificaciones | Existe — `app.routes.ts:19-67` |
| Admin: conciliación de pagos, cuentas bloqueadas, monitoreo DLQ (servicios ya existen en backend) | **Pendiente UI** — `agricultura/README.md:337-340`, `AUTO-AUDITORIA.md:182-185` |
| Campo: parcelas, campañas, riego/aplicaciones/monitoreo/cosecha | **Proyectado** (este documento) |

## 4. Modelo de datos consumido / estados

- El frontend **no inventa estados**: muestra `estadoPago`, etapas y campañas tal como vienen de la API (criterio ya aplicado en pagos, `AUTO-AUDITORIA.md:116`).
- Selectores dependientes: `Cultivo → Variedad → Etapa` se cargan en cascada; `Parcela → Campaña` igual. Sin caché mutable en cliente: cada cambio de parcela invalida campañas.
- Formularios de campo: borrador local hasta guardar; si falla la red, el borrador se conserva y se muestra "Pendiente de envío" (diseño offline mínimo, sin sincronización automática en MVP).
- Unidades: selector cerrado KG/G/TM/L/ML/UNIDAD con la unidad del insumo preseleccionada; nunca texto libre (regla BR-CAM10).

## 5. Pantallas o componentes clave

### 5.1 Área campo (proyectada, rol PRODUCTOR/AGRONOMO)

| Ruta proyectada | Pantalla | Componentes clave |
|---|---|---|
| `/campo` | Mis parcelas y campañas | `SelectorCampanaComponent` (sticky), `CampanaCardComponent` (cultivo, etapa estimada, días a cosecha, semáforo), `EmptyState` si no hay campaña |
| `/campo/campanas/:id` | Línea de tiempo de campaña | `SemaforoEtapaComponent`, línea de eventos (fenología, riego, aplicación, monitoreo, cosecha), botón primario contextual según etapa |
| `/campo/campanas/:id/riego/nuevo` | Registrar riego | Fecha/hora, método, duración, caudal o volumen, fuente de agua; lámina mm/ha calculada en vivo; advertencia si etapa = inducción floral |
| `/campo/campanas/:id/aplicacion/nueva` | Registrar aplicación | Buscador de insumo con dosis de etiqueta visible, cantidad+unidad, vía, objetivo (etapa/plaga), EPP, origen del insumo; muestra fecha segura de cosecha |
| `/campo/campanas/:id/monitoreo/nuevo` | Registrar monitoreo | Plaga del catálogo o hallazgo libre, incidencia %, severidad, foto, acción tomada |
| `/campo/campanas/:id/cosecha/nueva` | Registrar cosecha | Kg, calibre, destino, °Brix (mango), merma; rendimiento parcial kg/ha en vivo |
| `/campo/resumen` | Resumen de campaña | Totales de riego, aplicaciones por insumo, último monitoreo por plaga, avisos (carencia, severidad alta) |

### 5.2 Cierre de deuda UI existente (antes que campo)

| Pantalla | Contrato backend ya existente | Componente |
|---|---|---|
| `auth`: 401 con intentos restantes, 429 con countdown y `reintentarEnSegundos` | BR-A03/A04/A14 | `LoginPage` — mensajes desde el cuerpo de error, sin inventar textos de estado |
| Admin › Conciliación de pagos | `GET /api/admin/pagos/pendientes`, aprobar/rechazar, cobro en tienda (`agricultura/README.md:181-185`) | Tabla con antigüedad, monto esperado vs. recibido, acciones con confirmación |
| Admin › Cuentas bloqueadas | `GET /api/admin/usuarios/bloqueados`, desbloquear (`agricultura/README.md:186-188`) | Lista con nivel y `bloqueadoHasta` con countdown |
| Admin › Monitoreo DLQ | `GET /api/admin/mensajes/dlq`, reprocesar | Lista + reproceso con confirmación; nunca auto-reprocesa |

### 5.3 Navegación

- Shell público/cliente se mantiene; se agrega entrada **"Mi campo"** solo si el rol es PRODUCTOR/AGRONOMO/ADMIN.
- Panel admin: nuevos enlaces en `admin-layout` para las tres pantallas de §5.2 (hoy ausentes, `agricultura/README.md:340`).
- Guards: campo con `authGuard` + rol; un productor nunca ve el panel admin (ya protegido por `roleGuard`, `app.routes.ts:17-18`).

## 6. Reglas de negocio (UX)

| Código | Regla |
|---|---|
| BR-UX01 | Toda acción destructiva o de cosecha dentro de carencia exige confirmación con motivo escrito; el motivo viaja a la API. |
| BR-UX02 | Ningún formulario de campo permite guardar con campaña cerrada: la UI lo bloquea antes del envío y la API responde 409 igual (defensa en profundidad). |
| BR-UX03 | Los mensajes 401/429/409 se pintan desde `codigo`/`mensaje` del backend, con datos extra (`montoEsperado`, `intentosRestantes`, `reintentarEnSegundos`) cuando existan. |
| BR-UX04 | Foto de monitoreo/cosecha: comprimida en cliente, con nombre legible (fecha_parcela_plaga); sin foto, el campo es válido pero se muestra distintivo "sin evidencia". |
| BR-UX05 | Texto simple y grande en acciones de campo: botones mínimo 44px, etiquetas con unidad visible ("kg", "L", "horas"), sin depender solo del color para severidad/estado. |
| BR-UX06 | El chatbot/asesor nunca muestra una recomendación de dosis aplicada: solo enlaza al catálogo y a la bitácora; la dosis final la confirma el usuario/agronomo. |
| BR-UX07 | Empty states con acción siguiente ("Crea tu primera campaña") en lugar de listas vacías mudas. |

## 7. Criterios de aceptación

- [ ] Login: tras 3 fallos se ve cuenta regresiva del bloqueo (60 s nivel 1) sin recargar; con contraseña correcta durante bloqueo se muestra el 429.
- [ ] Admin puede conciliar un pago, desbloquear una cuenta y reprocesar un DLQ desde UI, consumiendo los endpoints existentes.
- [ ] Registrar un riego desde el celular toma ≤4 campos obligatorios y muestra la lámina mm/ha resultante antes de guardar.
- [ ] Registrar aplicación precarga la dosis de etiqueta y avisa la fecha segura de cosecha si hay carencia.
- [ ] Un PRODUCTOR no ve "Mi campo" de otro productor ni el panel admin; un CAJERO no ve el área de campo.
- [ ] Sin conexión, un registro en curso no se pierde: queda como borrador visible hasta enviar o descartar.
