import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Exige une session ouverte ; sinon renvoie vers la connexion en mémorisant la destination. */
export const authGuard: CanActivateFn = (_route, etat) => {
  const auth = inject(AuthService);
  return auth.connecte()
    ? true
    : inject(Router).createUrlTree(['/connexion'], { queryParams: { retour: etat.url } });
};

/** Laisse passer seulement les personnes ayant au moins un des rôles donnés. */
export function roleGuard(roles: readonly string[]): CanActivateFn {
  return (_route, etat) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.connecte()) {
      return router.createUrlTree(['/connexion'], { queryParams: { retour: etat.url } });
    }
    return auth.aUnDesRoles(roles) ? true : router.createUrlTree(['/acces-refuse']);
  };
}

export const ROLES_PERSONNEL = ['ADMIN', 'MEDECIN', 'INFIRMIER', 'ACCUEIL'] as const;
