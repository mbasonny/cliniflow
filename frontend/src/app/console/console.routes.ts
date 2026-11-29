import { Routes } from '@angular/router';
import { roleGuard } from '../core/role.guard';

export const CONSOLE_ROUTES: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Tableau de bord | CliniFlow',
    loadComponent: () => import('./tableau-de-bord/tableau-de-bord.component').then((m) => m.TableauDeBordComponent),
  },
  {
    path: 'appels',
    title: 'Appels | CliniFlow',
    canActivate: [roleGuard(['INFIRMIER', 'MEDECIN'])],
    loadComponent: () => import('./appels/appels.component').then((m) => m.AppelsComponent),
  },
  {
    path: 'triage',
    title: 'Triage | CliniFlow',
    canActivate: [roleGuard(['INFIRMIER', 'MEDECIN'])],
    loadComponent: () => import('./triage/triage.component').then((m) => m.TriageComponent),
  },
  {
    path: 'patients',
    title: 'Patients | CliniFlow',
    loadComponent: () => import('./patients/patients.component').then((m) => m.PatientsComponent),
  },
  {
    path: 'rendez-vous',
    title: 'Rendez-vous | CliniFlow',
    loadComponent: () => import('./rendez-vous/rendez-vous.component').then((m) => m.RendezVousComponent),
  },
  {
    path: 'avis',
    title: 'Avis aux patients | CliniFlow',
    canActivate: [roleGuard(['ACCUEIL', 'MEDECIN', 'ADMIN'])],
    loadComponent: () => import('./avis/avis.component').then((m) => m.AvisComponent),
  },
  {
    path: 'rapports',
    title: 'Rapports | CliniFlow',
    canActivate: [roleGuard(['ADMIN', 'MEDECIN'])],
    loadComponent: () => import('./rapports/rapports.component').then((m) => m.RapportsComponent),
  },
  {
    path: 'migration',
    title: 'Migration | CliniFlow',
    canActivate: [roleGuard(['ADMIN'])],
    loadComponent: () => import('./migration/migration.component').then((m) => m.MigrationComponent),
  },
];
