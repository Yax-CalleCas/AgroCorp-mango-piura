import {
  Component,
  ElementRef,
  OnInit,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ChatService } from '../../core/services/chat.service';
import { ChatResponse, FuenteChat, HistorialChat } from '../../core/models/api.models';
import { FechaPipe } from '../../shared/pipes/formato.pipes';
import { IconComponent } from '../../shared/ui/icon.component';

interface Mensaje {
  autor: 'usuario' | 'bot';
  texto: string;
  fuente?: FuenteChat;
  productos?: ChatResponse['productos'];
  tema?: string | null;
  cita?: string | null;
  hora: Date;
  error?: boolean;
}

/**
 * Consola de chat agronómico. Muestra la fuente de cada respuesta
 * (base de conocimiento, IA o guía) y los productos sugeridos por el backend.
 */
@Component({
  selector: 'app-chat-page',
  standalone: true,
  imports: [FormsModule, FechaPipe, IconComponent],
  template: `
    <div class="container-page py-6 sm:py-8">
      <div class="mx-auto max-w-5xl">
        <header class="mb-5 flex flex-wrap items-end justify-between gap-3">
          <div>
            <span class="eyebrow">
              <span class="h-1 w-1 rounded-full bg-brand-500"></span>
              Consulta técnica
            </span>
            <h1 class="section-title mt-2">Asesor agronómico IA</h1>
            <p class="section-subtitle">
              Pregunta sobre plagas, riego y nutrición del mango. Las dosis exactas provienen de la
              base de conocimiento de AgroCorp.
            </p>
          </div>
          <span
            class="inline-flex items-center gap-1.5 rounded-full border border-brand-200 bg-brand-50 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-brand-800"
          >
            <span class="h-1.5 w-1.5 rounded-full bg-brand-500 animate-pulse-ring"></span>
            En línea
          </span>
        </header>

        <div class="grid gap-5 lg:grid-cols-[1fr_290px]">
          <!-- Consola -->
          <div class="card flex h-[calc(100dvh-19rem)] min-h-[480px] flex-col overflow-hidden lg:h-[640px]">
            <!-- Mensajes -->
            <div
              #scroll
              class="flex-1 space-y-4 overflow-y-auto bg-gradient-to-b from-white to-ink-50/40 px-4 py-5 sm:px-6"
              role="log"
              aria-live="polite"
            >
              @if (mensajes().length === 0) {
                <div class="flex h-full flex-col items-center justify-center px-4 text-center">
                  <span
                    class="flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-50 text-brand-700 ring-1 ring-inset ring-brand-600/10"
                  >
                    <app-icon name="sparkles" [tamano]="26" />
                  </span>
                  <h2 class="mt-4 font-display text-base font-semibold text-ink-900">
                    ¿En qué puedo ayudarte hoy?
                  </h2>
                  <p class="mt-1 max-w-xs text-[13px] leading-relaxed text-ink-500">
                    Pregúntame por plagas, dosis, riego o etapas del cultivo de mango.
                  </p>

                  <div class="mt-5 flex max-w-md flex-wrap justify-center gap-2">
                    @for (sugerencia of sugerencias; track sugerencia) {
                      <button
                        type="button"
                        class="rounded-full border border-ink-200 bg-white px-3 py-1.5 text-[11px] font-medium text-ink-600 transition duration-200 hover:border-brand-400 hover:bg-brand-50/60 hover:text-brand-700"
                        (click)="enviarTexto(sugerencia)"
                      >
                        {{ sugerencia }}
                      </button>
                    }
                  </div>
                </div>
              }

              @for (mensaje of mensajes(); track $index) {
                @if (mensaje.autor === 'usuario') {
                  <div class="flex justify-end animate-fade-up">
                    <div class="max-w-[85%]">
                      <div
                        class="rounded-2xl rounded-br-md bg-gradient-to-br from-brand-700 to-brand-800 px-4 py-2.5 text-[13px] leading-relaxed text-white shadow-sm"
                      >
                        {{ mensaje.texto }}
                      </div>
                      <p class="mt-1 pr-1 text-right text-[9px] text-ink-400">
                        {{ mensaje.hora | fecha }}
                      </p>
                    </div>
                  </div>
                } @else {
                  <div class="flex justify-start gap-2.5 animate-fade-up">
                    <span
                      class="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-brand-700 text-white"
                    >
                      <app-icon name="leaf" [tamano]="14" />
                    </span>
                    <div class="max-w-[88%] min-w-0">
                      <div
                        class="rounded-2xl rounded-bl-md border border-ink-200/60 bg-white px-4 py-3 text-[13px] text-ink-800 shadow-sm"
                        [class.border-danger-200]="mensaje.error"
                      >
                        <div class="whitespace-pre-line leading-relaxed">{{ mensaje.texto }}</div>

                        @if (mensaje.cita) {
                          <p class="mt-1.5 text-[10px] italic leading-snug text-ink-400">
                            {{ mensaje.cita }}
                          </p>
                        }

                        @if (mensaje.productos && mensaje.productos.length > 0) {
                          <div class="mt-3 space-y-1.5 border-t border-ink-100 pt-3">
                            <p class="text-[9px] font-bold uppercase tracking-wider text-ink-400">
                              Productos sugeridos
                            </p>
                            @for (producto of mensaje.productos; track producto.id) {
                              <div
                                class="flex items-start gap-2 rounded-lg bg-brand-50/60 px-2.5 py-2 ring-1 ring-inset ring-brand-600/10"
                              >
                                <app-icon name="flask" [tamano]="12" class="mt-0.5 shrink-0 text-brand-700" />
                                <div class="min-w-0">
                                  <p class="text-[11px] font-bold leading-snug text-ink-900">
                                    {{ producto.nombre }}
                                  </p>
                                  @if (producto.dosisRecomendada) {
                                    <p class="text-[10px] leading-snug text-brand-800">
                                      Dosis: {{ producto.dosisRecomendada }}
                                    </p>
                                  }
                                </div>
                              </div>
                            }
                          </div>
                        }
                      </div>

                      <div class="mt-1.5 flex flex-wrap items-center gap-2 px-1">
                        <span
                          class="inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[9px] font-bold uppercase tracking-wide"
                          [class]="
                            mensaje.fuente === 'BD_PREDEFINIDA'
                              ? 'bg-brand-100 text-brand-800'
                              : mensaje.fuente === 'IA_EXTERNA'
                                ? 'bg-indigo-100 text-indigo-700'
                                : 'bg-ink-100 text-ink-600'
                          "
                        >
                          <app-icon
                            [name]="
                              mensaje.fuente === 'BD_PREDEFINIDA'
                                ? 'shield-check'
                                : mensaje.fuente === 'IA_EXTERNA'
                                  ? 'sparkles'
                                  : 'clipboard'
                            "
                            [tamano]="9"
                          />
                          {{
                            mensaje.fuente === 'BD_PREDEFINIDA'
                              ? 'Base de conocimiento'
                              : mensaje.fuente === 'IA_EXTERNA'
                                ? 'IA generativa'
                                : 'Guía interna'
                          }}
                        </span>
                        @if (mensaje.tema) {
                          <span class="text-[9px] font-medium text-ink-400">{{ mensaje.tema }}</span>
                        }
                        <span class="text-[9px] text-ink-400">{{ mensaje.hora | fecha }}</span>
                      </div>
                    </div>
                  </div>
                }
              }

              @if (pensando()) {
                <div class="flex justify-start gap-2.5">
                  <span
                    class="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-brand-700 text-white"
                  >
                    <app-icon name="leaf" [tamano]="14" />
                  </span>
                  <div class="flex items-center gap-1.5 rounded-2xl rounded-bl-md border border-ink-200/60 bg-white px-4 py-3 shadow-sm">
                    <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-brand-500 [animation-delay:-0.3s]"></span>
                    <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-brand-500 [animation-delay:-0.15s]"></span>
                    <span class="h-1.5 w-1.5 animate-bounce rounded-full bg-brand-500"></span>
                  </div>
                </div>
              }
            </div>

            <!-- Entrada -->
            <div class="border-t border-ink-100 bg-white px-4 py-3 sm:px-5">
              <form class="flex items-end gap-2" (ngSubmit)="enviar()">
                <textarea
                  class="field max-h-28 min-h-11 flex-1 resize-none !py-2.5"
                  rows="1"
                  placeholder="Escribe tu consulta técnica..."
                  [(ngModel)]="texto"
                  name="mensaje"
                  [disabled]="pensando()"
                  (keydown.enter)="manejarEnter($event)"
                  aria-label="Mensaje para el asesor"
                ></textarea>
                <button
                  type="submit"
                  class="btn-primary btn-icon shrink-0"
                  [disabled]="!texto.trim() || pensando()"
                  aria-label="Enviar consulta"
                >
                  <app-icon name="send" [tamano]="17" />
                </button>
              </form>
              <p class="mt-2 flex items-center gap-1 text-[10px] text-ink-400">
                <app-icon name="info" [tamano]="10" />
                Recomendaciones orientativas. Confirma la dosis con un agrónomo certificado.
              </p>
            </div>
          </div>

          <!-- Historial -->
          <aside class="card h-fit overflow-hidden lg:sticky lg:top-[84px]">
            <div class="flex items-center justify-between border-b border-ink-100 px-5 py-4">
              <h2 class="flex items-center gap-2 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-900">
                <app-icon name="history" [tamano]="14" class="text-brand-600" />
                Historial
              </h2>
              <button
                type="button"
                class="rounded-lg p-1.5 text-ink-400 transition hover:bg-ink-100 hover:text-ink-700"
                (click)="cargarHistorial()"
                aria-label="Actualizar historial"
              >
                <app-icon name="refresh" [tamano]="13" />
              </button>
            </div>

            <div class="max-h-[420px] overflow-y-auto p-3">
              @if (historial().length === 0) {
                <p class="px-2 py-6 text-center text-[11px] text-ink-400">
                  Aún no hay consultas registradas.
                </p>
              } @else {
                <ul class="space-y-1">
                  @for (item of historial().slice(0, 10); track item.id) {
                    <li
                      class="rounded-lg border-b border-ink-100 px-2 py-2.5 last:border-0 transition hover:bg-ink-50/60"
                    >
                      <p class="line-clamp-2 text-[11px] font-medium leading-snug text-ink-800">
                        {{ item.mensajeUsuario }}
                      </p>
                      <p class="mt-1 flex flex-wrap items-center gap-x-1.5 text-[9px] text-ink-400">
                        <span>{{ item.fechaConsulta | fecha }}</span>
                        <span>·</span>
                        <span>
                          @if (item.tokenConsumo > 0) {
                            {{ item.tokenConsumo }} tokens
                          } @else {
                            sin consumo de IA
                          }
                        </span>
                      </p>
                    </li>
                  }
                </ul>
              }
            </div>
          </aside>
        </div>
      </div>
    </div>
  `,
})
export class ChatPage implements OnInit {
  private readonly chatService = inject(ChatService);
  private readonly scrollRef = viewChild<ElementRef<HTMLDivElement>>('scroll');

