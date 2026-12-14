# AgroCorp Piura — Documentación de diseño funcional, UX/UI y dominio agrícola

> Ámbito de esta carpeta: diseño de producto. Aquí no vive código fuente.
> Fuente de verdad del estado actual: inspección del repo (`agricultura/`, `frontend/`, `AUTO-AUDITORIA.md`) al 2026-12-12.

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
| Catálogo mango Piura | **Existe** | Variedades Kent/Edward/Haden, etapas Kent/Edward/Haden, 5 plagas y 7 insumos en `agricultura/src/main/java/com/mango/agricultura/config/DataSeeder.java:124-245` |
| Pedidos + pagos QR + conciliación | **Existe (backend)** | BR-P01…BR-P26 `CUMPLE/PARCIAL` en `AUTO-AUDITORIA.md:13-42`; endpoints en `agricultura/README.md:161-191` |
| Auth con bloqueo progresivo | **Existe (backend)** | BR-A01…BR-A16 en `AUTO-AUDITORIA.md:46-65` |
| Mensajería RabbitMQ/outbox/DLQ | **Existe (backend)** | BR-M01…BR-M16 en `AUTO-AUDITORIA.md:69-87` |
| Frontend público + admin catálogo | **Existe** | Rutas en `frontend/src/app/app.routes.ts:11-153` |
| UI admin de pagos/auth/DLQ | **Pendiente** | `agricultura/README.md:332-342`; `AUTO-AUDITORIA.md:178-190` |
| Dominio de campo: campaña, parcela, riego, fertilización aplicada, monitoreo, cosecha | **No existe** | No hay entidades `Campana/Parcela/RegistroCampo` en `agricultura/src/main/java/com/mango/agricultura/model/`; solo catálogo de referencia |

**Conclusión de diseño:** el ~10% es el avance *del dominio de campo* sobre el
total de la plataforma agrícola. La base comercial es reutilizable; el diseño
nuevo se concentra en campo, no en rehacer pagos.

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

- Público: inicio, variedades, insumos, asesoramiento, login/registro (`frontend/src/app/app.routes.ts:75-121`).
- Cliente/productor: carrito, pedidos/pago QR, perfil, chat (`frontend/src/app/app.routes.ts:122-148`).
- **Proyectado campo:** Mis parcelas, Campaña activa, Registrar riego/aplicación/monitoreo, Cosecha, Resumen de campaña.
- Admin: dashboard, insumos, variedades, etapas, plagas, pedidos, usuarios, calificaciones (`frontend/src/app/app.routes.ts:19-67`) + UI pendiente de conciliación/cuentas bloqueadas/DLQ.

## 7. Reglas de negocio rectoras

1. **No romper la base comercial:** `Pedido/Pago` siguen siendo la única vía de compra; el registro de campo no marca pedidos PAGADO ni mueve stock sin regla explícita (ver `BR-C02` en `Api/02…`).
2. **Mango primero, multi-cultivo por diseño:** todo lo nuevo cuelga de `Cultivo`, aunque el MVP opere solo mango Kent.
3. **Referencia ≠ registro:** el catálogo (`EtapaFenologica`, dosis de etiqueta) recomienda; el campo registra lo ejecutado. Nunca se mezclan en la misma tabla.
4. **Toda dosis aplicada se guarda estructurada** (cantidad + unidad + vía), no solo texto libre como hoy `dosisRecomendada` (`agricultura/src/main/java/com/mango/agricultura/model/ProductoQuimico.java:64-65`).

## 8. Criterios de aceptación de este paquete documental

- [ ] Cada documento contiene: objetivos, alcance, modelo/flujos, pantallas/componentes, reglas de negocio y criterios de aceptación.
- [ ] Cada afirmación de "existe" cita archivo:método defendible; cada propuesta se marca **PROYECTADO**.
- [ ] Ningún documento exige borrar datos del seed actual de mango (`DataSeeder.java:124-245`).
