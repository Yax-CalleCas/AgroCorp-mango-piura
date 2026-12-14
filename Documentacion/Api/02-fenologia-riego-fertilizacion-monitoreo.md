# 02 — Fenología, riego, fertilización, monitoreo y cosecha

> Estado: **PROYECTADO** (diseño). Complementa al documento 01 (parcela/campaña).
> Reutiliza el catálogo existente: etapas de referencia, plagas y recomendaciones
> de riego sembradas en `DataSeeder.java:146-193` y la relación
> insumo↔plaga/etapa de `ProductoQuimico.java:109-125`.

## 1. Objetivos

1. Convertir las recomendaciones de texto del catálogo (riego por etapa, dosis por etiqueta) en **registros ejecutados** reutilizables para decidir la próxima labor.
2. Darle al agrónomo una bitácora por campaña: qué se regó, qué se aplicó, qué plaga apareció y qué se cosechó.
3. Conectar la compra (`Pedido`) con el uso en campo sin acoplar estados: comprar ≠ aplicar.

## 2. Alcance

### Incluye
- `FenologiaObservada`: etapa real observada en campo vs. etapa de referencia.
- `RegistroRiego`: método, duración, caudal/volumen, lámina mm/ha, jornal/responsable.
- `AplicacionInsumo`: insumo (`ProductoQuimico`), dosis estructurada, vía, objetivo (etapa/plaga), fecha y periodo de carencia.
- `Monitoreo`: hallazgo de plaga/enfermedad/carencia con incidencia, severidad y foto.
- `Cosecha`: fecha, cantidad, calibre, destino y rendimiento.

### Excluye
- Prescripciones automáticas del chatbot: el asesor IA solo consulta el catálogo/bitácora; la prescripción la valida el agrónomo.
- Predicción climática y alertas SENASA automáticas (se listan como futuro en el roadmap).

## 3. Modelo de datos / flujos

### 3.1 Entidades proyectadas

```
FenologiaObservada   id, campana_id, etapa_id (referencia), fechaObservacion,
                     porcentajeAvance (0-100, opcional), nota, fotoUrl, registradoPor
RegistroRiego        id, campana_id, fecha, horaInicio?, duracionHoras, caudalLps?,
                     volumenM3?, metodo (por defecto el de la parcela; puntual si difiere),
                     laminaMmHa derivada, fuenteAgua (CANAL|POZO|RESERVORIO|OTRO),
                     responsable, costoJornal? (PEN, opcional), observaciones
AplicacionInsumo     id, campana_id, producto_id FK, fecha, cantidad, unidad,
                     via (EDAFICA|FOLIAR|FERTIRRIEGO|TRAMPA|OTRO), cultivoObjetivo
                     (etapa_id?|plaga_id?), motivoTexto, periodoCarenciaDias
                     (snapshot de etiqueta), responsable, eppUtilizado (bool),
                     origenInsumo (STOCK_PROPIO|COMPRA_REGISTRADA|EXTERNO),
                     pedidoOrigenId? (FK opcional a Pedido)
Monitoreo            id, campana_id, plaga_id? (FK catálogo), tipo, hallazgoTexto,
                     incidenciaPct, severidad (BAJO|MEDIO|ALTO, DominioAgronomico.java:58),
                     areaAfectadaHa?, fotoUrl, accionTomada, fecha, registradoPor
Cosecha              id, campana_id, fecha, cantidadKg, calibre predominante,
                     calidadDestino (EXPORTACION|MERCADO_LOCAL|INDUSTRIA|DESCARTE),
                     brix? (mango), mermaKg?, jornaleros?, observaciones
```

### 3.2 Flujo riego según etapa (mango Kent)

La referencia sembrada ya lo exige en texto (`DataSeeder.java:150-161`):
brotación ⇒ riegos ligeros frecuentes; floración ⇒ suspender gradualmente
(estrés hídrico); cuajado ⇒ riego constante; desarrollo ⇒ tecnificado
regular; maduración ⇒ reducir humedad para subir °Brix.

Flujo proyectado: al registrar un riego, el sistema muestra la recomendación
de la etapa observada vigente y, si el riego contradice la recomendación
(ej. regar en plena inducción floral), pide confirmación con motivo —
**advierte, no bloquea** (puede haber helada, salinidad o planificación del canal).

### 3.3 Flujo aplicación de insumo

1. Se elige campaña activa → el sistema sugiere insumos del catálogo vinculados a la etapa/plaga (`producto_etapa`/`producto_plaga`, `ProductoQuimico.java:109-125`) con su dosis de etiqueta.
2. El productor/agronomo registra cantidad+unidad+vía reales; la dosis de etiqueta se copia como **snapshot** en el registro (si luego cambia el catálogo, el histórico no se reescribe).
3. Si `origenInsumo=STOCK_PROPIO` y existe stock controlado, la aplicación **puede** descontar stock en unidad base vía `StockService` (misma conversión KG/G/TM/L/ML/UNIDAD y `unidadesPorPresentacion` de `DominioAgronomico.java:27-49,130-137`). En MVP se recomienda *registrar sin descontar* y dejar el descuento como flag explícito.
4. Si `periodoCarenciaDias > 0`, la campaña queda con fecha segura de cosecha visible (`fecha + carencia`); cosechar antes ⇒ advertencia de nivel alto.