  readonly mensajes = signal<Mensaje[]>([]);
  readonly historial = signal<HistorialChat[]>([]);
  readonly pensando = signal(false);

  texto = '';

  readonly sugerencias = [
    'Tengo antracnosis en mi mango Kent',
    '¿Cómo controlo la mosca de la fruta?',
    'Dosis para oídio',
    '¿Qué aplico en floración?',
  ];

  ngOnInit(): void {
    this.cargarHistorial();
  }

  manejarEnter(evento: Event): void {
    const teclado = evento as KeyboardEvent;
    if (!teclado.shiftKey) {
      evento.preventDefault();
      this.enviar();
    }
  }

  enviarTexto(texto: string): void {
    this.texto = texto;
    this.enviar();
  }

  enviar(): void {
    const mensaje = this.texto.trim();
    if (!mensaje || this.pensando()) {
      return;
    }

    this.mensajes.update((lista) => [
      ...lista,
      { autor: 'usuario', texto: mensaje, hora: new Date() },
    ]);
    this.texto = '';
    this.pensando.set(true);
    this.scrollAbajo();

    this.chatService.enviar({ mensaje }).subscribe({
      next: (respuesta) => {
        this.mensajes.update((lista) => [
          ...lista,
          {
            autor: 'bot',
            texto: respuesta.respuesta,
            fuente: respuesta.fuente,
            productos: respuesta.productos ?? [],
            tema: respuesta.temaDetectado,
            cita: respuesta.cita,
            hora: new Date(respuesta.fechaConsulta),
          },
        ]);
        this.pensando.set(false);
        this.scrollAbajo();
        this.cargarHistorial();
      },
      error: () => {
        this.mensajes.update((lista) => [
          ...lista,
          {
            autor: 'bot',
            texto:
              'No pude procesar tu consulta en este momento. Verifica tu conexión e inténtalo de nuevo.',
            fuente: 'FALLBACK_GUIADO',
            hora: new Date(),
            error: true,
          },
        ]);
        this.pensando.set(false);
        this.scrollAbajo();
      },
    });
  }

  cargarHistorial(): void {
    this.chatService.historial().subscribe((data) => this.historial.set(data));
  }

  private scrollAbajo(): void {
    setTimeout(() => {
      const el = this.scrollRef()?.nativeElement;
      if (el) {
        el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' });
      }
    }, 60);
  }
}
