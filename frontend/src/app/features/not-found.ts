import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <section class="card narrow center">
      <h1>Pagina non trovata</h1>
      <p class="muted">L'indirizzo che hai aperto non esiste o non e' piu' disponibile.</p>
      <a class="btn primary" routerLink="/">Torna alle missioni</a>
    </section>
  `,
  styles: `.center { text-align: center; }`,
})
export class NotFound {}
