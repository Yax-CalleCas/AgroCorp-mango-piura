# 01 — Diseño de dominio de campo: cultivo, variedad, parcela y campaña

> Estado de esta propuesta: **PROYECTADO** (diseño). Nada de lo nuevo existe hoy en código.
> Compatibilidad obligatoria con las entidades actuales `VariedadMango`, `EtapaFenologica`,
> `PlagaEnfermedad`, `ProductoQuimico`, `Pedido`, `Pago` y `Usuario`.

## 1. Objetivos

1. Permitir gestionar el trabajo real de un fundo piurano: qué parcela, qué cultivo/variedad, en qué campaña y en qué etapa fenológica está.
2. Generalizar el modelo mango-only sin perder los datos ya sembrados (Kent, Edward, Haden).
3. Registrar productor, responsable agronómico y propiedad de la parcela como base de permisos.

## 2. Alcance

### Incluye
- Entidades proyectadas: `Cultivo`, `Parcela`, `Campana`, `CampanaParcela` (si una parcela rota de cultivo entre campañas), `ResponsableAgronomo` (asignación).
- Evolución compatible de `VariedadMango`: pasa a depender de `Cultivo`; se conserva nombre de tabla histórico o se migra con vista de compatibilidad — decisión de implementación, no de este documento.
- Ventana de campaña estructurada (hoy `temporada` es texto libre: `VariedadMango.java:40-42`, ej. "Octubre - Enero").
- Endpoints proyectados `/api/campo/*` y reglas de permisos por propietario.

### Excluye
- Manejo de agua a nivel de comisión de regantes / junta de usuarios (turnos del canal Chira-Piura, San Lorenzo): solo se referencia el sistema de riego de la parcela.
- Sensores IoT, estaciones meteorológicas y teledetección: se dejan como atributos referenciales futuros (`fuenteDato`).
- Arroz y algodón como cultivos operativos del MVP (sí quedan modelables: ver §5).

## 3. Estado actual verificado

| Hecho | Evidencia |
|---|---|
| La variedad es mango y dueño de sus etapas | `VariedadMango.java:57-58` (`@OneToMany etapas`); `EtapaFenologica.java:21-23` (`variedad_id NOT NULL`) |
| Etapas solo de referencia, con fase mango-específica | `EtapaFenologica.java:28-43`: `faseFisiologica` ∈ `ESTRES_NECESARIO`/`ENERGIA_BALANCE` (`DominioAgronomico.java:20`), `diasDuracion`, `recomendacionesRiego` texto |
| Insumo ↔ plaga / etapa ya relacionable | `ProductoQuimico.java:109-125` (`producto_plaga`, `producto_etapa`) |
| Roles actuales | `VISITANTE, CLIENTE, AGRONOMO, ADMIN, CAJERO` — `DataInitializer.java:24-25` |
| Catálogo sembrado | Kent/Edward/Haden + etapas + 5 plagas + 7 insumos — `DataSeeder.java:124-245` |
| No existe parcela ni campaña | Sin clases en `model/`; `Pedido.java` solo conoce cliente, productos y pago |

## 4. Modelo de datos / flujos

### 4.1 Entidades proyectadas

```
Cultivo            id, nombre (MANGO, BANANO, LIMON, ARROZ, ALGODON), activo
Variedad           id, cultivo_id FK, nombre, descripcion, imagen, origen,
                   temporadaTexto (legado), mesInicio, mesFin (ventana),
                   caracteristicasClimaticas, dulzor/acidez/fibra/aroma (solo mango; nullable)
EtapaFenologica    (existente) + etapaCodigo estable: BROTACION, INDUCCION_FLORAL,
                   FLORACION, CUAJADO, DESARROLLO_FRUTO, MADURACION_COSECHA,
                   POSTCOSECHA_PODA… y mapeo a faseFisiologica legada
Parcela            id, productor_id FK(Usuario), nombre_fundo, distrito, provincia,
                   areaHa, sistemaRiego (GOTEO|MICROASPERSION|GRAVEDAD|ASPERSION),
                   tipoSuelo (texto), lat/lng opcionales, activo
Campana            id, parcela_id FK, cultivo_id, variedad_id, codigo
                   (ej. MAN-KENT-2026-2027), fechaInicioPrevista, fechaFinPrevista,
                   fechaInicioReal, fechaFinReal, estado, agronomoResponsableId FK
                   (PLANIFICADA|ACTIVA|EN_COSECHA|CERRADA|ANULADA), notas
RegistroCampo      ver documento 02 (riego, aplicación, monitoreo, fenología, cosecha)
```

### 4.2 Flujo de alta de una campaña (mango Kent, valle San Lorenzo)

1. Productor (o agrónomo en su nombre) crea parcela: fundo, distrito (Tambogrande, Las Lomas, Sullana…), hectáreas, sistema de riego.
2. Crea campaña: cultivo MANGO → variedad Kent → código `MAN-KENT-2026-2027`, inicio previsto alineado a brotación post-poda.
3. El sistema sugiere etapas de referencia de Kent (`DataSeeder.java:147-161`: brotación 30 d → floración 45 d → cuajado 40 d → desarrollo 60 d → maduración/cosecha 30 d) sin bloquear el registro real.
4. La campaña pasa a `ACTIVA` con `fechaInicioReal`; desde ahí acepta registros de campo (doc 02).
5. Al terminar cosecha se cierra con rendimiento (kg/ha) y no acepta registros nuevos salvo reapertura auditada por ADMIN/AGRONOMO.

