import { Component, DestroyRef, computed, inject, input, output, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ImagenService } from '../../core/services/imagen.service';
import { IconComponent } from './icon.component';

/** Formatos aceptados por el backend (ImagenStorageService, R3). */
const TIPOS_IMAGEN = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];
const TIPOS_DOCUMENTO = ['application/pdf'];
const MAX_BYTES = 5 * 1024 * 1024;

/**
 * Selector de imagen o documento PDF con subida desde el equipo o el móvil.
 *
 * Muestra la vista previa (o el icono de documento para PDF), permite
 * arrastrar un archivo o elegirlo con el explorador, y emite la ruta pública
 * que devuelve el backend para guardarla en el formulario. También acepta
 * pegar una URL manualmente.
 */
@Component({
  selector: 'app-subir-imagen',
  standalone: true,
  imports: [IconComponent],
  host: { class: 'block' },
  template: `
    <div class="rounded-xl border border-ink-200/70 bg-ink-50/50 p-4">
      <div class="flex flex-col gap-4 sm:flex-row sm:items-center">
        <!-- Vista previa / zona para arrastrar -->
        <div
          class="relative flex shrink-0 items-center justify-center overflow-hidden rounded-lg border border-dashed bg-white transition"
          [class]="alto()"
          [class.border-brand-500]="arrastrando()"
          [class.border-ink-300]="!arrastrando()"
          (dragover)="onDragOver($event)"
          (dragleave)="arrastrando.set(false)"
          (drop)="onDrop($event)"
        >
          @if (!esDocumento() && vistaPrevia(); as src) {
            <img [src]="src" [alt]="etiqueta()" class="h-full w-full object-cover" />
          } @else {
            <app-icon
              [name]="esDocumento() ? 'file-text' : 'image'"
              [tamano]="22"
              class="text-ink-300"
            />
          }

          @if (subiendo()) {
            <div class="absolute inset-0 flex items-center justify-center bg-white/75">
              <span class="h-5 w-5 animate-spin rounded-full border-2 border-brand-200 border-t-brand-600"></span>
            </div>
          }
        </div>

        <div class="min-w-0 flex-1 space-y-2">
          <div class="flex flex-wrap items-center gap-2">
            <button
              type="button"
              class="btn-secondary btn-sm"
              [disabled]="subiendo()"
              (click)="archivo.click()"
            >
              <app-icon name="upload" [tamano]="14" />
              @if (valor()) {
                {{ esDocumento() ? 'Reemplazar PDF' : 'Reemplazar imagen' }}
              } @else {
                {{ esDocumento() ? 'Subir PDF' : 'Subir imagen' }}
              }
            </button>
            @if (valor()) {
              <button
                type="button"
                class="inline-flex items-center gap-1 rounded-lg px-2 py-1.5 text-[11px] font-semibold text-ink-500 transition hover:bg-danger-50 hover:text-danger-700"
                [disabled]="subiendo()"
                (click)="quitar()"
              >
                <app-icon name="trash" [tamano]="12" />
                Quitar
              </button>
            }
            <span class="text-[11px] text-ink-400">{{ textoAyuda() }}</span>
          </div>

          <input
            #archivo
            type="file"
            class="sr-only"
            [accept]="tiposPermitidos().join(',')"
            (change)="onArchivo($event)"
          />

          <input
            class="field"
            type="text"
            [value]="valor() ?? ''"
            [placeholder]="marcador()"
            [disabled]="subiendo()"
            [attr.aria-label]="'URL de ' + etiqueta()"
            (input)="onUrl($event)"
          />

          @if (error()) {
            <p class="hint-error">
              <app-icon name="alert" [tamano]="12" />
              {{ error() }}
            </p>
          } @else {
            <p class="hint">
              @if (esDocumento()) {
                Elige un PDF de tu equipo o arrástralo aquí; se guarda en el servidor y se
                enlazará como documento descargable.
              } @else {
                Elige una foto de tu equipo o arrástrala aquí; se guarda en el servidor y se
                mostrará en la web.
              }
            </p>
          }
        </div>
      </div>
    </div>
  `,
})
export class SubirImagenComponent {
  private readonly imagenes = inject(ImagenService);
  private readonly destruir = inject(DestroyRef);

