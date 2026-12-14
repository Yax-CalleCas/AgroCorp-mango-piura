# Contenido y estructura del Home — definición

> Documento de trabajo previo a la implementación. Define **qué** debe comunicar
> el inicio de AgroCorp Piura, con qué datos y con qué fuente. El diseño visual
> ya existe (`home.page.html` / `home.page.css`); aquí se decide el contenido.

## 1. Fuente analizada

**Manual de manejo agronómico de plantaciones del mango peruano**
(enfoque en la variedad **Kent**; elaborado con empresas exportadoras asociadas a APEM).

Contenido del documento (24 páginas):

1. Introducción: origen, características, variedades y zonas productoras.
2. Glosario agronómico.
3. Buenas prácticas por etapa fenológica:
   término de cosecha, crecimiento vegetativo, prefloración,
   floración y cuajado, crecimiento/maduración del fruto y cosecha.
4. Calendario de labores culturales.
5. Prevención y control fitosanitario (enfermedades y plagas).
6. Recomendación final y colaboradores.

Datos verificables que pueden citarse en el home:

| Tema | Dato del manual |
|---|---|
| Temporada nacional | Noviembre – marzo |
| Zonas Piura | San Lorenzo–Tambogrande, Chulucanas, Sullana |
| Riego | Cada 7 a 10 días (referencial) |
| Plantas de 1–3 años | Riego cada 3 a 7 días según suelo |
| Agoste / estrés hídrico | Inicia desde la semana 8 del primer brote; dura 4–8 semanas hasta ver ~60 % de yema floral |
| Inducción floral | Posterior a la maduración de yemas; inductores evaluados por un técnico |
| Floración | Reinicio del riego con más de 60 % de primordium floral |
| Cosecha | 4 días después del riego |
| Madurez | 10 % Brix mercado nacional; 7–8 % EE. UU.; 6,5–7,5 % Europa; color 2–3 (cartilla APEM) |
| Sanidad | 85 % de medidas preventivas / 15 % curativas |
| Thrips | 1–5 bajo; 6–10 tolera; más de 10 iniciar control |
| Variedades | Rojas: Kent, Haden, Tommy Atkins. Amarillas: Ataulfo, Edward. Verde: Keitt |

> El manual es **referencial**: las dosis dependen del análisis de suelo/foliar
> y deben validarse con un ingeniero agrónomo y la lista SENASA.

## 2. Principios de contenido del home

1. **Agronomía primero, tienda después.** El home explica el manejo de la
   campaña; el catálogo y el carrito son la consecuencia, no el mensaje central.
2. **Todo dato técnico con fuente.** Cada bloque que use cifras muestra
   "Fuente: Manual de manejo agronómico del mango peruano".
3. **Enfoque Kent, sin ocultar las demás variedades.** El calendario y las
   labores se presentan como guía Kent; Kent, Edward y Haden son las variedades
   del catálogo real.
4. **No publicar dosis ni recetas de agroquímicos en el home.** Solo labores,
   criterios y umbrales generales; la dosis se ve en la ficha del producto y la
   asesoría.
5. **Datos reales del backend.** Variedades, etapas, plagas e insumos salen de
   la API; no se inventan cifras ni stock.
6. **Estado vacío honesto.** Si la API no responde, se muestra el mensaje de
   carga/actualización, nunca contenido ficticio.

## 3. Estructura propuesta del home (orden final)

### 1. Hero de campaña
- **Titular:** "Cuidamos tu mango, campaña tras campaña."
- **Texto:** insumos, manejo por etapa y asesoría para decidir con criterio.
- **Etiqueta de temporada:** "Campaña noviembre – marzo · Costa norte".
- **CTA:** "Explorar insumos" + "Conocer variedades".
- **Prueba:** foto real de una variedad del backend + fichas con fuente.
- **Datos:** `variedades`, `imagenPerfil`.

### 2. Banda de confianza agronómica
Reemplaza los cuatro pilares genéricos de tienda por criterios del manual:
- 85 % prevención / 15 % control.
- Riego cada 7–10 días.
- Agoste 4–8 semanas.
- Cosecha 4 días después del riego.
- **Nota:** "Guía referencial Kent · Manual APEM".

### 3. "Tu campaña, etapa por etapa" (bloque principal, nuevo)
Línea de tiempo con las 5 etapas del backend para Kent:
Brotación → Floración → Cuajado → Desarrollo → Maduración y cosecha.
Para cada etapa:
- Rango de meses según el calendario del manual.
- Qué ocurre en la planta (1–2 líneas).
- 2–3 labores clave del manual (poda, fertilización, riego/agoste,
  inducción, horquetas/zunchos, empapelado/descole, cosecha).
- CTA "Ver manejo" → `/asesoramiento`.
- CTA "Insumos de la etapa" → `/insumos` (filtrado por etapa cuando el
  catálogo lo permita).
