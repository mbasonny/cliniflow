import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, from, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Préfixes de l'API CliniFlow : seules ces requêtes reçoivent le jeton (aucune fuite vers un tiers). */
const PREFIXES_API = ['/api/', '/fhir/'];

export function estRequeteApi(url: string): boolean {
  return PREFIXES_API.some((prefixe) => url.startsWith(prefixe)) && !url.startsWith('/api/auth/');
}

export const authInterceptor: HttpInterceptorFn = (requete, suivant) => {
  if (!estRequeteApi(requete.url)) {
    return suivant(requete);
  }
  const auth = inject(AuthService);
  return from(auth.jeton()).pipe(
    switchMap((jeton) =>
      suivant(jeton ? requete.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } }) : requete),
    ),
    catchError((erreur: unknown) => {
      if (erreur instanceof HttpErrorResponse && erreur.status === 401) {
        auth.sessionExpiree();
      }
      return throwError(() => erreur);
    }),
  );
};
