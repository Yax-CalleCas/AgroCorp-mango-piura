# MangoApp — Aplicación iOS (iPhone 13)

Aplicación nativa en **SwiftUI** que consume la API de AgroCorp Mango
(Spring Boot, `:8081`). Proyecto del curso **Desarrollo de Aplicaciones
Móviles II** — IES Cibertec, ciclo 2026.

---

## 1. Requisitos del curso y cómo se cumplen

| Requisito del informe | Estado | Dónde |
|---|---|---|
| **Consumo de servicios REST** | ✅ | `Core/Networking/APIClient.swift` consume 20+ endpoints reales |
| **Persistencia con Core Data** | ✅ | `Core/Persistence/` (5 entidades, caché offline, cola de operaciones) |
| **3+ herramientas nativas de iOS** | ✅ 4 | Keychain, Face ID, Cámara/AVFoundation, Notificaciones |
| **No usar APIs de exámenes ni iTunes** | ✅ | Solo la API propia del proyecto |
| **No es un carrito de compras** | ✅ | Es una plataforma de **gestión agronómica**: catálogo técnico, fitosanidad, fenología y abastecimiento de insumos |
| Informe con SEPTE, objetivos SMART, etc. | — | Ver `INFORME-PROYECTO.md` |

### Herramientas nativas implementadas (rúbrica: 3 mínimo)

| # | Herramienta | Framework | Archivo | Función |
|---|---|---|---|---|
| 1 | **Keychain** | `Security.framework` | `Core/Security/TokenStore.swift` | Guarda el JWT cifrado, nunca en UserDefaults |
| 2 | **Face ID / Touch ID** | `LocalAuthentication` | `Core/Security/BiometriaService.swift` | Protege la sesión y confirma pagos |
| 3 | **Cámara + QR** | `AVFoundation` | `Features/Pago/EscanerQRStore.swift` | Escanea el QR de pago generado por el servidor |
| 4 | **Notificaciones locales** | `UserNotifications` | `Core/Notifications/NotificacionService.swift` | Avisa expiración de QR y cambios de estado del pago |
| 5 | **Core Data** | `CoreData` | `Core/Persistence/` | Caché offline de catálogo y pedidos |

---

## 2. Cómo abrir y ejecutar

> ⚠️ **Xcode solo existe en macOS.** Este proyecto se generó y validó
> estructuralmente en Windows; la compilación final debe hacerse en un Mac.

### Opción A — Con XcodeGen (recomendado)

```bash
brew install xcodegen
cd ios-mango
xcodegen generate
open MangoApp.xcodeproj
```

`project.yml` ya declara los frameworks, el bundle id y el deployment target
(iOS 17, compatible con iPhone 13).

### Opción B — Manual

1. Xcode → *File → New → Project → iOS App* (SwiftUI, Swift).
2. Nombre: `MangoApp`, bundle id `pe.agrocorp.mango`.
3. Arrastra la carpeta `MangoApp/` al navegador del proyecto.
4. En *Build Settings* → *Info.plist File*: `MangoApp/Info.plist`.
5. Añade los frameworks: `CoreData`, `Security`, `LocalAuthentication`,
   `AVFoundation`, `UserNotifications`.

### Backend

```bash
cd ../agricultura
docker compose up -d
export JWT_SECRET="..."  PAYMENT_QR_SECRET="..."
./mvnw.cmd spring-boot:run
```

En el **simulador** `localhost:8081` funciona. En el **iPhone 13 físico**
cambia la URLs:

- `MangoApp/Info.plist` → `API_BASE_URL` → `http://<IP-DEL-MAC>:8081/api`
- Y arranca Spring con `server.address=0.0.0.0` para aceptar conexiones de la LAN.

El `Info.plist` ya permite HTTP local con `NSAllowsLocalNetworking`.

---

## 3. Arquitectura

```
MangoApp/
├── App/
│   ├── MangoApp.swift          @main, inyección de stores, RaizView
│   └── TabViews.swift          TabView cliente / TabView admin
├── Core/
│   ├── Config/AppConfig.swift  URL base, constantes
│   ├── Models/APIModels.swift  DTOs espejo del backend
│   ├── Networking/
│   │   ├── APIClient.swift     actor URLSession + JWT + correlationId
│   │   └── APIError.swift      ErrorResponseDto tipado
│   ├── Persistence/            Core Data: entidades + modelo programático
│   ├── Security/
│   │   ├── TokenStore.swift    Keychain
│   │   └── BiometriaService.swift
│   ├── Notifications/          UserNotifications
│   ├── Services/
│   │   ├── CatalogoStore.swift @Observable, offline-first
│   │   ├── CarritoStore.swift  presentaciones enteras
│   │   └── PedidoStore.swift   pedidos + pagos + conciliación
│   └── Session/SesionStore.swift  estado de autenticación
├── Features/
│   ├── Auth/                   Login (con countdown de bloqueo), Registro
│   ├── Inicio/                 Home, variedades, etapas fenológicas
│   ├── Catalogo/               Catálogo, ficha técnica
│   ├── Carrito/                Checkout
│   ├── Pago/                   PagoView (QR), EscanerQR
│   ├── Pedidos/                Historial y detalle
│   ├── Admin/                  Dashboard, Conciliación
│   └── Perfil/                 Cuenta y biometría
├── UI/Tema.swift               Design system
└── Resources/Assets.xcassets
```

**Patrón:** MVVM ligero con `@Observable` (Observation framework de iOS 17).
Los stores son `@MainActor` y se inyectan por `Environment`.

