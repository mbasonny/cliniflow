import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { ProblemDetail } from './models';
import { NotificationService } from './notification.service';

/**
 * Construit un message lisible à partir d'une erreur HTTP.
 * Le format ProblemDetail (RFC 9457) est privilégié lorsque le serveur le fournit.
 */
export function messageErreur(erreur: HttpErrorResponse): string {
  if (erreur.status === 0 || erreur.status === 502 || erreur.status === 504) {
    return "Impossible de joindre l'API. Vérifiez que le serveur est démarré.";
  }
  const corps = erreur.error as ProblemDetail | null;
  if (corps && typeof corps === 'object' && (corps.detail || corps.title)) {
    return corps.detail ?? corps.title ?? '';
  }
  switch (erreur.status) {
    case 401:
      return 'Votre session a expiré. Veuillez vous reconnecter.';
    case 403:
      return "Vous n'avez pas les droits nécessaires pour cette action.";
    case 404:
      return 'La ressource demandée est introuvable.';
    default:
      return `Erreur inattendue (code ${erreur.status}).`;
  }
}

/** Publie chaque erreur HTTP dans le bandeau de notification, puis la relance pour l'appelant. */
export const erreurInterceptor: HttpInterceptorFn = (requete, suivant) => {
  const notifications = inject(NotificationService);
  return suivant(requete).pipe(
    catchError((erreur: unknown) => {
      // La page de connexion affiche elle-même l'échec d'authentification.
      if (erreur instanceof HttpErrorResponse && !requete.url.includes('/api/auth/')) {
        notifications.erreur(messageErreur(erreur));
      }
      return throwError(() => erreur);
    }),
  );
};
