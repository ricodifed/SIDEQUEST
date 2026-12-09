import { Routes } from '@angular/router';
import { authGuard } from '../../core/guards';

/** Rotte del pacchetto E (R19 percorsi, R20 missioni vicine): aggiunte in blocco a app.routes. */
export const EXPLORATION_ROUTES: Routes = [
  {
    path: 'nearby',
    title: 'Vicino a me - SideQuest',
    loadComponent: () => import('./nearby').then((m) => m.Nearby),
  },
  {
    path: 'paths',
    title: 'Percorsi - SideQuest',
    loadComponent: () => import('./paths-list').then((m) => m.PathsList),
  },
  {
    path: 'paths/new',
    title: 'Nuovo percorso - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./path-editor').then((m) => m.PathEditor),
  },
  {
    path: 'paths/:id/edit',
    title: 'Modifica percorso - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./path-editor').then((m) => m.PathEditor),
  },
  {
    path: 'paths/:id',
    title: 'Percorso - SideQuest',
    loadComponent: () => import('./path-detail').then((m) => m.PathDetail),
  },
];
