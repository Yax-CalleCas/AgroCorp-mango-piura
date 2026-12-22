# Pendientes de implementación — AgroCorp Mango

**Última actualización:** 2026-12-22
**Alcance:** todo lo que **no** está implementado o requiere datos/decisiones que no pueden inventarse en el repositorio.

> Este documento complementa [`AUTO-AUDITORIA.md`](AUTO-AUDITORIA.md) §9 y no repite lo ya corregido (H01–H32). Nada de lo listado aquí se simuló con datos falsos.

---

## 1. Bloqueado por datos reales del titular (no inventar)

| Pendiente | Qué falta | Dónde impacta |
|---|---|---|
| **Páginas legales (H21)** | Libro de reclamaciones, términos y condiciones, política de privacidad, aviso de chat con IA y datos del titular (RUC, razón social, domicilio). | Frontend (rutas/páginas), footer y checkout. |
| **RUC visible y comprobantes** | RUC real, razón social y serie/numeración para boleta y factura electrónica. Integración con SUNAT/OSE y generación de PDF/XML. | `PedidoServiceImpl`/comprobantes, panel admin y correo. |
| **Recuperación de contraseña real** | Proveedor de correo transaccional, plantilla y token de un solo uso. | `AuthService`, frontend de login. |
| **Datos del comercio para QR (H23)** | CCI, número de cuenta, titular y QR pagable por el banco (builder `MERCHANT_STATIC` o pasarela real). Sin ellos el QR sigue **deshabilitado** y solo funciona pago en tienda. | `application-prod.yaml`, `render.yaml`, `PagoProperties`, panel de pagos. |
| **Fotos propias de productos (H28)** | Fotografías reales de los insumos. Hoy se usa la ilustración genérica `agricultura/src/main/resources/static/img/productos/insumo-generico.svg`. | Catálogo, `DataSeeder` y `V2`. |
| **Correo real** | Cuenta/SMTP o proveedor (Resend, SES, etc.) y plantillas de confirmación, pago aprobado/rechazado y bloqueo de cuenta. | `EventosConsumer`, outbox y notificaciones. |
| **Reembolsos reales** | Pasarela o procedimiento contable para devolver el dinero; hoy solo se registra el estado `REEMBOLSADO`/nota manual. | `PagoServiceImpl`, panel admin. |

---

## 2. Producción y despliegue (manual, fuera del código)

- [ ] **Neon:** tomar respaldo y aplicar `V1__esquema_inicial.sql` y `V2__checks_integridad.sql` en ese orden.
- [ ] **Neon:** revisar duplicados en `pagos.codigo_operacion` (ignorando mayúsculas) antes de confiar en el índice único.
- [ ] **Neon:** ejecutar `ALTER TABLE ... VALIDATE CONSTRAINT ...` de los CHECK de `V2` cuando los datos históricos estén limpios.
- [ ] **Render:** verificar/rotar variables: `SPRING_PROFILES_ACTIVE=prod`, `DB_*` (host directo de Neon), `JWT_SECRET`, `PAYMENT_QR_SECRET`, `PAYMENT_WEBHOOK_SECRET`, `TZ=America/Lima`, `APP_SEED_ENABLED=false`, `CORS_ORIGINS`.
- [ ] **Render:** confirmar que no queden secretos de desarrollo ni cuentas demo activas.
- [ ] **Render (plan gratuito):** el servicio se suspende a los 15 minutos de inactividad y tiene arranque en frío. Requiere plan de pago o monitor externo; no se resuelve en código.
- [ ] **CI:** confirmar que el workflow `.github/workflows/ci.yml` corre en GitHub con Docker disponible (`mvn -B verify` + `npm ci && npm run build`).

---

## 3. Pruebas que faltan ejecutar

- [ ] **Testcontainers / integración:** ejecutar con Docker activo:
  ```bash
  cd agricultura
  ./mvnw.cmd clean verify
  ```
  Incluye `AgriculturaApplicationTests`, `PagoFlujoIntegrationTest`, `PagoCriticoIntegrationTest`, `AuthBloqueoIntegrationTest` y `MensajeriaIntegrationTest`. En este entorno solo se compilaron.
- [ ] **Migración `V2`:** probarla contra un PostgreSQL real (local o contenedor) y verificar idempotencia ejecutándola dos veces.
- [ ] **Frontend:** no existe suite de pruebas unitarias/E2E; se recomienda añadir pruebas de checkout, carrito con presentaciones y guards de rol.
- [ ] **Prueba manual a 375 px:** confirmar que el contacto flotante está oculto en `/carrito` y que el subtotal no queda tapado.
- [ ] **Prueba manual de registro (H15):** correo nuevo y correo existente deben mostrar el mismo mensaje neutro y redirigir al login.

---

## 4. Deuda técnica y endurecimiento opcional

| Tema | Detalle | Prioridad |
|---|---|---|
| **H31 — revocación de JWT / cookies httpOnly** | Hoy el token vive en `localStorage` y no hay lista de revocación. Evaluar cookies httpOnly + refresh tokens o `jti` con denylist. | Media |
| **Proxy de confianza (H14 residual)** | `ClientIpResolver` toma el último salto de `X-Forwarded-For`. Si se añaden proxies propios, documentar/limitar los saltos confiables por configuración. | Media |
| **H15 residual** | Una cuenta inexistente nunca llega a 429 (no hay fila que bloquear); su 401 siempre trae `intentosRestantes`. Documentado y aceptado. | Baja |
| **`intento_registro` inmutable** | `intento_login` tiene trigger que impide UPDATE/DELETE; `intento_registro` no lo tiene. Añadir trigger si se requiere auditoría estricta. | Baja |
| **CAPTCHA (BR-A11)** | Era opcional; no implementado. | Baja |
| **Portada WebP/AVIF (H26)** | Se dejó JPEG optimizado (1600×620, ~337 KB) por falta de herramienta en el entorno. Convertir a WebP/AVIF y actualizar `imagenPortada()`/`width`/`height`. | Baja |
| **Alertas de observabilidad** | Definir alertas para `DLQ > 0`, outbox en `FALLIDO`, tasa de pagos rechazados y stock bajo. | Media |
| **Integración bancaria real** | Sustituir `ManualReconciliationProvider` por el adaptador del banco/pasarela cuando existan credenciales y contrato. | Alta (cuando haya proveedor) |
| **Automatización contable** | Conci­liación de reembolsos y reportes de caja/ventas para contabilidad. | Media |

---

## 5. Checklist priorizado

1. [ ] Aplicar `V1` + `V2` en Neon con respaldo y revisar duplicados de `codigo_operacion`.
2. [ ] Configurar/rotar secretos y variables en Render.
3. [ ] Ejecutar `mvn clean verify` con Docker y dejar evidencia.
4. [ ] Publicar páginas legales, RUC y datos del comercio reales (desbloquea QR).
5. [ ] Conectar correo transaccional y fotos propias.
6. [ ] Evaluar H31 (cookies httpOnly/revocación) y pruebas de frontend.
7. [ ] Convertir portada a WebP/AVIF y añadir alertas de observabilidad.

---

## 6. Reglas para completar estos pendientes

- **No inventar** RUC, razón social, CCI, cuentas bancarias, correos, teléfonos, textos legales ni fotos.
- **No escribir secretos reales** en el repositorio ni en documentación.
- **No editar `V1`** una vez aplicada (checksum de Flyway): todo cambio de esquema va en migraciones nuevas (`V3+`).
- **No tocar producción** (Neon/Render) desde el entorno de desarrollo; los cambios se aplican manualmente y con respaldo.
