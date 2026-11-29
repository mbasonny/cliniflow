import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/**
 * Fabrique un garde de route qui laisse passer seulement les personnes ayant au moins un des rôles donnés.
 * En cas de refus, la navigation est redirigée vers la page d'accès refusé.
 */
export function roleGuard(roles: readonly string[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    return auth.aUnDesRoles(roles) ? true : router.createUrlTree(['/acces-refuse']);
  };
}
