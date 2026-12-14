/**
 * Datos institucionales de AgroCorp Piura.
 *
 * Los teléfonos y correos son constantes editables: cuando el negocio
 * confirme sus canales reales, solo se cambian aquí y se actualizan el
 * header, el footer y el contacto flotante.
 */
export interface ContactoConfig {
  telefono: string;
  telefonoHref: string;
  whatsapp: string;
  correo: string;
  direccion: string;
  horario: string;
  zonas: string[];
}

export const SITE = {
  nombre: 'AgroCorp Piura',
  nombreCorto: 'AgroCorp',
  region: 'Piura',
  descripcion:
    'Acompañamos al productor piurano con insumos agrícolas, fichas técnicas y asesoría agronómica especializada en mango Kent, Edward y Haden.',
  claim: 'Cultivamos confianza en cada campaña.',
  anioFundacion: 2026,
} as const;

export const CONTACTO: ContactoConfig = {
  telefono: '+51 999 000 111',
  telefonoHref: '+51999000111',
  whatsapp: '51999000111',
  correo: 'soporte@agrocorp.com',
  direccion: 'Piura, Perú · Costa norte',
  horario: 'Lunes a sábado · 8:00 a 18:00',
  zonas: ['San Lorenzo', 'Chira – Sullana', 'Medio Piura', 'Bajo Piura'],
};

const mensajeWhatsApp = encodeURIComponent(
  'Hola AgroCorp Piura, necesito orientación sobre insumos y manejo de mi cultivo.',
);

export const WHATSAPP_URL = `https://wa.me/${CONTACTO.whatsapp}?text=${mensajeWhatsApp}`;
export const TEL_URL = `tel:${CONTACTO.telefonoHref}`;
export const MAIL_URL = `mailto:${CONTACTO.correo}`;