### 4.3 Endpoints proyectados (diseño, no implementados)

| Método | Ruta | Uso | Rol |
|---|---|---|---|
| GET/POST | `/api/campo/parcelas` | Listar/crear parcelas propias | PRODUCTOR*, AGRONOMO, ADMIN |
| GET/PUT | `/api/campo/parcelas/{id}` | Detalle/editar parcela propia | dueño o agrónomo asignado |
| GET/POST | `/api/campo/campanas` | Campañas (filtro parcela/cultivo/estado) | PRODUCTOR*, AGRONOMO, ADMIN |
| PATCH | `/api/campo/campanas/{id}/estado` | Transiciones PLANIFICADA→ACTIVA→EN_COSECHA→CERRADA | dueño/agronomo |
| GET | `/api/campo/campanas/{id}/resumen` | Etapa actual, riego aplicado, aplicaciones, monitoreo, avance de cosecha | dueño/agronomo/admin |

\* Rol **PRODUCTOR**: propuesta de evolución; hoy ese usuario es `CLIENTE`
(`DataInitializer.java:25`). Este documento propone crear el rol nuevo o un
perfil-productor sobre `CLIENTE`, **sin renombrar** `CLIENTE` para no romper
el flujo comercial.

## 5. Adaptación agrícola Piura por cultivo

| Cultivo | Ventana típica (referencia de diseño) | Etapa crítica | Riego predominante |
|---|---|---|---|
| Mango Kent/Edward/Haden | Floración invierno–primavera; cosecha oct–ene | Estrés hídrico inducido en floración; postcosecha oct–ene | Goteo, gravedad tecnificada en San Lorenzo |
| Banano orgánico (Sullana–Chira) | Todo el año, picos por clima | Emisión, bellota, racimo | Microaspersión/gravedad |
| Limón Tahití (San Lorenzo, Chira) | Floraciones todo el año, pico ene–abr | Cuajado y llenado | Goteo/microaspersión |
| Arroz (Chira, Bajo Piura) | Campañas por agua de canal (2/año según dotación) | Almácigo, macollaje, paniculación | Gravedad por turnos |
| Algodón Pima (Piura) | Campaña larga, siembra según agua | Crecimiento vegetativo, floración | Gravedad/goteo |

Regla derivada: **`Campana` es obligatoria para todo registro de campo**;
no se permite "aplicar sin campaña" porque la etapa fenológica solo tiene
sentido dentro de una campaña.

## 6. Pantallas o componentes clave

Remisión detallada en `Front/01-ux-ui-experiencia-de-campo.md`:
selector de parcela/campaña persistente en el encabezado de campo, lista de
campañas por estado, ficha de parcela, y línea de tiempo de etapas de la
campaña activa. Componentes proyectados: `SelectorCampanaComponent`,
`SemaforoEtapaComponent`, `CampanaCardComponent`.

## 7. Reglas de negocio

| Código | Regla |
|---|---|
| BR-CAM01 | Una campaña pertenece a exactamente una parcela, un cultivo y una variedad de ese cultivo. Variedad de otro cultivo ⇒ 400. |
| BR-CAM02 | Solo el productor dueño o un agrónomo asignado puede crear/editar registros de la campaña; ADMIN solo audita y corrige con motivo. CAJERO no accede a campo. |
| BR-CAM03 | Transiciones válidas: `PLANIFICADA→ACTIVA→EN_COSECHA→CERRADA`; `PLANIFICADA/ACTIVA→ANULADA`. Ninguna regresión silenciosa: reabrir una campaña cerrada exige motivo y deja evento. |
| BR-CAM04 | `fechaFinPrevista >= fechaInicioPrevista`; área de parcela > 0. Fechas fuera de ventana de la variedad ⇒ advertencia visible, no error (las campañas reales se corren por clima). |
| BR-CAM05 | Los datos del seed de mango se migran, no se re-siembran: Kent/Edward/Haden quedan bajo `Cultivo=MANGO`; sus etapas conservan orden y `diasDuracion`. |
| BR-CAM06 | La fase legada `ESTRES_NECESARIO/ENERGIA_BALANCE` se conserva como atributo de la etapa de referencia; la etapa observada en campo usa `etapaCodigo`, nunca texto libre. |
| BR-CAM07 | Borrar parcela/campaña con registros ⇒ borrado lógico (`activo=false`), igual patrón que `ProductoQuimico.activo` (`ProductoQuimico.java:91-94`). |
| BR-CAM08 | Un productor puede tener varias parcelas y varios agrónomos asignados por campaña; la asignación es por campaña, no global. |

## 8. Criterios de aceptación

- [ ] Dado el seed actual, al activar el dominio de campo existen 3 variedades bajo `MANGO` con sus etapas intactas (Kent: 5).
- [ ] Un productor crea parcela + campaña Kent y la pasa a `ACTIVA`; otro productor no la ve ni la edita.
- [ ] Crear campaña con variedad de otro cultivo o fechas invertidas devuelve 400 con mensaje de negocio.
- [ ] Cerrar una campaña con registros OK bloquea nuevos registros; reabrirla exige motivo y queda trazado.
- [ ] `GET /resumen` muestra etapa de referencia vigente calculada desde `fechaInicioReal` + `diasDuracion` acumulados, marcada como *estimada* (nunca como hecho).
