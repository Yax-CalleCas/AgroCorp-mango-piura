import { Routes } from '@angular/router';
import { adminInicioGuard, authGuard, guestGuard, roleGuard } from './core/guards/auth.guards';

/**
 * Rutas de la aplicación.
 *
 * Se separan dos experiencias:
 *  - Sitio público + área cliente: envueltas en ShellComponent (navbar/footer).
 *  - Panel de administración: AdminLayoutComponent con sidebar propio.
 */
export const routes: Routes = [
  // ============ PANEL DE ADMINISTRACIÓN ============
  // F4: el panel es accesible para ADMIN, AGRONOMO y CAJERO, pero cada
  // sección exige los roles que realmente pueden operarla. El backend
  // vuelve a validar los permisos en cada endpoint.
  {
    path: 'admin',
    loadComponent: () =>
      import('./layout/admin-layout.component').then((m) => m.AdminLayoutComponent),
    canActivate: [roleGuard],
    data: { roles: ['ADMIN', 'AGRONOMO', 'CAJERO'] },
    children: [
      {
        path: '',
        canActivate: [adminInicioGuard],
        loadComponent: () => import('./features/admin/admin.page').then((m) => m.AdminPage),
        title: 'Dashboard · Administración',
      },
      {
        path: 'insumos',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'AGRONOMO'] },
        loadComponent: () =>
          import('./features/admin/admin-insumos.page').then((m) => m.AdminInsumosPage),
        title: 'Insumos · Administración',
      },
      {
        path: 'variedades',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'AGRONOMO'] },
        loadComponent: () =>
          import('./features/admin/admin-variedades.page').then((m) => m.AdminVariedadesPage),
        title: 'Variedades · Administración',
      },
      {
        path: 'etapas',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'AGRONOMO'] },
        loadComponent: () =>
          import('./features/admin/admin-plagas-etapas.pages').then((m) => m.AdminEtapasPage),
        title: 'Etapas fenológicas · Administración',
      },
      {
        path: 'plagas',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'AGRONOMO'] },
        loadComponent: () =>
          import('./features/admin/admin-plagas-etapas.pages').then((m) => m.AdminPlagasPage),
        title: 'Plagas · Administración',
      },
      {
        path: 'caja',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'CAJERO'] },
        loadComponent: () =>
          import('./features/admin/admin-pagos.page').then((m) => m.AdminCajaPage),
        title: 'Caja de tienda · Administración',
      },
      {
        path: 'pagos',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/admin/admin-pagos.page').then((m) => m.AdminPagosPage),
        title: 'Conciliación de pagos · Administración',
      },
      {
        path: 'pedidos',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/admin/admin-gestion.pages').then((m) => m.AdminPedidosPage),
        title: 'Pedidos · Administración',
      },
      {
        path: 'usuarios',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/admin/admin-gestion.pages').then((m) => m.AdminUsuariosPage),
        title: 'Usuarios · Administración',
      },
      {
        path: 'calificaciones',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/admin/admin-gestion.pages').then((m) => m.AdminCalificacionesPage),
        title: 'Calificaciones · Administración',
      },
      {
        path: 'bloqueados',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/admin/admin-seguridad.pages').then((m) => m.AdminBloqueadosPage),
        title: 'Cuentas bloqueadas · Administración',
      },
      {
        path: 'dlq',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/admin/admin-seguridad.pages').then((m) => m.AdminDlqPage),
        title: 'Mensajes en DLQ · Administración',
      },
      {
        path: '**',
        loadComponent: () =>
          import('./features/not-found/not-found.page').then((m) => m.NotFoundPage),
        title: 'Página no encontrada · Administración',
      },
    ],
  },

  // ============ SITIO PÚBLICO + ÁREA CLIENTE ============
  {
    path: '',
    loadComponent: () => import('./layout/shell.component').then((m) => m.ShellComponent),
    children: [
      {
        path: '',
        loadComponent: () => import('./features/home/home.page').then((m) => m.HomePage),
        title: 'AgroCorp Piura · Inicio',
      },
      {
        path: 'variedades',
        loadComponent: () =>
          import('./features/variedades/variedades.pages').then((m) => m.VariedadesPage),
        title: 'Variedades · AgroCorp Piura',
      },
      {
        path: 'variedades/:id',
        loadComponent: () =>
          import('./features/variedades/variedades.pages').then((m) => m.VariedadDetallePage),
        title: 'Ficha de variedad · AgroCorp Piura',
      },
      {
        path: 'insumos',
        loadComponent: () =>
          import('./features/insumos/insumos.pages').then((m) => m.InsumosPage),
        title: 'Insumos · AgroCorp Piura',
      },
      {
        path: 'insumos/:id',
        loadComponent: () =>
          import('./features/insumos/insumos.pages').then((m) => m.InsumoDetallePage),
        title: 'Ficha técnica · AgroCorp Piura',
      },
      {
        path: 'asesoramiento',
        loadComponent: () =>
          import('./features/asesoramiento/asesoramiento.page').then((m) => m.AsesoramientoPage),
        title: 'Asesoramiento · AgroCorp Piura',
      },
      {
        path: 'auth/login',
        loadComponent: () => import('./features/auth/auth.pages').then((m) => m.LoginPage),
        canActivate: [guestGuard],
        title: 'Iniciar sesión · AgroCorp Piura',
      },
      {
        path: 'auth/registro',
        loadComponent: () => import('./features/auth/auth.pages').then((m) => m.RegisterPage),
        canActivate: [guestGuard],
        title: 'Crear cuenta · AgroCorp Piura',
      },
      {
        path: 'chat',
        loadComponent: () => import('./features/chat/chat.page').then((m) => m.ChatPage),
        canActivate: [authGuard],
        title: 'Asesor IA · AgroCorp Piura',
      },
      {
        path: 'carrito',
        loadComponent: () =>
          import('./features/pedidos/pedidos.pages').then((m) => m.CarritoPage),
        canActivate: [authGuard],
        title: 'Confirmar pedido · AgroCorp Piura',
      },
      {
        path: 'pedidos',
        loadComponent: () =>
          import('./features/pedidos/pedidos.pages').then((m) => m.PedidosPage),
        canActivate: [authGuard],
        title: 'Mis pedidos · AgroCorp Piura',
      },
      {
        path: 'perfil',
        loadComponent: () =>
          import('./features/perfil/perfil.page').then((m) => m.PerfilPage),
        canActivate: [authGuard],
        title: 'Mi perfil · AgroCorp Piura',
      },
      {
        // H27: 404 real (antes el wildcard redirigía a inicio).
        path: '**',
        loadComponent: () =>
          import('./features/not-found/not-found.page').then((m) => m.NotFoundPage),
        title: 'Página no encontrada · AgroCorp Piura',
      },
    ],
  },
];