### 3.4 Flujo monitoreo (SENASA-aware, mango)

- Plagas del seed: antracnosis (ALTO), mosca de la fruta *Ceratitis capitata* (ALTO, crítica para exportación), trips (MEDIO), oídio (MEDIO), carencia de boro (BAJO) — `DataSeeder.java:183-192`.
- Monitoreo registra trampas/conteo para mosca (trampas/ha), incidencia % y síntomas/foto.
- Un monitoreo con severidad ALTA genera tarea visible "Revisar con agrónomo" en el resumen de campaña; no aplica ningún insumo automáticamente.

## 4. Pantallas o componentes clave

Ver `Front/01-ux-ui-experiencia-de-campo.md`: botones primarios "Registrar riego", "Registrar aplicación", "Monitorear", "Cosechar" siempre visibles en campaña activa; ficha de insumo con dosis de etiqueta al lado del campo de cantidad.

## 5. Reglas de negocio

| Código | Regla |
|---|---|
| BR-CAM09 | Ningún registro acepta fecha posterior a hoy sin confirmación explícita (error de tipeo vs. planificación). |
| BR-CAM10 | Cantidad y unidad son obligatorias y validadas con los catálogos cerrados de unidades (`DominioAgronomico.java:27-37`); categoría↔unidad incompatibles ⇒ 400 (reusa `validarCompatibilidadUnidad`, `DominioAgronomico.java:106-128`). |
| BR-CAM11 | La dosis aplicada nunca sobrescribe `dosisRecomendada` del catálogo (`ProductoQuimico.java:64-65`); se guarda snapshot con fecha. |
| BR-CAM12 | Aplicación sin campaña ACTIVA/EN_COSECHA ⇒ 409. En campaña CERRADA ⇒ 409 siempre. |
| BR-CAM13 | `origenInsumo=COMPRA_REGISTRADA` exige `pedidoOrigenId` de un pedido PAGADO del mismo productor; si no, el registro se guarda como `EXTERNO` con nota. Nunca se infiere la compra desde la aplicación ni viceversa. |
| BR-CAM14 | El periodo de carencia es snapshot del insumo al aplicar; si el insumo no declara carencia, el campo queda nulo y la UI lo muestra como "sin dato de etiqueta", no como "seguro". |
| BR-CAM15 | Riego en etapa `ESTRES_NECESARIO` (inducción floral) exige confirmación con motivo; riego en `MADURACION_COSECHA` también (afecta °Brix/calidad). |
| BR-CAM16 | Lámina mm/ha = volumenM3×1000 / (áreaHa×10000) cuando hay volumen y área; si falta un dato, se guarda el dato disponible y la lámina queda nula (no se inventa). |
| BR-CAM17 | Monitoreo con `severidad=ALTO` o mosca de la fruta con conteo > umbral configurado genera aviso al agrónomo responsable; el umbral es configurable por campaña, por defecto el del catálogo. |
| BR-CAM18 | Rendimiento de campaña = total cosechado kg / áreaHa de la parcela sembrada de la campaña; se muestra siempre con el área usada. |

## 6. Endpoints proyectados

| Método | Ruta | Uso |
|---|---|---|
| POST/GET | `/api/campo/campanas/{id}/fenologia` | Etapa observada y línea de tiempo |
| POST/GET | `/api/campo/campanas/{id}/riegos` | Registrar/listar riegos |
| POST/GET | `/api/campo/campanas/{id}/aplicaciones` | Aplicaciones de insumo |
| POST/GET | `/api/campo/campanas/{id}/monitoreos` | Monitoreo de plagas/carencias |
| POST/GET | `/api/campo/campanas/{id}/cosechas` | Cosecha y rendimiento |

Permisos: mismo criterio BR-CAM02. Toda escritura nueva exige
`campana_id` válido; el frontend nunca envía productor_id (lo resuelve el token).

## 7. Criterios de aceptación

- [ ] Registrar riego en floración de Kent pide motivo; registrarlo con motivo lo guarda y se ve en la línea de tiempo.
- [ ] Aplicar "Nitrato de potasio" guarda snapshot de dosis de etiqueta ("5 kg/ha por aplicación", seed) distinto del campo cantidad aplicada.
- [ ] Aplicar con unidad incompatible con la categoría devuelve 400 con el mensaje del dominio (`DominioAgronomico`).
- [ ] Cosechar dentro del periodo de carencia muestra advertencia bloqueante visual (no se impide el registro, sí queda trazado quién cosechó).
- [ ] Una campaña CERRADA rechaza cualquier registro nuevo con 409.
- [ ] El resumen de campaña muestra: riego total (m³ y mm/ha), aplicaciones por insumo, último monitoreo por plaga y rendimiento parcial.
