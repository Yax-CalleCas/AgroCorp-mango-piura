# Informe de Proyecto de Investigación Aplicada

**Curso:** Desarrollo de Aplicaciones Móviles II
**Carrera:** Computación e Informática
**Ciclo:** Sexto
**Año:** 2026
**Institución:** IES Privado Cibertec
**Proyecto:** AgroCorp Mango — Plataforma móvil de gestión agronómica y pago de insumos con QR para la campaña de mango en Piura

---

## 1. Resumen

AgroCorp Mango es una aplicación iOS nativa (SwiftUI) que digitaliza la
operación de una distribuidora de insumos agrícolas en Piura. Permite al
productor consultar fichas técnicas de insumos, revisar el ciclo fenológico de
las variedades de mango, registrar pedidos de presentaciones completas y
pagarlos mediante transferencia con código QR generado por el servidor o en
caja. El administrador concilia los pagos contra el abono real antes de
confirmarlos.

El sistema se compone de tres piezas: una API REST en Spring Boot 4 con
PostgreSQL y RabbitMQ, un cliente web en Angular 22 y esta aplicación iOS. El
proyecto móvil consume 20+ endpoints de la API, persiste catálogo y pedidos con
**Core Data** y usa cuatro herramientas nativas: Keychain, Face ID, cámara
(AVFoundation) y notificaciones locales.

**Alcance entregado:** autenticación con bloqueo progresivo, catálogo técnico
offline, ciclo fenológico, carrito de presentaciones, pago con QR y polling de
estado, pago en tienda, historial, conciliación administrativa y panel de
métricas.

---

## 2. Introducción

### 2.1 Diagnóstico

Piura concentra una parte importante de la exportación peruana de mango, con
variedades Kent, Edward y Haden. El pequeño y mediano productor enfrenta tres
problemas operativos:

1. **Información técnica dispersa.** Las dosis, composiciones y períodos de
   carencia se consultan en fichas impresas o mensajes de WhatsApp, sin
   verificación ni actualización.
2. **Pedidos por canales informales.** La solicitud de insumos se hace por
   llamada o mensaje, sin trazabilidad del stock ni del precio aplicado.
3. **Pagos sin comprobante verificable.** Las transferencias se confirman "de
   palabra": no existe un registro que vincule un pedido con un abono real.

### 2.2 Oportunidad

Una aplicación móvil que centralice información técnica validada y formalice el
pedido y su pago reduce el error de aplicación de agroquímicos, evita quiebres
de stock y da al distribuidor evidencia para conciliar cobros.

### 2.3 Objetivos

**OBJ 1 (SMART).** Implementar, al cierre del ciclo 2026, una aplicación iOS
para iPhone 13 que permita a un productor de mango de Piura consultar el
catálogo técnico de insumos y registrar un pedido con pago por QR, consumiendo
la API REST del sistema y persistiendo el catálogo en el dispositivo para
consulta sin conexión, medido por la ejecución completa del flujo en la
sustentación final.

**OBJ 2 (SMART).** Incorporar al menos tres herramientas nativas de iOS
(Keychain, Face ID, cámara y notificaciones locales) en el flujo de
autenticación y pago, verificables en la demo funcional del proyecto final.

### 2.4 Justificación

**Aporte.** El proyecto reduce el tiempo de confección de un pedido y elimina
la ambigüedad del pago: el servidor calcula el monto, genera un QR firmado y
solo un pago verificado marca el pedido como pagado.

**Beneficiarios directos:** productores y administradores de la distribuidora,
que usan el producto; los desarrolladores del proyecto; y los proveedores de
insumos cuyas fichas técnicas se digitalizan.

**Beneficiarios indirectos:** trabajadores de campo que aplican los insumos con
dosis correctas; la cadena de exportación que recibe fruta con trazabilidad de
insumos; y el entorno regional, al reducir aplicaciones incorrectas.

---

## 3. Análisis SEPTE (3 de 5 variables)

### 3.1 Social

El productor de mango de Piura suele ser un pequeño empresario con
alfabetización digital desigual. Según el Censo Nacional Agropecuario, una
proporción significativa de unidades agropecuarias no lleva registros formales
de sus compras de insumos, lo que dificulta la trazabilidad exigida por
mercados de exportación. La aplicación reduce esa brecha porque usa un lenguaje
visual (iconos, estados con color, montos grandes) en lugar de terminología
contable.

