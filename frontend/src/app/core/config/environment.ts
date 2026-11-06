/**
 * Configuración de entorno. En producción se reemplaza apiUrl
 * por el dominio real del backend.
 */
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8081/api',
  tokenKey: 'agrocorp_token',
  userKey: 'agrocorp_user',
} as const;
