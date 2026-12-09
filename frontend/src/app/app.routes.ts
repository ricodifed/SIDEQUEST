import { Routes } from '@angular/router';
import { adminGuard, authGuard, guestGuard } from './core/guards';
import { EXPLORATION_ROUTES } from './features/exploration/exploration.routes';

export const routes: Routes = [
  { path: '', title: 'Esplora - SideQuest', loadComponent: () => import('./features/explore/explore').then((m) => m.Explore) },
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
    path: 'missions/:id',
    title: 'Missione - SideQuest',
    loadComponent: () => import('./features/explore/mission-detail').then((m) => m.MissionDetail),
  },
  {
    path: 'my/participations',
    title: 'Le mie partecipazioni - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/participations/my-participations').then((m) => m.MyParticipations),
  },
  {
    path: 'participations/:id',
    title: 'Partecipazione - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/participations/participation-page').then((m) => m.ParticipationPage),
  },
  {
    path: 'my/reviews',
    title: 'Revisioni - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/participations/reviews').then((m) => m.Reviews),
  },
  {
    path: 'me',
    title: 'Area personale - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/me/dashboard').then((m) => m.Dashboard),
  },
  {
    path: 'notifications',
    title: 'Notifiche - SideQuest',
    canActivate: [authGuard],
    loadComponent: () => import('./features/notifications/notifications-page').then((m) => m.NotificationsPage),
  },
  {
    path: 'admin/users',
    title: 'Utenti - SideQuest',
    canActivate: [authGuard, adminGuard],
    loadComponent: () => import('./features/admin/admin-users').then((m) => m.AdminUsers),
  },
  ...EXPLORATION_ROUTES,
  { path: '**', title: 'Pagina non trovata - SideQuest', loadComponent: () => import('./features/not-found').then((m) => m.NotFound) },
];
