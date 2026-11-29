import { Routes } from '@angular/router';
import { roleGuard } from './core/role.guard';

/** Chaque page est chargée paresseusement pour alléger le paquet initial. */
export const routes: Routes = [
  // La consultation téléphonique est la page d'accueil (contexte Info-Santé 8-1-1).
  { path: '', pathMatch: 'full', redirectTo: 'appels' },
  {
    path: 'appels',
    title: 'Appels | CliniFlow',
    canActivate: [roleGuard(['INFIRMIER', 'MEDECIN'])],
    loadComponent: () =>
      import('./features/appels/appels.component').then((m) => m.AppelsComponent),
  },
  {
    path: 'patients',
    title: 'Patients | CliniFlow',
    loadComponent: () =>
      import('./features/patients/patients.component').then((m) => m.PatientsComponent),
  },
  {
    path: 'rendez-vous',
    title: 'Rendez-vous | CliniFlow',
    loadComponent: () =>
      import('./features/rendez-vous/rendez-vous.component').then((m) => m.RendezVousComponent),
  },
  {
    path: 'triage',
    title: 'Triage | CliniFlow',
    canActivate: [roleGuard(['INFIRMIER', 'MEDECIN'])],
    loadComponent: () =>
      import('./features/triage/triage.component').then((m) => m.TriageComponent),
  },
  {
    path: 'rapports',
    title: 'Rapports | CliniFlow',
    canActivate: [roleGuard(['ADMIN', 'MEDECIN'])],
    loadComponent: () =>
      import('./features/rapports/rapports.component').then((m) => m.RapportsComponent),
  },
  {
    path: 'migration',
    title: 'Migration | CliniFlow',
    canActivate: [roleGuard(['ADMIN'])],
    loadComponent: () =>
      import('./features/migration/migration.component').then((m) => m.MigrationComponent),
  },
  {
    path: 'acces-refuse',
    title: 'Accès refusé | CliniFlow',
    loadComponent: () =>
      import('./features/acces-refuse/acces-refuse.component').then((m) => m.AccesRefuseComponent),
  },
  { path: '**', redirectTo: 'appels' },
];