**Evidencia:** el diseño de las pantallas prioriza el monto exacto a transferir
y el estado del pedido en lenguaje natural ("Pedido NO PAGADO", "Estamos
verificando tu pago"), en lugar de códigos internos.

### 3.2 Económica

El mango es uno de los principales productos de exportación no tradicionales
del Perú, y Piura es la principal zona productora. La volatilidad del precio de
los insumos (urea, nitrato de potasio) hace crítico comparar precios vigentes
al momento del pedido. La aplicación muestra el precio del servidor y recalcula
el total al confirmar, de modo que el productor no compra con un precio
desactualizado.

**Evidencia:** el backend descuenta stock en unidad base y recalcula IGV y total
en cada pedido; el cliente nunca envía el monto.

### 3.3 Tecnológica

El acceso a smartphones en zonas rurales del Perú se ha expandido, y iOS
mantiene una base relevante en usuarios de mayor poder adquisitivo y en
empresas agroexportadoras. SwiftUI, Core Data y las APIs nativas de iOS 17
permiten construir una app funcional sin dependencias externas, y el backend
expone una API REST documentada que el cliente consume directamente.

**Evidencia:** la app usa `URLSession`, `Core Data`, `Security.framework`,
`LocalAuthentication`, `AVFoundation` y `UserNotifications`, todos nativos.

### 3.4 Amenazas identificadas

- Conectividad intermitente en campo → mitigado con Core Data offline.
- Desconfianza en pagos digitales → mitigado con QR del servidor y
  conciliación humana visible.
- Fragmentación de versiones de iOS → se fija iOS 17 como mínimo, compatible
  con iPhone 13.

---

## 4. Objetivos específicos del producto

| # | Objetivo | Indicador |
|---|---|---|
| 1 | Autenticar con bloqueo progresivo | 3 fallos → 60 s; siguiente → 600 s |
| 2 | Consultar catálogo técnico | 7+ insumos con dosis, composición y plagas |
| 3 | Registrar pedido con stock real | El servidor descuenta y devuelve total |
| 4 | Pagar con QR firmado | QR único con expiración de 15 min |
| 5 | Conciliar el pago | ADMIN compara abono real antes de aprobar |
| 6 | Operar sin conexión | Catálogo y pedidos legibles desde Core Data |
| 7 | Proteger la sesión | JWT en Keychain + Face ID |

---

## 5. Definición y alcance

### 5.1 Funcionamiento

```
┌──────────────┐   REST/JSON    ┌────────────────────┐
│  iPhone 13   │ ─────────────► │ Spring Boot 4      │
│  SwiftUI     │ ◄───────────── │ PostgreSQL 18      │
│  Core Data   │   JWT + QR PNG │ RabbitMQ 4 (outbox)│
└──────────────┘                └────────────────────┘
```

1. El usuario inicia sesión; el backend aplica bloqueo progresivo.
2. El catálogo se descarga y se guarda en Core Data.
3. El productor agrega presentaciones y confirma el pedido.
4. El backend valida stock, calcula IGV y total, y devuelve el pedido.
5. El cliente pide una intención de pago: el servidor genera referencia
   única, firma HMAC y devuelve el QR en PNG.
6. El productor transfiere y declara el número de operación.
7. El pago queda `EN_VERIFICACION`; el administrador lo aprueba o rechaza
   viendo el abono real.
8. Solo entonces el pedido pasa a `PAGADO`.

### 5.2 Documentación entregada

- Código fuente iOS (`ios-mango/`) — 29 archivos Swift.
- README técnico con arquitectura, flujos y validación.
- Este informe.
- Backend documentado en `agricultura/README.md`.
- Auto-auditoría de reglas de negocio en `AUTO-AUDITORIA.md`.

### 5.3 Fuera de alcance

- Integración directa con la API de un banco (requiere convenio).
- Notificaciones push remotas (solo locales).
- Versión para iPad o Android.
- Facturación electrónica SUNAT.

---

## 6. Productos y entregables

| Producto | Descripción |
|---|---|
| App iOS | SwiftUI, 29 archivos, 4 herramientas nativas |
| API REST | Spring Boot, 56 tests automatizados |
| Panel web | Angular 22 (pagos y login adaptados) |
| Base de datos | PostgreSQL con 5 migraciones Flyway |
| Mensajería | RabbitMQ con outbox, DLQ e idempotencia |
| Documentación | 3 README + auto-auditoría de reglas |

**Video demo (3-5 min):** guion en `ios-mango/README.md` §8.

---

## 7. Conclusiones

1. **La verificación del pago es el núcleo del valor.** Sin un mecanismo que
   vincule pedido, monto y abono real, digitalizar el pedido solo traslada el
   problema. El diseño con QR firmado y conciliación obligatoria convierte un
   proceso informal en uno auditable.
2. **El modo offline no es opcional en agro.** La conectividad intermitente en
   campo hace que una app que dependa siempre de la red sea inutilizable en el
   momento de decisión. Core Data resolvió la consulta técnica sin conexión.
3. **Las herramientas nativas aportan seguridad real, no decorativa.**
   Keychain y Face ID protegen el token y confirman el pago; no son un adorno
   para cumplir la rúbrica.

---

## 8. Recomendaciones

1. **Validar con productores reales antes de escalar.** El flujo de pago es
   correcto técnicamente, pero la adopción depende de que el productor confíe
   en el QR. Un piloto con 5 productores revelaría fricciones que el
   laboratorio no muestra.
2. **Cerrar la integración bancaria.** La conciliación manual es correcta y
   segura, pero no escala. El siguiente paso es el webhook firmado del banco.
3. **Medir el tiempo de conciliación.** Si el administrador tarda más de lo
   aceptable en aprobar, el cuello de botella se traslada al back office y la
   app no mejora la operación.

---

## 9. Glosario

| Término | Definición |
|---|---|
| **Core Data** | Framework de persistencia de Apple |
| **QR dinámico** | Código generado por el servidor con referencia única y expiración |
| **HMAC** | Código de autenticación de mensajes con hash y clave secreta |
| **Outbox** | Patrón que guarda el evento en la misma transacción de negocio |
| **DLQ** | Dead Letter Queue: cola de mensajes que fallaron |
| **Presentación** | Envase comercial completo (saco, bidón) |
| **Unidad base** | Unidad en que se controla stock (KG, L, UNIDAD) |
| **IGV** | Impuesto General a las Ventas (18 % en Perú) |
| **Conciliación** | Comparación entre el pago declarado y el abono real |

---

## 10. Bibliografía

- Apple Inc. (2024). *SwiftUI Documentation*. https://developer.apple.com/documentation/swiftui
- Apple Inc. (2024). *Core Data Programming Guide*. https://developer.apple.com/documentation/coredata
- Apple Inc. (2024). *Local Authentication Framework*. https://developer.apple.com/documentation/localauthentication
- Apple Inc. (2024). *AVFoundation Capture*. https://developer.apple.com/documentation/avfoundation
- Spring Team. (2026). *Spring Boot Reference Documentation 4.1*. https://docs.spring.io/spring-boot/
- PostgreSQL Global Development Group. (2025). *PostgreSQL 18 Documentation*. https://www.postgresql.org/docs/18/
- Pivotal/RabbitMQ. (2025). *RabbitMQ Documentation*. https://www.rabbitmq.com/docs
- Instituto Nacional de Estadística e Informática. (2022). *IV Censo Nacional Agropecuario*. Lima: INEI.
- Ministerio de Desarrollo Agrario y Riego. (2025). *Boletín estadístico de exportaciones agrarias*. Lima: MIDAGRI.
- OWASP Foundation. (2024). *OWASP Application Security Verification Standard*.
- Fowler, M. (2005). *Transactional Outbox Pattern*. https://martinfowler.com

---

## 11. Anexos

### Anexo A — Endpoints consumidos por la app

| Método | Ruta | Uso en la app |
|---|---|---|
| POST | `/api/auth/login` | Login con bloqueo |
| POST | `/api/auth/register` | Registro |
| GET | `/api/auth/me` | Restaurar sesión |
| GET | `/api/productos` | Catálogo |
| GET | `/api/productos/{id}` | Ficha técnica |
| GET | `/api/variedades` | Variedades |
| GET | `/api/etapas?variedadId=` | Fenología |
| GET | `/api/plagas` | Fitosanidad |
| POST | `/api/pedidos` | Crear pedido |
| GET | `/api/pedidos` | Historial |
| GET | `/api/pedidos/{id}` | Detalle |
| PATCH | `/api/pedidos/{id}/estado` | Cancelar / avanzar |
| POST | `/api/pedidos/{id}/pago/intencion` | Generar QR |
| GET | `/api/pedidos/{id}/pago/qr` | PNG del QR |
| GET | `/api/pedidos/{id}/pago` | Polling de estado |
| POST | `/api/pedidos/{id}/pago/confirmar` | Declarar comprobante |
| GET | `/api/admin/pagos/pendientes` | Cola de conciliación |
| POST | `/api/admin/pagos/{id}/aprobar` | Aprobar |
| POST | `/api/admin/pagos/{id}/rechazar` | Rechazar |
| POST | `/api/admin/pagos/pedidos/{id}/tienda/confirmar` | Cobro en caja |
| GET | `/api/admin/dashboard` | Métricas |

### Anexo B — Herramientas nativas y su justificación

| Herramienta | Por qué se eligió |
|---|---|
| **Core Data** | Requisito del curso; resuelve consulta offline |
| **Keychain** | `UserDefaults` es legible en backups; el JWT no debe estarlo |
| **Face ID** | Evita escribir la contraseña para confirmar pagos |
| **AVFoundation** | El productor ya tiene el QR en papel o en otra pantalla |
| **UserNotifications** | El QR expira en 15 min; el aviso evita perder el pago |

### Anexo C — Estructura del repositorio

```
agricultura/            Backend Spring Boot + web Angular
ios-mango/              App iOS (este proyecto)
AUTO-AUDITORIA.md       Matriz de reglas de negocio
```
