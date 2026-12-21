/**
 * Entorno de producción (Render).
 *
 * El build de producción reemplaza environment.ts por este archivo.
 * Si el servicio de la API tiene otro nombre en Render, cambia apiUrl aquí
 * y también CORS_ORIGINS en render.yaml.
 */
export const environment = {
  production: true,
  apiUrl: 'https://agrocorp-api.onrender.com/api',
  tokenKey: 'agrocorp_token',
  userKey: 'agrocorp_user',
} as const;
