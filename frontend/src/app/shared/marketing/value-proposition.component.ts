import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../ui/icon.component';

interface PropuestaValor {
  icono: string;
  titulo: string;
  descripcion: string;
  detalle: string;
  ruta: string;
  fragment?: string;
  cta: string;
}

/**
 * Propuestas de valor institucionales de AgroCorp Piura.
 */
@Component({
  selector: 'app-value-proposition',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <section id="nosotros" class="container-page py-16 sm:py-20">
      <div class="mx-auto max-w-2xl text-center">
        <span class="eyebrow">
          <span class="h-1 w-1 rounded-full bg-brand-500"></span>
          Nuestro compromiso
        </span>
        <h2 class="section-title mt-2.5">Una campaña bien acompañada cambia el resultado</h2>
        <p class="section-subtitle mx-auto">
          Combinamos catálogo técnico, criterio agronómico y conocimiento del territorio para que
          cada decisión en tu parcela tenga sustento.
        </p>
      </div>

      <div class="mt-10 grid gap-5 lg:grid-cols-3">
        @for (propuesta of propuestas; track propuesta.titulo; let i = $index) {
          <article
            class="card card-hover relative flex h-full flex-col overflow-hidden p-6 animate-fade-up"
            [class.delay-1]="i === 1"
            [class.delay-2]="i === 2"
          >
            <div
              class="pointer-events-none absolute -right-10 -top-10 h-32 w-32 rounded-full bg-brand-50 blur-2xl"
              aria-hidden="true"
            ></div>

            <span
              class="relative flex h-12 w-12 items-center justify-center rounded-2xl bg-brand-700 text-white shadow-[0_10px_24px_-14px_rgba(4,120,87,0.9)]"
              aria-hidden="true"
            >
              <app-icon [name]="propuesta.icono" [tamano]="22" />
            </span>

            <h3 class="relative mt-5 font-display text-[19px] font-semibold text-ink-900">
              {{ propuesta.titulo }}
            </h3>
            <p class="relative mt-2 text-[13px] leading-relaxed text-ink-600">
              {{ propuesta.descripcion }}
            </p>
            <p class="relative mt-3 flex-1 text-[11px] leading-relaxed text-ink-400">
              {{ propuesta.detalle }}
            </p>

            <a
              [routerLink]="propuesta.ruta"
              [fragment]="propuesta.fragment"
              class="relative mt-5 inline-flex items-center gap-1 text-[12px] font-semibold text-brand-700 transition hover:gap-2 hover:text-brand-800"
            >
              {{ propuesta.cta }}
              <app-icon name="arrow-right" [tamano]="13" />
            </a>
          </article>
        }
      </div>
    </section>
  `,
})
export class ValuePropositionComponent {
  readonly propuestas: PropuestaValor[] = [
    {
      icono: 'flask',
      titulo: 'Nutrición eficiente',
      descripcion:
        'Insumos adecuados para cada cultivo, etapa y zona, con composición, presentación y dosis visibles en la ficha técnica.',
      detalle:
        'Trabajamos con información del catálogo y criterios de manejo que puedes revisar antes de decidir.',
      ruta: '/insumos',
      cta: 'Explorar insumos',
    },
    {
      icono: 'shield-check',
      titulo: 'Respaldo técnico',
      descripcion:
        'Acompañamiento de agrónomos y recomendaciones basadas en el estado del cultivo, no en recetas genéricas.',
      detalle:
        'El asesor IA es un apoyo: la prescripción final siempre debe validarse con un especialista.',
      ruta: '/asesoramiento',
      cta: 'Ver asesoramiento',
    },
    {
      icono: 'map-pin',
      titulo: 'Cobertura en Piura',
      descripcion:
        'Atención para productores de San Lorenzo, Chira – Sullana, Medio Piura y Bajo Piura.',
      detalle:
        'Conocemos las diferencias de suelo, agua y campaña entre los valles de la costa norte.',
      ruta: '/',
      fragment: 'zonas',
      cta: 'Explorar zonas',
    },
  ];
}
