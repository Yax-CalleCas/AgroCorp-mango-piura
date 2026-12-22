# AgroCorp Piura — Frontend

Cliente Angular 22 (standalone, Signals) para la API Spring Boot de
`../agricultura`. Interfaz corporativa de insumos agrícolas, fichas técnicas y
asesoría agronómica para productores de la costa norte del Perú.

## Requisitos

- Node 20+ (probado con 24)
- Backend corriendo en `http://localhost:8081`

## Arranque

```bash
npm install
npm start          # http://localhost:4200
npm run build      # bundle de producción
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
│  ├─ config/environment.ts     URL de la API y claves de localStorage
│  ├─ models/api.models.ts      Contratos espejo de los DTOs de Spring Boot
│  ├─ services/                 Auth, catálogo, pedidos, chat, carrito, admin
│  ├─ interceptors/             JWT, manejo de errores y logging
│  └─ guards/                   authGuard, roleGuard, guestGuard
├─ shared/
│  ├─ pipes/                    Moneda PEN, fechas y estados
│  └─ ui/                       Primitivas de diseño y hosts globales
├─ layout/                      Navbar, footer, shell y layout de admin
└─ features/                    Vistas lazy
   ├─ home/                     Landing corporativa
   ├─ variedades/               Grid + ficha fenológica
   ├─ insumos/                  Catálogo con filtros + ficha imprimible
   ├─ asesoramiento/            Ciclo fenológico y riesgos
   ├─ chat/                     Consola del asesor IA
   ├─ auth/                     Login y registro
   ├─ pedidos/                  Carrito, checkout e historial
   ├─ perfil/                   Datos, pedidos y reseñas
   └─ admin/                    Dashboard y gestión del sistema
```

## Cuentas de acceso

No hay contraseñas fijas en el repositorio. En producción el administrador crea
las cuentas desde **Panel → Usuarios → Nuevo usuario**. En desarrollo local las
cuentas demo solo se crean si se define `DEMO_PASSWORD` (ver README del backend).

> Si un usuario nace como CLIENTE desde el registro público, un administrador
> puede cambiarle el rol desde el panel; también puede ejecutar
> `UPDATE usuarios SET rol_id = (SELECT id FROM roles WHERE nombre='ADMIN') WHERE email='...';`

## Restricciones respetadas

- **Backend intacto.** No se modifican endpoints, DTOs ni reglas de cálculo.
- **Cero datos simulados.** Toda cifra, imagen y estado proviene de la API.
  Los esqueletos solo representan estados de carga.
- **Contratos intactos.** `api.models.ts` y los servicios conservan los nombres
  de campo y firmas originales.
- **Formularios.** Validación reactiva, mensajes inline, spinner en botón y
  bloqueo de doble envío (`if (this.cargando()) return;`).
- **Accesibilidad.** Foco visible, `aria-label` en controles de icono, diálogos
  `role="dialog"` / `alertdialog`, soporte de `prefers-reduced-motion`.

## Flujo verificado end-to-end

Registro → login → catálogo → carrito → pedido (con IGV) → pago → chat con
dosis desde BD.
