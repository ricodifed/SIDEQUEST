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
    path: 'my/missions',
    title: 'Le mie missioni - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/missions/my-missions').then((m) => m.MyMissions),
  },
  {
    path: 'missions/new',
    title: 'Nuova missione - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/missions/mission-editor').then((m) => m.MissionEditor),
  },
  {
    path: 'missions/:id/edit',
    title: 'Modifica missione - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/missions/mission-editor').then((m) => m.MissionEditor),
  },
  {
    path: 'admin/users',
    title: 'Utenti - SideQuest',
    canActivate: [authGuard, adminGuard],
    loadComponent: () => import('./features/admin/admin-users').then((m) => m.AdminUsers),
  },
  { path: '**', redirectTo: '' },
];
