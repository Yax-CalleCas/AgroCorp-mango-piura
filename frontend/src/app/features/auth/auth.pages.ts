import { Component, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { IconComponent } from '../../shared/ui/icon.component';
import { CuentaRegresivaPipe } from '../../shared/pipes/formato.pipes';
import { ApiError } from '../../core/models/api.models';

/**
 * Pantalla de inicio de sesión: panel editorial + formulario con validación
 * en tiempo real, spinner en botón y bloqueo de doble envío.
 */
@Component({
  selector: 'app-login-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, IconComponent, CuentaRegresivaPipe],
  template: `
    <div class="container-page py-10 sm:py-16">
      <div class="mx-auto grid max-w-5xl overflow-hidden rounded-3xl lg:grid-cols-2" style="box-shadow: var(--shadow-lift)">
        <!-- Panel de marca -->
        <aside class="relative hidden overflow-hidden bg-brand-950 p-10 text-white lg:flex lg:flex-col">
          <div class="absolute inset-0 opacity-50 surface-grid" aria-hidden="true"></div>
          <div
            class="absolute -right-20 -top-20 h-64 w-64 rounded-full bg-brand-500/25 blur-3xl"
            aria-hidden="true"
          ></div>

          <div class="relative z-10 flex items-center gap-2.5">
            <span
              class="flex h-9 w-9 items-center justify-center rounded-[11px] bg-gradient-to-br from-brand-500 to-brand-800 ring-1 ring-inset ring-white/20"
            >
              <app-icon name="mango" [tamano]="19" />
            </span>
            <span class="leading-none">
              <span class="block font-display text-[15px] font-semibold">AgroCorp</span>
              <span class="mt-1 block text-[10px] font-bold uppercase tracking-[0.22em] text-brand-400">
                Piura
              </span>
            </span>
          </div>

          <div class="relative z-10 mt-auto">
            <span
              class="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/[0.06] px-3 py-1.5 text-[10px] font-bold uppercase tracking-[0.16em] text-brand-200"
            >
              <app-icon name="shield-check" [tamano]="12" />
              Acceso seguro
            </span>
            <h2 class="mt-5 font-display text-[30px] font-semibold leading-[1.1] tracking-tight text-white">
              Tu operación agrícola,
              <span class="text-brand-300">en un solo lugar.</span>
            </h2>
            <p class="mt-4 max-w-sm text-[13px] leading-relaxed text-brand-100/65">
              Fichas técnicas, pedidos, calificaciones e historial de consultas agronómicas
              vinculados a tu cuenta.
            </p>

            <ul class="mt-8 space-y-3">
              @for (beneficio of beneficios; track beneficio) {
                <li class="flex items-center gap-2.5 text-[12px] text-brand-100/80">
                  <span
                    class="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-brand-500/20 text-brand-300"
                  >
                    <app-icon name="check" [tamano]="12" />
                  </span>
                  {{ beneficio }}
                </li>
              }
            </ul>
          </div>
        </aside>

        <!-- Formulario -->
        <div class="bg-white p-7 sm:p-10">
          <div class="mx-auto max-w-sm">
            <div class="lg:hidden">
              <span
                class="flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-brand-600 to-brand-900 text-white shadow-sm"
              >
                <app-icon name="mango" [tamano]="20" />
              </span>
            </div>

            <h1 class="mt-5 font-display text-[26px] font-semibold tracking-tight text-ink-900 lg:mt-0">
              Bienvenido de vuelta
            </h1>
            <p class="mt-2 text-[13px] leading-relaxed text-ink-500">
              Accede a tu cuenta para gestionar pedidos y consultas técnicas.
            </p>

            <form class="mt-7 space-y-4" [formGroup]="form" (ngSubmit)="enviar()" novalidate>
              <div>
                <label for="email" class="label">Correo electrónico</label>
                <div class="relative">
                  <app-icon
                    name="mail"
                    [tamano]="15"
                    class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-ink-400"
                  />
                  <input
                    id="email"
                    type="email"
                    class="field pl-9"
                    [class.field-invalid]="invalido('email')"
                    formControlName="email"
                    autocomplete="email"
                    placeholder="tu@correo.com"
                  />
                </div>
                @if (invalido('email')) {
                  <p class="hint-error">
                    <app-icon name="alert" [tamano]="12" />
                    {{ mensajeError('email') }}
                  </p>
                }
              </div>

              <div>
                <div class="flex items-center justify-between">
                  <label for="password" class="label mb-1.5">Contraseña</label>
                </div>
                <div class="relative">
                  <app-icon
                    name="lock"
                    [tamano]="15"
                    class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-ink-400"
                  />
                  <input
                    id="password"
                    [type]="verPassword() ? 'text' : 'password'"
                    class="field px-9"
                    [class.field-invalid]="invalido('password')"
                    formControlName="password"
                    autocomplete="current-password"
                    placeholder="••••••••"
                  />
                  <button
                    type="button"
                    class="absolute inset-y-0 right-0 flex w-10 items-center justify-center text-ink-400 transition hover:text-ink-700"
                    (click)="verPassword.set(!verPassword())"
                    [attr.aria-label]="verPassword() ? 'Ocultar contraseña' : 'Mostrar contraseña'"
                  >
                    <app-icon [name]="verPassword() ? 'eye-off' : 'eye'" [tamano]="15" />
                  </button>
                </div>
                @if (invalido('password')) {
                  <p class="hint-error">
                    <app-icon name="alert" [tamano]="12" />
                    {{ mensajeError('password') }}
                  </p>
                }
              </div>

              @if (errorServidor()) {
                <div
                  class="flex items-start gap-2.5 rounded-xl border border-danger-200 bg-danger-50 px-3.5 py-3 text-[12px] leading-relaxed text-danger-700 animate-fade-in"
                >
                  <app-icon name="alert" [tamano]="15" class="mt-0.5 shrink-0" />
                  <div class="min-w-0 flex-1">
                    <p>{{ errorServidor() }}</p>

                    @if (intentosRestantes() !== null && intentosRestantes()! > 0) {
                      <p class="mt-1 text-[11px] font-semibold text-danger-800">
                        Te queda{{ intentosRestantes() === 1 ? '' : 'n' }}
                        {{ intentosRestantes() }} intento{{ intentosRestantes() === 1 ? '' : 's' }}
                        antes del bloqueo temporal.
                      </p>
                    }

                    @if (segundosBloqueo() > 0) {
                      <p class="mt-1.5 text-[11px] text-danger-800">
                        Podrás volver a intentar en
                        <strong class="tabular-nums">{{ segundosBloqueo() | cuentaRegresiva }}</strong>
                      </p>
                    }
                  </div>
                </div>
              }

              <button
                type="submit"
                class="btn-primary mt-2 w-full"
                [disabled]="cargando() || segundosBloqueo() > 0"
              >
                @if (cargando()) {
                  <span
                    class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"
                  ></span>
                  Ingresando...
                } @else if (segundosBloqueo() > 0) {
                  <app-icon name="lock" [tamano]="16" />
                  Cuenta bloqueada temporalmente
                } @else {
                  Iniciar sesión
                  <app-icon name="arrow-right" [tamano]="16" />
                }
              </button>

              <p class="pt-1 text-center text-[12px] text-ink-500">
                ¿No tienes cuenta?
                <a
                  routerLink="/auth/registro"
                  class="font-semibold text-brand-700 transition hover:text-brand-900 hover:underline"
                >
                  Regístrate
                </a>
              </p>
            </form>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class LoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly notify = inject(NotificationService);

  readonly verPassword = signal(false);
  readonly cargando = signal(false);
  readonly errorServidor = signal('');
  readonly intentosRestantes = signal<number | null>(null);
  readonly segundosBloqueo = signal(0);

  private intervaloBloqueo?: ReturnType<typeof setInterval>;

  readonly beneficios = [
    'Pedidos con trazabilidad y estados en tiempo real',
    'Asesor agronómico con base de conocimiento propia',
    'Fichas técnicas y dosis siempre actualizadas',
  ];

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
  });

  invalido(campo: string): boolean {
    const control = this.form.get(campo);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  mensajeError(campo: string): string {
    const control = this.form.get(campo);
    if (!control?.errors) {
      return '';
    }
    if (control.errors['required']) {
      return 'Este campo es obligatorio.';
    }
    if (control.errors['email']) {
      return 'Ingresa un correo válido.';
    }
    if (control.errors['minlength']) {
      return 'La contraseña debe tener al menos 6 caracteres.';
    }
    return 'Valor inválido.';
  }

  enviar(): void {
    if (this.cargando() || this.segundosBloqueo() > 0) return;
    this.errorServidor.set('');
    this.intentosRestantes.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.cargando.set(true);
    this.auth.login(this.form.getRawValue()).subscribe({
      next: () => {
        this.notify.exito('Sesión iniciada correctamente.');
        const redirect = this.route.snapshot.queryParamMap.get('redirect') ?? '/';
        void this.router.navigateByUrl(redirect);
      },
      error: (err: { status?: number; error?: ApiError }) => {
        this.cargando.set(false);
        const detalle = err?.error ?? null;

        // BR-A03: mostrar intentos restantes sin revelar si el correo existe.
        this.intentosRestantes.set(detalle?.intentosRestantes ?? null);

        if (err?.status === 429) {
          // BR-A14: countdown y botón deshabilitado hasta que llegue a 0.
          this.errorServidor.set(
            'Cuenta bloqueada temporalmente por demasiados intentos fallidos.',
          );
          this.iniciarCuentaRegresiva(detalle?.reintentarEnSegundos ?? 60);
          return;
        }

        this.errorServidor.set(detalle?.message ?? 'No se pudo iniciar sesión.');
      },
    });
  }

  /** Cuenta regresiva del bloqueo; al llegar a 0 se rehabilita el submit. */
  private iniciarCuentaRegresiva(segundos: number): void {
    if (this.intervaloBloqueo) {
      clearInterval(this.intervaloBloqueo);
    }
    this.segundosBloqueo.set(Math.max(0, Math.floor(segundos)));

    this.intervaloBloqueo = setInterval(() => {
      const restante = this.segundosBloqueo() - 1;
      this.segundosBloqueo.set(Math.max(0, restante));

      if (restante <= 0 && this.intervaloBloqueo) {
        clearInterval(this.intervaloBloqueo);
        this.intervaloBloqueo = undefined;
        this.errorServidor.set('Ya puedes intentar iniciar sesión nuevamente.');
      }
    }, 1000);
  }
}

/**
 * Pantalla de registro con validación cruzada de contraseñas.
 */
@Component({
  selector: 'app-register-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, IconComponent],
  template: `
    <div class="container-page py-10 sm:py-16">
      <div
        class="mx-auto grid max-w-5xl overflow-hidden rounded-3xl lg:grid-cols-[0.85fr_1.15fr]"
        style="box-shadow: var(--shadow-lift)"
      >
        <!-- Panel de marca -->
        <aside class="relative hidden overflow-hidden bg-brand-950 p-10 text-white lg:flex lg:flex-col">
          <div class="absolute inset-0 opacity-50 surface-grid" aria-hidden="true"></div>
          <div
            class="absolute -left-24 -bottom-24 h-64 w-64 rounded-full bg-brand-500/20 blur-3xl"
            aria-hidden="true"
          ></div>

          <div class="relative z-10 flex items-center gap-2.5">
            <span
              class="flex h-9 w-9 items-center justify-center rounded-[11px] bg-gradient-to-br from-brand-500 to-brand-800 ring-1 ring-inset ring-white/20"
            >
              <app-icon name="mango" [tamano]="19" />
            </span>
            <span class="leading-none">
              <span class="block font-display text-[15px] font-semibold">AgroCorp</span>
              <span class="mt-1 block text-[10px] font-bold uppercase tracking-[0.22em] text-brand-400">
                Piura
              </span>
            </span>
          </div>

          <div class="relative z-10 mt-auto">
            <h2 class="font-display text-[28px] font-semibold leading-[1.12] tracking-tight text-white">
              Únete a la operación
              <span class="block text-brand-300">agrícola de precisión.</span>
            </h2>
            <p class="mt-4 text-[13px] leading-relaxed text-brand-100/65">
              Una cuenta te da acceso al catálogo técnico completo, al asesor con IA y al historial
              de tus pedidos.
            </p>

            <div class="mt-8 grid grid-cols-3 gap-4 border-t border-white/10 pt-6">
              @for (dato of datos; track dato.etiqueta) {
                <div>
                  <p class="font-display text-lg font-semibold text-brand-300">{{ dato.valor }}</p>
                  <p class="mt-1 text-[10px] uppercase tracking-wider text-white/40">
                    {{ dato.etiqueta }}
                  </p>
                </div>
              }
            </div>
          </div>
        </aside>

        <!-- Formulario -->
        <div class="bg-white p-7 sm:p-10">
          <div class="mx-auto max-w-md">
            <div class="lg:hidden">
              <span
                class="flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-brand-600 to-brand-900 text-white shadow-sm"
              >
                <app-icon name="mango" [tamano]="20" />
              </span>
            </div>

            <h1 class="mt-5 font-display text-[26px] font-semibold tracking-tight text-ink-900 lg:mt-0">
              Crea tu cuenta
            </h1>
            <p class="mt-2 text-[13px] leading-relaxed text-ink-500">
              Accede al catálogo técnico, asesoramiento y gestión de pedidos.
            </p>

            <form class="mt-7 space-y-4" [formGroup]="form" (ngSubmit)="enviar()" novalidate>
              <div>
                <label for="nombre" class="label">Nombre completo</label>
                <input
                  id="nombre"
                  type="text"
                  class="field"
                  [class.field-invalid]="invalido('nombre')"
                  formControlName="nombre"
                  autocomplete="name"
                  placeholder="Juan Pérez"
                />
                @if (invalido('nombre')) {
                  <p class="hint-error">
                    <app-icon name="alert" [tamano]="12" />
                    {{ mensajeError('nombre') }}
                  </p>
                }
              </div>

              <div class="grid gap-4 sm:grid-cols-2">
                <div>
                  <label for="email" class="label">Correo electrónico</label>
                  <input
                    id="email"
                    type="email"
                    class="field"
                    [class.field-invalid]="invalido('email')"
                    formControlName="email"
                    autocomplete="email"
                    placeholder="tu@correo.com"
                  />
                  @if (invalido('email')) {
                    <p class="hint-error">
                      <app-icon name="alert" [tamano]="12" />
                      {{ mensajeError('email') }}
                    </p>
                  }
                </div>

                <div>
                  <label for="telefono" class="label">
                    Teléfono <span class="font-normal text-ink-400">(opcional)</span>
                  </label>
                  <input
                    id="telefono"
                    type="tel"
                    class="field"
                    formControlName="telefono"
                    autocomplete="tel"
                    placeholder="999 888 777"
                  />
                </div>
              </div>

              <div>
                <label for="password" class="label">Contraseña</label>
                <div class="relative">
                  <app-icon
                    name="lock"
                    [tamano]="15"
                    class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-ink-400"
                  />
                  <input
                    id="password"
                    [type]="verPassword() ? 'text' : 'password'"
                    class="field px-9"
                    [class.field-invalid]="invalido('password')"
                    formControlName="password"
                    autocomplete="new-password"
                    placeholder="Mínimo 6 caracteres"
                  />
                  <button
                    type="button"
                    class="absolute inset-y-0 right-0 flex w-10 items-center justify-center text-ink-400 transition hover:text-ink-700"
                    (click)="verPassword.set(!verPassword())"
                    [attr.aria-label]="verPassword() ? 'Ocultar contraseña' : 'Mostrar contraseña'"
                  >
                    <app-icon [name]="verPassword() ? 'eye-off' : 'eye'" [tamano]="15" />
                  </button>
                </div>
                @if (invalido('password')) {
                  <p class="hint-error">
                    <app-icon name="alert" [tamano]="12" />
                    {{ mensajeError('password') }}
                  </p>
                }
              </div>

              <div>
                <label for="confirmar" class="label">Confirmar contraseña</label>
                <input
                  id="confirmar"
                  [type]="verPassword() ? 'text' : 'password'"
                  class="field"
                  [class.field-invalid]="invalido('confirmar')"
                  formControlName="confirmar"
                  autocomplete="new-password"
                  placeholder="Repite la contraseña"
                />
                @if (invalido('confirmar')) {
                  <p class="hint-error">
                    <app-icon name="alert" [tamano]="12" />
                    {{ mensajeError('confirmar') }}
                  </p>
                }
              </div>

              @if (errorServidor()) {
                <div
                  class="flex items-start gap-2.5 rounded-xl border border-danger-200 bg-danger-50 px-3.5 py-3 text-[12px] leading-relaxed text-danger-700 animate-fade-in"
                >
                  <app-icon name="alert" [tamano]="15" class="mt-0.5 shrink-0" />
                  <span>{{ errorServidor() }}</span>
                </div>
              }

              <button type="submit" class="btn-primary mt-2 w-full" [disabled]="cargando()">
                @if (cargando()) {
                  <span
                    class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"
                  ></span>
                  Creando cuenta...
                } @else {
                  Crear cuenta
                  <app-icon name="arrow-right" [tamano]="16" />
                }
              </button>

              <p class="pt-1 text-center text-[12px] text-ink-500">
                ¿Ya tienes cuenta?
                <a
                  routerLink="/auth/login"
                  class="font-semibold text-brand-700 transition hover:text-brand-900 hover:underline"
                >
                  Inicia sesión
                </a>
              </p>
            </form>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class RegisterPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly notify = inject(NotificationService);

  readonly cargando = signal(false);
  readonly errorServidor = signal('');
  readonly verPassword = signal(false);

  readonly datos = [
    { valor: '100%', etiqueta: 'Catálogo técnico' },
    { valor: '24/7', etiqueta: 'Asesor IA' },
    { valor: 'PE', etiqueta: 'Piura, Perú' },
  ];

  readonly form = this.fb.nonNullable.group(
    {
      nombre: ['', [Validators.required, Validators.minLength(3)]],
      email: ['', [Validators.required, Validators.email]],
      telefono: [''],
      password: ['', [Validators.required, Validators.minLength(6)]],
      confirmar: ['', [Validators.required]],
    },
    { validators: coincidenPasswords },
  );

  invalido(campo: string): boolean {
    const control = this.form.get(campo);
    const cruzado = campo === 'confirmar' && !!this.form.errors?.['noCoinciden'];
    return (!!control && control.invalid && (control.touched || control.dirty)) || (cruzado && this.form.touched);
  }

  mensajeError(campo: string): string {
    const control = this.form.get(campo);
    if (campo === 'confirmar' && this.form.errors?.['noCoinciden']) {
      return 'Las contraseñas no coinciden.';
    }
    if (!control?.errors) {
      return '';
    }
    if (control.errors['required']) {
      return 'Este campo es obligatorio.';
    }
    if (control.errors['email']) {
      return 'Ingresa un correo válido.';
    }
    if (control.errors['minlength']) {
      return `Debe tener al menos ${control.errors['minlength'].requiredLength} caracteres.`;
    }
    return 'Valor inválido.';
  }

  enviar(): void {
    if (this.cargando()) return;
    this.errorServidor.set('');

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { nombre, email, telefono, password } = this.form.getRawValue();
    this.cargando.set(true);

    this.auth.registrar({ nombre, email, password, telefono: telefono || undefined }).subscribe({
      next: (respuesta) => {
        this.cargando.set(false);
        this.notify.exito(
          respuesta.mensaje ?? 'Registro recibido. Si los datos son válidos, podrás iniciar sesión.',
        );
        void this.router.navigate(['/auth/login']);
      },
      error: (err: { error?: { message?: string } }) => {
        this.cargando.set(false);
        this.errorServidor.set(err?.error?.message ?? 'No se pudo crear la cuenta.');
      },
    });
  }
}

/** Valida que contraseña y confirmación coincidan. */
function coincidenPasswords(group: AbstractControl): ValidationErrors | null {
  const password = group.get('password')?.value;
  const confirmar = group.get('confirmar')?.value;
  return password === confirmar ? null : { noCoinciden: true };
}
