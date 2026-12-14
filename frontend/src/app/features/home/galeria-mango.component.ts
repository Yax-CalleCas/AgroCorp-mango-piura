import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { VariedadMango } from '../../core/models/api.models';
import { ImagenService } from '../../core/services/imagen.service';

/**
 * Galería editorial con las fotos de las variedades registradas en el backend.
 *
 * Recibe la lista completa y muestra como máximo tres piezas: la primera
 * ocupa el mosaico completo en escritorio para dar jerarquía visual.
 */
@Component({
  selector: 'app-galeria-mango',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './galeria-mango.component.html',
  styleUrl: './galeria-mango.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GaleriaMangoComponent {
  /** Orden editorial de las variedades en la portada. */
  private static readonly ORDEN_VARIEDADES = ['Kent', 'Edward', 'Haden'];

  readonly img = inject(ImagenService);

  readonly variedades = input<readonly VariedadMango[]>([]);

  readonly variedadesVisibles = computed(() => {
    const peso = (nombre: string): number => {
      const indice = GaleriaMangoComponent.ORDEN_VARIEDADES.findIndex(
        (variedad) => variedad.toLowerCase() === nombre.trim().toLowerCase(),
      );
      return indice === -1 ? GaleriaMangoComponent.ORDEN_VARIEDADES.length : indice;
    };

    return [...this.variedades()]
      .sort((a, b) => peso(a.nombre) - peso(b.nombre))
      .slice(0, 3);
  });
}
