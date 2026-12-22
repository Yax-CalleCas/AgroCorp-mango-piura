# AgroCorp Piura — Frontend

Cliente Angular 22 (standalone, Signals) para la API Spring Boot de
`../agricultura`. Interfaz corporativa de insumos agrícolas, fichas técnicas,
checkout, pagos y panel de administración por roles para productores de la
costa norte del Perú.

## Requisitos

- Node 20+ (probado con 24)
- Backend corriendo en `http://localhost:8081` (en producción, la URL de
  `core/config/environment.prod.ts`)

## Arranque

```bash
npm install
npm start          # http://localhost:4200
npm run build      # bundle de producción → dist/frontend/browser
```

## Sistema de diseño

| Token | Uso |
|---|---|
| `brand-50…975` | Escala esmeralda de marca (acciones, acentos, superficies oscuras) |
| `ink-50…950` | Neutros fríos para texto, bordes y fondos |
| `sand-50…300` | Superficies cálidas para secciones alternas |
| `warn / danger / gold` | Estados, alertas y valoraciones |
| `font-display` (Sora) | Títulos y cifras editoriales |
| `font-sans` (Inter) | Texto de interfaz |

Primitivas reutilizables en `src/app/shared/ui`:

- `app-icon` — set de iconos de línea embebido (sin dependencias externas).
- `app-imagen` — carga diferida, esqueleto, prioridad LCP y respaldo visual.
- `app-modal` — modal accesible (Escape, foco, bloqueo de scroll).
- `app-subir-imagen` — subida de imagen o PDF con vista previa y límite de 5 MB.
- `app-confirm-host` + `ConfirmService` — confirmaciones asíncronas con
  `await`, en lugar de `window.confirm`.
- `app-toast-host` — notificaciones flotantes con barra de progreso.
- `app-page-head`, `app-empty-state`, `app-spinner`, `app-rating-bar`.

Utilidades CSS en `src/styles.css`: `.card`, `.btn-primary`, `.field`,
`.badge-*`, `.data-table`, `.skeleton`, `.glass`, `.tooltip`.

## Estructura

```
src/app/
├─ core/
│  ├─ config/environment.ts     URL de la API
│  ├─ models/api.models.ts      Contratos espejo de los DTOs de Spring Boot
│  ├─ services/                 Auth, catálogo, pedidos, pagos, carrito, admin
│  ├─ interceptors/             JWT, manejo de errores y logging
│  └─ guards/                   authGuard, roleGuard, guestGuard, adminInicioGuard
├─ shared/
│  ├─ pipes/                    Moneda PEN, fechas, estados y motivos de rechazo
│  └─ ui/                       Primitivas de diseño y hosts globales
├─ layout/                      Navbar, footer, shell y layout de admin
└─ features/                    Vistas lazy
   ├─ home/                     Landing corporativa
   ├─ variedades/               Grid + ficha fenológica
   ├─ insumos/                  Catálogo con filtros + ficha imprimible
   ├─ asesoramiento/            Ciclo fenológico y riesgos
   ├─ chat/                     Consola del asesor IA
   ├─ auth/                     Login (401/429 con countdown) y registro
   ├─ pedidos/                  Carrito/checkout N10 e historial de pagos
   ├─ perfil/                   Datos, pedidos y reseñas
   └─ admin/                    Panel por roles: dashboard, catálogo, pagos,
                                caja, pedidos, usuarios y calificaciones
```

## Roles y panel de administración

El panel `/admin` es accesible para `ADMIN`, `AGRONOMO` y `CAJERO`; cada ruta
exige su rol y el backend lo vuelve a validar. `adminInicioGuard` redirige a
cada rol a su inicio (`ADMIN → /admin`, `AGRONOMO → /admin/insumos`,
`CAJERO → /admin/caja`).

| Rol | Rutas / acciones |
|---|---|
| `ADMIN` | Dashboard, insumos, variedades, etapas, plagas, caja, pagos, pedidos, usuarios, calificaciones |
| `AGRONOMO` | Insumos, variedades, etapas y plagas. En insumos edita datos técnicos, regulatorios y documentos; precio, stock y presentaciones quedan en solo lectura (el backend rechaza cambios con 403 `SIN_PERMISOS`). |
| `CAJERO` | `/admin/caja`: cola de pagos `PAGO_EN_TIENDA` pendientes y confirmación del cobro. No ve transferencias ni puede aprobarlas/rechazarlas. |
| `CLIENTE` | Sitio público, carrito/checkout, Mis pedidos, perfil y chat. |

