import { Routes } from '@angular/router';
import { adminGuard, authGuard, guestGuard } from './core/guards';

export const routes: Routes = [
  { path: '', title: 'SideQuest', loadComponent: () => import('./home/home').then((m) => m.Home) },
  {
    path: 'login',
    title: 'Accedi - SideQuest',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login').then((m) => m.Login),
  },
  {
    path: 'register',
    title: 'Registrati - SideQuest',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/register').then((m) => m.Register),
  },
  {
    path: 'profile',
    title: 'Profilo - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/profile/profile').then((m) => m.Profile),
  },
  {
    path: 'admin/users',
    title: 'Utenti - SideQuest',
    canActivate: [authGuard, adminGuard],
    loadComponent: () => import('./features/admin/admin-users').then((m) => m.AdminUsers),
  },
  { path: '**', redirectTo: '' },
];
