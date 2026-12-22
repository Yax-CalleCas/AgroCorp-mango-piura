# AgroCorp Piura — Documentación de diseño funcional, UX/UI y dominio agrícola

> Ámbito de esta carpeta: diseño de producto. Aquí no vive código fuente.
> Fuente de verdad del estado actual: inspección del repo (`agricultura/`,
> `frontend/`, `AUTO-AUDITORIA.md`, `agricultura/README.md`) al **2026-12-21**,
> tras la remediación de la auditoría externa. La matriz histórica BR-* sigue
> en `AUTO-AUDITORIA.md` §1–§7 y el estado de la remediación en su §8.

## 1. Objetivo

Ordenar el diseño de la plataforma agrícola de Piura para pasar de un catálogo
comercial de mango a una plataforma de gestión de campo por campaña, sin romper
la base ya construida (catálogo, pedidos, pagos QR, auth con bloqueo progresivo,
mensajería RabbitMQ/outbox).

## 2. Estado actual verificado (y corrección al "10%")

El avance "<10%" declarado convive con `AUTO-AUDITORIA.md:4` ("Alcance
entregado: backend completo + frontend de pagos y login") y
`agricultura/README.md:3-5`. La lectura reconciliada es:

| Capa | Estado evidenciado | Evidencia |
|---|---|---|
| Catálogo mango Piura | **Existe** | Variedades Kent/Edward/Haden, etapas Kent/Edward/Haden, 5 plagas y 7 insumos en `agricultura/src/main/java/com/mango/agricultura/config/DataSeeder.java` |
| Pedidos + pagos QR + conciliación | **Existe (backend y UI admin)** | `AUTO-AUDITORIA.md` §1–§2 y §8; endpoints y flujo en `agricultura/README.md` §4; panel `/admin/pagos` y `/admin/caja` en `frontend/README.md` |
| Auth con bloqueo progresivo | **Existe (backend y UI de login)** | BR-A01…BR-A16 en `AUTO-AUDITORIA.md` §3; 401/429 con intentos y cuenta regresiva en `frontend/src/app/features/auth/auth.pages.ts` |
| Mensajería RabbitMQ/outbox/DLQ | **Existe (backend)** | BR-M01…BR-M16 en `AUTO-AUDITORIA.md` §4 |
| Frontend público + panel admin por roles | **Existe** | Rutas y guards en `frontend/src/app/app.routes.ts`; roles en `frontend/README.md` |
| UI admin de cuentas bloqueadas, DLQ y páginas legales | **Pendiente** | Endpoints de bloqueo/DLQ en el backend; faltan componentes/rutas. Las páginas legales/RUC requieren datos reales (`agricultura/README.md` §3.5 y §7) |
| Dominio de campo: campaña, parcela, riego, fertilización aplicada, monitoreo, cosecha | **No existe** | No hay entidades `Campana/Parcela/RegistroCampo` en `agricultura/src/main/java/com/mango/agricultura/model/`; solo catálogo de referencia |

**Conclusión de diseño:** el ~10% es el avance *del dominio de campo* sobre el
total de la plataforma agrícola. La base comercial es reutilizable; el diseño
nuevo se concentra en campo, no en rehacer pagos.

**Nota de remediación (2026-12-21):** la auditoría externa detectó fallas de
lógica en pedidos/pagos, configuración y migraciones; se corrigieron y
documentaron con evidencia en `AUTO-AUDITORIA.md` §8 y `agricultura/README.md`.
En particular: el job de expiración ya cancela pedidos impagos, los pagos QR
declarados ya no vencen a los 15 minutos, un webhook no revive pedidos
cancelados, se añadió la migración Flyway `V1`, se endurecieron roles/secretos
y se implementaron las pantallas admin de conciliación y caja. Siguen
pendientes explícitos: integración bancaria/correo reales, UI de cuentas
bloqueadas/DLQ, páginas legales/RUC y la ejecución de las pruebas de
integración con Docker activo.

## 3. Alcance

- **Incluye (este paquete):** visión y alcance, modelo de dominio de campo
  compatible, flujos de fenología/riego/fertilización/monitoreo/cosecha,
  UX/UI por rol, backlog priorizado y criterios de aceptación.
- **Excluye:** código fuente, migraciones, contratos implementados. Todo
  endpoint o entidad marcado **PROYECTADO** es diseño, no existencia verificada.

## 4. Mapa de documentos

| Documento | Pregunta que responde |
|---|---|
| `Api/01-diseno-dominio-campo-campana-parcela.md` | ¿Cómo se modela cultivo→variedad→parcela→campaña y qué endpoints se proyectan? |
| `Api/02-fenologia-riego-fertilizacion-monitoreo.md` | ¿Cómo se registran riego, aplicaciones, monitoreo de plagas y cosecha en Piura? |
| `Front/01-ux-ui-experiencia-de-campo.md` | ¿Qué pantallas/componentes ve productor, agrónomo, cajero y admin? |
| `03-roadmap-backlog-y-criterios-de-aceptacion.md` | ¿En qué orden se construye y cómo se acepta cada hito? |
| `Api/03-srs-auditoria-arquitectura-modulos.md` | Auditoría, SRS y arquitectura de floración, asesoría, cotizaciones/envíos y chatbot con mejora continua |
| `04-plan-implementacion-mvp-publicable.md` | Plan P0–P5 (incremental) hacia un MVP publicable y monetizable |

## 5. Modelo de datos / flujos (resumen)

```
Cultivo ──< Variedad ──< EtapaFenologica (referencia, catálogo)
   │            ▲
   │            └── Productor ──< Parcela ──< Campaña ──< RegistroCampo
   │                                                    ├─ Fenología observada
Insumo (ProductoQuimico) ──M:N── PlagaEnfermedad          ├─ Riego
   │                        └──── EtapaFenologica          ├─ Aplicación de insumo
   └──────────────────────────────────────────────────────┤   └─ descuenta stock (opcional)
                                                          ├─ Monitoreo plaga/enfermedad
Pedido (compra de insumo) ────────────────────────────────┤   └─ origen del insumo aplicado
                                                          └─ Cosecha
```

## 6. Pantallas o componentes clave (resumen)

- Público: inicio, variedades, insumos, asesoramiento, login/registro (`frontend/src/app/app.routes.ts`).
- Cliente/productor: carrito/checkout (entrega y comprobante N10), pedidos/pago QR o tienda, perfil, chat (`frontend/src/app/app.routes.ts`).
- **Proyectado campo:** Mis parcelas, Campaña activa, Registrar riego/aplicación/monitoreo, Cosecha, Resumen de campaña.
- Admin (`/admin`, según rol): dashboard, insumos, variedades, etapas, plagas, caja de tienda, conciliación de pagos, pedidos, usuarios y calificaciones (`frontend/src/app/app.routes.ts`). El rol `AGRONOMO` accede solo al catálogo técnico; `CAJERO`, solo a caja.
- **Pendiente UI admin/documentación:** cuentas bloqueadas, monitoreo DLQ y páginas legales/RUC visibles (no implementadas; ver `agricultura/README.md` §7 y `frontend/README.md`).

## 7. Reglas de negocio rectoras

1. **No romper la base comercial:** `Pedido/Pago` siguen siendo la única vía de compra; el registro de campo no marca pedidos PAGADO ni mueve stock sin regla explícita (ver `BR-C02` en `Api/02…`).
2. **Mango primero, multi-cultivo por diseño:** todo lo nuevo cuelga de `Cultivo`, aunque el MVP opere solo mango Kent.
3. **Referencia ≠ registro:** el catálogo (`EtapaFenologica`, dosis de etiqueta) recomienda; el campo registra lo ejecutado. Nunca se mezclan en la misma tabla.
4. **Toda dosis aplicada se guarda estructurada** (cantidad + unidad + vía), no solo texto libre como hoy `dosisRecomendada` (`agricultura/src/main/java/com/mango/agricultura/model/ProductoQuimico.java:64-65`).

## 8. Criterios de aceptación de este paquete documental

- [ ] Cada documento contiene: objetivos, alcance, modelo/flujos, pantallas/componentes, reglas de negocio y criterios de aceptación.
- [ ] Cada afirmación de "existe" cita archivo:método defendible; cada propuesta se marca **PROYECTADO**.
- [ ] Ningún documento exige borrar datos del seed actual de mango (`DataSeeder.java:124-245`).
