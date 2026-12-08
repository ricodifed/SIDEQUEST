import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <section class="card narrow center empty">
      <p class="code" aria-hidden="true">404</p>
      <h1>Pagina non trovata</h1>
      <p class="muted">L'indirizzo che hai aperto non esiste o non e' piu' disponibile.</p>
      <a class="btn primary" routerLink="/">Torna alle missioni</a>
    </section>
  `,
  styles: `
    .center { text-align: center; padding: 2.5rem 1.5rem; color: var(--sq-text); }
    .code { margin: 0; font: 700 clamp(4rem, 3rem + 6vw, 6.5rem)/1 var(--sq-font-mono); color: var(--sq-terra);
      letter-spacing: -0.04em; }
    h1 { margin-top: 0.25rem; }
  `,
})
export class NotFound {}