**Concurrencia:** `async/await`, `actor APIClient`, `Task` cancelables.
El polling del pago se detiene al cerrar la vista o al vencer el QR.

---

## 4. Flujos principales

### 4.1 Login con bloqueo progresivo

- 3 fallos → countdown de 60 s con el botón deshabilitado.
- Muestra `intentosRestantes` sin revelar si el correo existe.
- Lee `reintentarEnSegundos` y `nivel` del cuerpo 429 del backend.
- El token se guarda en Keychain.

### 4.2 Pedido

1. Catálogo → ficha técnica → agregar presentaciones.
2. Carrito muestra **estimación** (el servidor recalcula).
3. `POST /pedidos` → el backend descuenta stock y devuelve el total real.
4. Se refresca el stock local.

### 4.3 Pago

```
Pedido PENDIENTE
   ↓ elegir modalidad
┌─────────────────────┬──────────────────────┐
│ TRANSFERENCIA_QR    │ PAGO_EN_TIENDA       │
│ POST /intencion     │ POST /intencion      │
│ ← QR + montoEsperado│ ← instrucciones      │
│ countdown 15 min    │ pedido sigue NO PAGADO│
│ declarar comprobante│ caja confirma        │
│ → EN_VERIFICACION   │ → COMPLETADO         │
│ polling 5 s         │                      │
└─────────────────────┴──────────────────────┘
```

- El monto **nunca** se calcula en el cliente para pagar.
- Si el backend responde 409 `MONTO_NO_COINCIDE`, se muestra el banner con
  esperado vs. declarado y la acción sugerida.
- `PAGO_EN_TIENDA` jamás muestra "Pagado".
- Face ID confirma antes de enviar el comprobante.

### 4.4 Conciliación (ADMIN/CAJERO)

1. Lista filtrable de pagos por estado.
2. Detalle con monto esperado y campo de monto **realmente recibido**.
3. Aviso explícito: *"No apruebes sin comprobar el depósito"*.
4. Si el monto no coincide, el backend rechaza con 409 y la UI lo explica.
5. Rechazo con motivo (monto, no verificable, código duplicado).

---

## 5. Manejo offline (Core Data)

| Dato | Comportamiento |
|---|---|
| Catálogo | Se guarda tras cada carga; si falla la red se muestra el caché con aviso "Sin conexión" |
| Pedidos | Se cachean; el historial es legible sin red |
| Pagos | Solo lectura offline; **declarar un pago requiere red** |
| Operaciones | `OperacionPendienteEntity` queda preparada para reintentos |

Los datos se borran al cerrar sesión (`PersistenciaController.limpiarTodo()`).

---

## 6. Validación realizada

Al no disponer de Xcode en Windows, se incluye un verificador estructural:

```bash
node tools/verificar-sintaxis.js
```

Comprueba, en los 29 archivos Swift:

- Llaves, paréntesis y corchetes balanceados (ignorando comentarios y cadenas).
- Ausencia de `TODO` / `FIXME` / `NotImplementedError`.
- Declaración de tipo de nivel superior en cada archivo.

```
29 archivos Swift, 0 con problemas.
```

**Esto NO sustituye a `swiftc`.** Pendiente en macOS:

```bash
xcodebuild -scheme MangoApp -destination 'platform=iOS Simulator,name=iPhone 13' build
```

---

## 7. Limitaciones conocidas

| Limitación | Impacto | Solución |
|---|---|---|
| No compilado en Xcode | Puede haber errores de tipos no detectados | Abrir en Mac y compilar |
| `ModeloProgramatico` en lugar de `.xcdatamodeld` | Funciona, pero el editor visual de Xcode no lo muestra | Opcional: migrar al editor |
| Sin tests unitarios iOS | Rúbrica no los exige | Añadir XCTest si se desea |
| Sin App Icon | Xcode mostrará advertencia | Añadir un PNG 1024×1024 |
| Integración bancaria | Igual que el backend: conciliación manual | Ver README del backend |

---

## 8. Demo para la sustentación

1. Login con `cliente@agrocorp.com` y la contraseña del entorno (`DEMO_PASSWORD`).
2. Catálogo → buscar "Mancozeb" → ficha técnica (dosis, plagas que controla).
3. Agregar 2 presentaciones → confirmar pedido.
4. Elegir **Transferencia QR** → mostrar el QR y el countdown.
5. "Escanear con la cámara" → leer el QR.
6. Declarar monto incorrecto → **banner rojo con esperado vs. declarado**.
7. Declarar monto correcto → Face ID → **"En verificación"**.
8. Cerrar sesión → entrar como `admin@agrocorp.com`.
9. Conciliación → aprobar el pago → el pedido pasa a **PAGADO**.
10. Volver como cliente → pedido **Pagado**, dashboard suma la venta.

Puntos que demuestran la rúbrica:

- **REST**: todo el flujo son llamadas reales al backend.
- **Core Data**: modo avión → el catálogo y los pedidos siguen visibles.
- **Nativas**: Keychain (sesión persistente), Face ID (confirmar pago),
  cámara (QR), notificaciones (aviso de expiración).

---

## 9. Estructura de archivos

`project.yml` · `MangoApp/Info.plist` · `MangoApp/App/` (2) ·
`Core/` (14) · `Features/` (12) · `UI/` (1) · `Resources/` (4 JSON) ·
`tools/verificar-sintaxis.js`

**Total: 29 archivos Swift.**
