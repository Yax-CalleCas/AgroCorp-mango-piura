import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/guards/auth.guards';

/**
 * Rutas de la aplicación.
 *
 * Se separan dos experiencias:
 *  - Sitio público + área cliente: envueltas en ShellComponent (navbar/footer).
 *  - Panel de administración: AdminLayoutComponent con sidebar propio.
 */
export const routes: Routes = [
  // ============ PANEL DE ADMINISTRACIÓN ============
  {
    path: 'admin',
    loadComponent: () =>
      import('./layout/admin-layout.component').then((m) => m.AdminLayoutComponent),
    canActivate: [roleGuard],
    data: { roles: ['ADMIN'] },
    children: [
      {
        path: '',
        loadComponent: () => import('./features/admin/admin.page').then((m) => m.AdminPage),
        title: 'Dashboard · Administración',
      },
      {
        path: 'insumos',
        loadComponent: () =>
          import('./features/admin/admin-insumos.page').then((m) => m.AdminInsumosPage),
        title: 'Insumos · Administración',
      },
      {
        path: 'variedades',
        loadComponent: () =>
          import('./features/admin/admin-variedades.page').then((m) => m.AdminVariedadesPage),
        title: 'Variedades · Administración',
      },
      {
        path: 'etapas',
        loadComponent: () =>
          import('./features/admin/admin-plagas-etapas.pages').then((m) => m.AdminEtapasPage),
        title: 'Etapas fenológicas · Administración',
      },
      {
        path: 'plagas',
        loadComponent: () =>
          import('./features/admin/admin-plagas-etapas.pages').then((m) => m.AdminPlagasPage),
        title: 'Plagas · Administración',
      },
      {
        path: 'pedidos',
        loadComponent: () =>
          import('./features/admin/admin-gestion.pages').then((m) => m.AdminPedidosPage),
        title: 'Pedidos · Administración',
      },
      {
        path: 'usuarios',
        loadComponent: () =>
          import('./features/admin/admin-gestion.pages').then((m) => m.AdminUsuariosPage),
        title: 'Usuarios · Administración',
      },
      {
        path: 'calificaciones',
        loadComponent: () =>
          import('./features/admin/admin-gestion.pages').then((m) => m.AdminCalificacionesPage),
        title: 'Calificaciones · Administración',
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
        title: 'AgroCorp Mango · Inicio',
      },
      {
        path: 'variedades',
        loadComponent: () =>
          import('./features/variedades/variedades.pages').then((m) => m.VariedadesPage),
        title: 'Variedades · AgroCorp Mango',
      },
      {
        path: 'variedades/:id',
        loadComponent: () =>
          import('./features/variedades/variedades.pages').then((m) => m.VariedadDetallePage),
        title: 'Ficha de variedad · AgroCorp Mango',
      },
      {
        path: 'insumos',
        loadComponent: () =>
          import('./features/insumos/insumos.pages').then((m) => m.InsumosPage),
        title: 'Insumos · AgroCorp Mango',
      },
      {
        path: 'insumos/:id',
        loadComponent: () =>
          import('./features/insumos/insumos.pages').then((m) => m.InsumoDetallePage),
        title: 'Ficha técnica · AgroCorp Mango',
      },
      {
        path: 'asesoramiento',
        loadComponent: () =>
          import('./features/asesoramiento/asesoramiento.page').then((m) => m.AsesoramientoPage),
        title: 'Asesoramiento · AgroCorp Mango',
      },
      {
        path: 'auth/login',
        loadComponent: () => import('./features/auth/auth.pages').then((m) => m.LoginPage),
        canActivate: [guestGuard],
        title: 'Iniciar sesión · AgroCorp Mango',
      },
      {
        path: 'auth/registro',
        loadComponent: () => import('./features/auth/auth.pages').then((m) => m.RegisterPage),
        canActivate: [guestGuard],
        title: 'Crear cuenta · AgroCorp Mango',
      },
      {
        path: 'chat',
        loadComponent: () => import('./features/chat/chat.page').then((m) => m.ChatPage),
        canActivate: [authGuard],
        title: 'Asesor IA · AgroCorp Mango',
      },
      {
        path: 'carrito',
        loadComponent: () =>
          import('./features/pedidos/pedidos.pages').then((m) => m.CarritoPage),
        canActivate: [authGuard],
        title: 'Confirmar pedido · AgroCorp Mango',
      },
      {
        path: 'pedidos',
        loadComponent: () =>
          import('./features/pedidos/pedidos.pages').then((m) => m.PedidosPage),
        canActivate: [authGuard],
        title: 'Mis pedidos · AgroCorp Mango',
      },
      {
        path: 'perfil',
        loadComponent: () =>
          import('./features/perfil/perfil.page').then((m) => m.PerfilPage),
        canActivate: [authGuard],
        title: 'Mi perfil · AgroCorp Mango',
      },
    ],
  },

  { path: '**', redirectTo: '' },
];
