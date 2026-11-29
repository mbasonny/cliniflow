import { Routes } from '@angular/router';
import { ROLES_PERSONNEL, authGuard, roleGuard } from './core/role.guard';

/** Chaque zone est chargée paresseusement : la page d'accueil publique reste légère. */
export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'CliniFlow | Plateforme santé',
    loadComponent: () => import('./landing/landing.component').then((m) => m.LandingComponent),
  },
  {
    path: 'connexion',
    title: 'Connexion | CliniFlow',
    loadComponent: () => import('./connexion/connexion.component').then((m) => m.ConnexionComponent),
  },
  {
    path: 'portail',
    title: 'Portail patient | CliniFlow',
    canActivate: [roleGuard(['PATIENT'])],
    loadComponent: () => import('./portail/portail.component').then((m) => m.PortailComponent),
  },
  {
    path: 'console',
    canActivate: [authGuard, roleGuard(ROLES_PERSONNEL)],
    loadComponent: () => import('./console/console-shell.component').then((m) => m.ConsoleShellComponent),
    loadChildren: () => import('./console/console.routes').then((m) => m.CONSOLE_ROUTES),
  },
  {
    path: 'acces-refuse',
    title: 'Accès refusé | CliniFlow',
    loadComponent: () => import('./acces-refuse/acces-refuse.component').then((m) => m.AccesRefuseComponent),
  },
  { path: '**', redirectTo: '' },
];