  /** Ruta pública actual de la imagen o documento (null si aún no hay). */
  readonly valor = input<string | null>(null);

  /** Subcarpeta del backend donde se guarda el archivo. */
  readonly carpeta = input<'etapas' | 'productos' | 'variedades' | 'plagas' | 'documentos'>(
    'etapas',
  );

  readonly etiqueta = input('la imagen');
  readonly marcador = input('/img/etapas/mi-imagen.jpg');
  /** Clases de tamaño de la vista previa. */
  readonly alto = input('h-24 w-24');
  readonly ayuda = input<string | null>(null);

  /** Nueva ruta pública o null cuando se quita el archivo. */
  readonly valorCambiado = output<string | null>();

  readonly subiendo = signal(false);
  readonly arrastrando = signal(false);
  readonly error = signal<string | null>(null);
  private readonly vistaLocal = signal<string | null>(null);

  /** R3: solo la carpeta documentos acepta PDF; el resto solo imágenes. */
  readonly esDocumento = computed(() => this.carpeta() === 'documentos');
  readonly tiposPermitidos = computed(() =>
    this.esDocumento() ? TIPOS_DOCUMENTO : TIPOS_IMAGEN,
  );
  readonly textoAyuda = computed(
    () =>
      this.ayuda() ??
      (this.esDocumento() ? 'PDF · máx. 5 MB' : 'JPG, PNG, WEBP o GIF · máx. 5 MB'),
  );

  constructor() {
    this.destruir.onDestroy(() => this.liberarVistaLocal());
  }

  vistaPrevia(): string | null {
    return this.vistaLocal() ?? (this.valor() ? this.imagenes.resolver(this.valor()) : null);
  }

  onArchivo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0];
    // Permite volver a elegir el mismo archivo después de un error.
    input.value = '';
    if (archivo) {
      this.subir(archivo);
    }
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.arrastrando.set(true);
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.arrastrando.set(false);
    const archivo = event.dataTransfer?.files?.[0];
    if (archivo) {
      this.subir(archivo);
    }
  }

  onUrl(event: Event): void {
    const valor = (event.target as HTMLInputElement).value.trim();
    this.valorCambiado.emit(valor ? valor : null);
  }

  quitar(): void {
    this.error.set(null);
    this.liberarVistaLocal();
    this.valorCambiado.emit(null);
  }

  private subir(archivo: File): void {
    this.error.set(null);

    if (!this.tiposPermitidos().includes(archivo.type)) {
      this.error.set(
        this.esDocumento()
          ? 'Formato no soportado. Solo se aceptan documentos PDF.'
          : 'Formato no soportado. Usa una imagen JPG, PNG, WEBP o GIF.',
      );
      return;
    }
    if (archivo.size > MAX_BYTES) {
      this.error.set(
        this.esDocumento()
          ? 'El documento supera los 5 MB. Redúcelo o elige otro.'
          : 'La imagen supera los 5 MB. Comprímela o elige otra.',
      );
      return;
    }

    this.liberarVistaLocal();
    if (archivo.type.startsWith('image/')) {
      this.vistaLocal.set(URL.createObjectURL(archivo));
    }
    this.subiendo.set(true);

    this.imagenes.subir(archivo, this.carpeta()).subscribe({
      next: (respuesta) => {
        this.subiendo.set(false);
        this.liberarVistaLocal();
        this.valorCambiado.emit(respuesta.url);
      },
      error: (error: HttpErrorResponse) => {
        this.subiendo.set(false);
        this.liberarVistaLocal();
        const mensaje = (error.error as { message?: string } | null)?.message;
        this.error.set(
          mensaje ??
            'No se pudo subir el archivo. Revisa que el servidor esté encendido.',
        );
      },
    });
  }

  private liberarVistaLocal(): void {
    const url = this.vistaLocal();
    if (url) {
      URL.revokeObjectURL(url);
      this.vistaLocal.set(null);
    }
  }
}