- **Datos:** `EtapaFenologica` del backend + mapa de calendario/labores del
  manual en configuración del frontend.

### 4. Insumos para la fase
- 4 productos de `soloConStock=true`.
- Filtro visual por `faseFisiologica`: "Energía y balance" / "Estrés necesario".
- **Datos:** `ProductoQuimico` (sin dosis inventadas).

### 5. Sanidad del cultivo (nuevo)
- Tarjetas de las plagas/enfermedades disponibles en `/api/plagas`: nombre,
  tipo, nivel de riesgo y síntoma en una línea.
- Destacados del manual: antracnosis, oídio, mosca de la fruta y trips.
- Callout: "85 % de las medidas deben ser preventivas".
- CTA "Consultar con un agrónomo" → `/asesoramiento`.
- **No mostrar** venenos, mezclas ni dosis.

### 6. Variedades de mango
- Galería editorial con las variedades reales (Kent, Edward, Haden).
- Contexto del manual: rojas (Kent, Haden, Tommy Atkins), amarillas
  (Ataulfo, Edward), verde (Keitt).
- CTA "Ver fichas" → `/variedades`.

### 7. Criterios técnicos que aplicamos
Bloque corto de datos duros con cita:
- Riego 7–10 días · agoste 4–8 semanas · cosecha 4 días tras riego.
- Madurez por Brix según mercado y color 2–3 APEM.
- Enlace "Ver fuente" (nota metodológica).

### 8. Cobertura en Piura
- Zonas alineadas al manual: **San Lorenzo–Tambogrande, Chulucanas,
  Sullana** (más Medio/Bajo Piura si se confirma cobertura comercial).
- CTA "Hablar con un agrónomo".

### 9. Llamado final
- Crear cuenta / WhatsApp / solicitar asesoría.
- Recordatorio de que la recomendación final la da un ingeniero agrónomo.

### 10. Nota de fuente y responsabilidad
Texto discreto al pie del contenido agronómico:
> "Contenido referencial basado en el Manual de manejo agronómico de
> plantaciones del mango peruano (variedad Kent). Ajusta dosis y tratamientos
> con un ingeniero agrónomo y la lista SENASA."

## 4. Contenido del manual que NO va en el home

- Procedimiento completo de muestreo de suelo y foliar (va a asesoría/fichas).
- Tipos de poda en detalle (va a la ficha de etapa).
- Recetas y dosis de fertilizantes, fungicidas o caldo sulfocálcico.
- Manejo químico de cada enfermedad/plaga (va a `/asesoramiento`).
- Tablas de número de muestras y calendario semanal completo.

El home resume; las páginas internas desarrollan.

## 5. Brechas entre el manual y los datos actuales

| Elemento | Estado actual | Acción propuesta |
|---|---|---|
| Etapas Kent | 5 etapas en backend | Usarlas; el calendario del manual se mapea a ellas |
| Meses por etapa | No existen en `EtapaFenologica` | Mapa estático documentado en el frontend (con cita) o campos nuevos en API |
| Labores por etapa | No existen como campo | Texto de apoyo en configuración del home |
| Plagas del manual | Backend tiene antracnosis, oídio, mosca y trips | Añadir queresas, ácaros/arañitas, manchado de fruto, pudrición peduncular y muerte regresiva si se desea completar |
| Zonas | `site.config.ts`: San Lorenzo, Chira–Sullana, Medio Piura, Bajo Piura | Alinear nombres con el manual y confirmar cobertura real |
| Fuente | No visible en el home | Añadir etiqueta "Fuente" en los bloques técnicos |

## 6. Criterios de aceptación

- [x] El home comunica el manejo por etapa, no solo la venta de insumos.
- [x] Cada cifra técnica tiene su fuente visible o enlazada.
- [x] No hay dosis, mezclas ni recomendaciones de agroquímicos en el home.
- [x] Los datos de variedades, etapas, plagas e insumos vienen del backend.
- [x] Funciona con API caída mostrando estados de carga/vacío honestos.
- [x] Responsive y accesible (teclado, foco, contraste, `prefers-reduced-motion`).
- [x] No se rompe el diseño editorial ya implementado.

## 7. Decisiones tomadas

1. Se implementaron las secciones "Etapa por etapa" y "Sanidad del cultivo", además de la banda de criterios y el bloque de criterios técnicos con fuente.
2. El calendario referencial vive en `GUIA_ETAPAS` dentro de `home.page.ts`; queda pendiente moverlo a la API si se quiere editar sin desplegar el frontend.
3. Se mantiene la cobertura comercial de `site.config.ts` y se citan las zonas productoras del manual como referencia, a la espera de confirmar la cobertura real.
4. Queda pendiente completar en el backend las plagas y enfermedades del manual que aún no están registradas (queresas, ácaros, pudrición peduncular, muerte regresiva).