Flujos implementados:

- **Checkout (N10)**: modo de entrega `RECOJO` o `ENVIO` (con dirección
  obligatoria de hasta 255 caracteres), comprobante `BOLETA` (DNI de 8 dígitos)
  o `FACTURA` (RUC de 11 dígitos + razón social hasta 200 caracteres). El
  servidor calcula subtotal sin IGV, IGV 18 %, costo de envío y total. El
  catálogo, detalle y carrito rotulan `+ IGV`; el resumen muestra
  `Subtotal (sin IGV)`, `IGV (18 %)`, envío y total.
- **Métodos de pago (S1/C4)**: `GET /api/pagos/metodos` informa
  `transferenciaQrDisponible`. Si es `false`, la UI oculta/deshabilita la
  transferencia QR, muestra un aviso y ofrece `PAGO_EN_TIENDA`; si el backend
  responde 409 `TRANSFERENCIA_QR_NO_DISPONIBLE`, también se degrada a caja.
  Nunca se muestra "Pagado" hasta que el backend devuelve `COMPLETADO`.
- **Conciliación (ADMIN)**: `/admin/pagos` lista pagos por estado, muestra
  detalle y eventos, permite aprobar (monto recibido, código de operación y
  observación) o rechazar (motivo y observación) pagos en revisión.
- **Caja (ADMIN/CAJERO)**: `/admin/caja` consume
  `GET /api/admin/pagos/caja/pendientes`, muestra entrega y comprobante, y
  confirma el cobro en `POST /api/admin/pagos/pedidos/{pedidoId}/tienda/confirmar`.
- **Carrito por usuario (F3)**: la clave de `localStorage` es por usuario
  (`agrocorp_carrito_<userId>` / `agrocorp_carrito_anon`), se vacía al cerrar
  sesión y se reconcilia con el catálogo vigente al entrar al checkout
  (precios, stock y productos retirados).
- **Catálogo técnico (Bloque 4)**: campos ingrediente activo, registro SENASA,
  categoría tóxica, periodo de carencia (0–365 días), tipo de aplicación y URLs
  de ficha técnica/hoja de seguridad. Filtro por `tipoAplicacion` y enlaces de
  descarga de documentos en el detalle.
- **Subidas (R3/R4)**: `POST /api/imagenes/{carpeta}` con carpetas `etapas`,
  `productos`, `variedades`, `plagas` y `documentos`. Las imágenes aceptan JPG,
  PNG, WEBP o GIF (máx. 5 MB); solo `documentos` acepta PDF. No se acepta SVG
  desde el panel. El backend valida por magic bytes y guarda en base de datos.

## Cuentas de acceso

No hay contraseñas fijas en el repositorio. En producción (`APP_SEED_ENABLED=false`)
el administrador crea las cuentas desde **Panel → Usuarios → Nuevo usuario**.
En desarrollo local las cuentas demo solo se crean si se define
`DEMO_PASSWORD` (mínimo 12 caracteres; ver README del backend).

> Si un usuario nace como CLIENTE desde el registro público, un administrador
> puede cambiarle el rol desde el panel.

## Restricciones y criterios

- **Contratos alineados con el backend.** `api.models.ts` y los servicios
  reflejan los DTOs y endpoints actuales de Spring Boot; los cambios de reglas
  de negocio se aplican en el servidor y la UI solo los presenta.
- **Cero datos simulados.** Toda cifra, imagen y estado proviene de la API.
  Los esqueletos solo representan estados de carga.
- **Autorización en UI y backend.** Los guards y el menú filtran por rol, pero
  el backend es la última autoridad; las rutas y acciones no autorizadas
  devuelven 403.
- **Formularios.** Validación reactiva, mensajes inline, spinner en botón y
  bloqueo de doble envío.
- **Accesibilidad.** Foco visible, `aria-label` en controles de icono, diálogos
  `role="dialog"` / `alertdialog`, soporte de `prefers-reduced-motion`.

## Verificación

`npm run build` finalizó correctamente el 2026-12-22 con Angular 22.3.4
(bundle inicial de ~426 kB sin comprimir) y `npm audit` quedó en 0
vulnerabilidades. No hay una suite de pruebas unitarias de frontend ejecutada en
esa iteración.

Pantallas de cuentas bloqueadas (`/admin/bloqueados`) y monitoreo DLQ
(`/admin/dlq`) implementadas para ADMIN. Pendientes explícitos de UI: páginas
legales/RUC visible (requieren textos y datos reales del titular) y fotos
propias de productos.
